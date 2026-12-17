package atlas

import com.google.gson.Gson
import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.module.ModuleUtilCore
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.psi.*
import com.intellij.psi.search.FileTypeIndex
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil

internal data class Node(val id:String, val kind:String, val label:String, val at:String,
                         val field:String="", val method:String="")
internal data class Edge(val a:String, val b:String, val kind:String, val at:String)

/** A single read action owns every PSI reference. Only plain data leaves it. */
internal class Analyzer(private val project:Project) {
    private val conversions = javaClass.getResourceAsStream("/conversions.txt")!!.bufferedReader().useLines { lines ->
        lines.flatMap { line ->
            val names = line.split(' ')
            names.drop(1).map { names.first() + "#" + it }
        }.toSet()
    }
    private val nodes = linkedMapOf<String,Node>()
    private val edges = linkedSetOf<Edge>()
    private val positions = linkedMapOf<String,Location>()
    private val notes = linkedSetOf<List<String>>()
    private val ids = mutableMapOf<PsiElement,String>()
    private val methods = mutableListOf<PsiMethod>()
    private val called = mutableSetOf<PsiMethod>()
    private val docs = PsiDocumentManager.getInstance(project)
    private var truncated = false
    private val owner = mutableMapOf<PsiClass,String>()
    private val fields = mutableMapOf<String,PsiField>()

    private fun place(e:PsiElement):String {
        val file=e.containingFile ?: return ""
        val doc=docs.getDocument(file)
        val line=doc?.let { it.getLineNumber(e.textOffset.coerceIn(0,it.textLength))+1 } ?: 0
        val path=file.virtualFile?.path?.removePrefix((project.basePath ?: "")+"/") ?: file.name
        return "$path:$line"
    }
    private fun node(id:String, kind:String, name:String, e:PsiElement, field:String="", method:String=""):String {
        if(id !in nodes) {
            nodes[id]=Node(id,kind,name,place(e),field,method)
            e.containingFile?.virtualFile?.let { positions[id]=Location(it,e.textOffset) }
        }
        return id
    }
    private fun edge(a:String?,b:String?,kind:String,e:PsiElement) {
        if(a!=null && b!=null && a!=b && a in nodes && b in nodes) edges.add(Edge(a,b,kind,place(e)))
    }
    private fun register(c:PsiClass, mod:String) {
        val name=c.qualifiedName ?: return
        val id=node("$mod:$name","class",c.name ?: name,c)
        ids[c]=id
        owner[c]=mod
        edge(mod,id,"DECLARES",c)
        for(f in c.fields) {
            val key=id+"#"+f.name
            fields[key]=f
            ids[f]=node(key,"field",f.name,f,key)
            edge(id,key,"DECLARES",f)
        }
        for(r in c.recordComponents) {
            val key=id+"#"+r.name
            ids[r]=node(key,"field",r.name,r,key)
            edge(id,key,"DECLARES",r)
        }
        for(m in c.methods) {
            val sig=m.name+m.parameterList.parameters.joinToString(",","(",")"){it.type.canonicalText}
            val key=node(id+"#"+sig,"method",sig,m)
            ids[m]=key
            edge(id,key,"DECLARES",m)
            if(m.body!=null) methods.add(m)
        }
        c.innerClasses.forEach { register(it,mod) }
    }
    private fun dependency(c:PsiClass,d:PsiClass?,site:PsiElement) {
        if(d==null || d==c) return
        edge(ids[c],ids[d],"DEPENDS_ON",site)
        edge(owner[c],owner[d],"MODULE",site)
    }
    private fun references(c:PsiClass) {
        c.accept(object:JavaRecursiveElementWalkingVisitor(){
            override fun visitClass(aClass:PsiClass) {
                if(c==aClass) super.visitClass(aClass)
            }
            override fun visitReferenceElement(reference:PsiJavaCodeReferenceElement) {
                ProgressManager.checkCanceled()
                dependency(c,reference.resolve() as? PsiClass,reference)
                super.visitReferenceElement(reference)
            }
            override fun visitReferenceExpression(expression:PsiReferenceExpression) {
                val ref=expression.resolve()
                dependency(c,(ref as? PsiMember)?.containingClass,expression)
                super.visitReferenceExpression(expression)
            }
            override fun visitExpression(expression:PsiExpression) {
                if(expression is PsiCallExpression) {
                    val m=expression.resolveMethod()
                    if(m!=null) {
                        val parent=PsiTreeUtil.getParentOfType(expression,PsiMethod::class.java)
                        if(parent!=null && m in ids) {
                            called.add(m)
                            edge(ids[parent],ids[m],"CALLS",expression)
                        }
                        dependency(c,m.containingClass,expression)
                    }
                }
                super.visitExpression(expression)
            }
        })
    }
    fun scan(subject:PsiElement?, module:String?):Report {
        val manager=PsiManager.getInstance(project)
        val files=FileTypeIndex.getFiles(JavaFileType.INSTANCE,GlobalSearchScope.projectScope(project))
        for(vf in files.sortedBy { it.path }) {
            ProgressManager.checkCanceled()
            if(nodes.size>=60000) { truncated=true; break }
            val file=manager.findFile(vf) as? PsiJavaFile ?: continue
            val mod=ModuleUtilCore.findModuleForPsiElement(file)?.name ?: "project"
            node(mod,"module",mod,file)
            file.classes.forEach { register(it,mod) }
        }
        if(nodes.isEmpty()) return Report.empty("Keine Java-Dateien im Projektindex")
        for(c in owner.keys) references(c)
        val view=when(subject) {
            is PsiField, is PsiRecordComponent -> "flow"
            is PsiMethod -> "method"
            is PsiClass -> "class"
            else -> "architecture"
        }
        val focus=ids[subject] ?: module?.takeIf { it in nodes }
        if(subject!=null && focus==null) return Report.empty("Symbol außerhalb des Projektindex")
        if(view=="flow") {
            val visited=mutableSetOf<PsiMethod>()
            for(m in methods.sortedBy { it in called }) {
                ProgressManager.checkCanceled()
                if(m in visited) continue
                if(nodes.size>85000) { truncated=true;break }
                Flow(visited).run(m,"this",emptyList())
            }
            if(nodes.values.none { it.field==focus && it.kind!="field" })
                notes.add(listOf("Feld","Keine modellierten Zugriffe. Getter, Frameworks oder externe Aufrufer prüfen."))
        }
        if(truncated) notes.add(listOf("Limit","Analyse gekürzt. Fehlende Pfade sind nicht ausgeschlossen."))
        val data=mapOf("nodes" to nodes.values, "edges" to edges, "view" to view,
            "focus" to focus, "diagnostics" to notes)
        return Report(Gson().toJson(data),positions,nodes.mapValues { (_,n)->"${n.kind} · ${n.label} · ${n.at}" },
            "${nodes.size} Knoten · ${edges.size} Verbindungen · ${notes.size} Hinweise")
    }

    private fun tag(e:PsiModifierListOwner,type:String):PsiAnnotation? =
        e.modifierList?.annotations?.firstOrNull { it.nameReferenceElement?.referenceName==type }
    private fun attr(e:PsiModifierListOwner,type:String,key:String="name"):String? =
        (tag(e,type)?.findAttributeValue(key) as? PsiLiteralExpression)?.value as? String

    private data class Value(val id:String?=null,val obj:String="")
    private var serial=0
    private inner class Flow(val visited:MutableSet<PsiMethod>) {
        private val stack=mutableSetOf<PsiMethod>()
        private var heap=mutableMapOf<Pair<String,String>,Value>()
        private var budget=300
        fun run(method:PsiMethod,receiver:String,args:List<Value>):Value {
            if(method in stack || stack.size>=14 || --budget<0 || nodes.size>85000){
                truncated=true;return Value()
            }
            stack.add(method);visited.add(method)
            val frame=Frame(method,receiver)
            method.parameterList.parameters.forEachIndexed { index,p ->
                val v=frame.step(p,"PARAM",p.name,"",args.getOrElse(index){Value()})
                val value=if(v.obj.isEmpty()) Value(v.id,v.id!!) else v
                frame.vars[p]=value
                if(tag(p,"RequestBody")!=null) {
                    val cls=(p.type as? PsiClassType)?.resolve()
                    val prefix=cls?.let { ids[it] }
                    if(cls!=null && prefix!=null) {
                        val members:List<PsiVariable> = if(cls.isRecord) cls.recordComponents.toList() else cls.fields.toList()
                        for(f in members) {
                            val key=prefix+"#"+f.name
                            val json=attr(f,"JsonProperty","value") ?: f.name
                            heap[value.obj to key]=frame.step(p,"HTTP","JSON · $json",key)
                        }
                    }
                }
            }
            frame.block(method.body)
            stack.remove(method)
            return frame.result
        }
        inner class Frame(val method:PsiMethod,val self:String) {
            var vars=mutableMapOf<PsiElement,Value>()
            var result=Value()
            var done=false
            fun step(site:PsiElement,kind:String,label:String,field:String="",vararg inputs:Value):Value {
                val id=node("v"+(++serial),kind,label,site,field,ids[method].orEmpty())
                inputs.forEach { edge(it.id,id,kind,site) }
                return Value(id,inputs.singleOrNull()?.obj ?: id)
            }
            fun block(b:PsiCodeBlock?) { b?.statements?.forEach { statement(it) } }
            fun statement(s:PsiStatement?) {
                ProgressManager.checkCanceled()
                if(s==null || done) return
                when(s) {
                    is PsiBlockStatement -> block(s.codeBlock)
                    is PsiDeclarationStatement -> for(v in s.declaredElements.filterIsInstance<PsiLocalVariable>())
                        vars[v]=step(v,"ASSIGN",v.name,"",eval(v.initializer))
                    is PsiExpressionStatement -> eval(s.expression)
                    is PsiReturnStatement -> {
                        val x=eval(s.returnValue)
                        result=if(result.id==null) x else step(s,"POSSIBLE","Rückgaben","",result,x)
                        done=true
                    }
                    is PsiIfStatement -> {
                        eval(s.condition)
                        val initial=vars.toMutableMap();val before=heap.toMutableMap()
                        statement(s.thenBranch)
                        val yes=vars;val thenHeap=heap;val ended=done
                        vars=initial; heap=before;done=false
                        statement(s.elseBranch)
                        if(!ended) {
                            if(done){vars=yes;heap=thenHeap}
                            else { merge(s,vars,yes);merge(s,heap,thenHeap) }
                            done=false
                        }
                        notes.add(listOf(place(s),"Bedingung · statische Alternativen"))
                    }
                    is PsiThrowStatement -> done=true
                    is PsiTryStatement -> {
                        notes.add(listOf(place(s),"Nur regulärer try-Pfad, ohne Ausnahmebehandlung"))
                        block(s.tryBlock)
                        block(s.finallyBlock)
                    }
                    is PsiLoopStatement -> {
                        notes.add(listOf(place(s),"Schleife · ein Durchlauf"))
                        statement(s.body)
                    }
                    else -> notes.add(listOf(place(s),"Anweisung nicht modelliert"))
                }
            }
            fun <K> merge(site:PsiElement,left:MutableMap<K,Value>,right:Map<K,Value>) {
                for(k in left.keys+right.keys) if(left[k]!=right[k])
                    left[k]=step(site,"POSSIBLE","Alternative","",left[k] ?: Value(),right[k] ?: Value())
            }
            fun read(e:PsiElement,obj:String,key:String):Value {
                val x=heap[obj to key] ?: Value()
                val y=step(e,"READ",key.substringAfterLast('#'),key,x)
                return Value(y.id,x.obj.ifEmpty { "$obj.$key" })
            }
            fun eval(e:PsiExpression?):Value {
                ProgressManager.checkCanceled()
                return when(e) {
                    null -> Value()
                    is PsiThisExpression -> Value(null,self)
                    is PsiLiteralExpression -> step(e,"CONST","Konstante")
                    is PsiParenthesizedExpression -> eval(e.expression)
                    is PsiTypeCastExpression -> eval(e.operand)
                    is PsiReferenceExpression -> {
                        val f=e.resolve()
                        val key=ids[f]
                        if(f is PsiField && key!=null) read(e,e.qualifierExpression?.let{eval(it).obj} ?: self,key)
                        else vars[f] ?: Value()
                    }
                    is PsiAssignmentExpression -> {
                        val lhs=e.lExpression as? PsiReferenceExpression ?: return Value()
                        val f=lhs.resolve() ?: return Value()
                        val key=ids[f]
                        val value=eval(e.rExpression)
                        val x=if(e.operationTokenType==JavaTokenType.EQ) value
                            else step(e,"TRANSFORM",e.operationSign.text,"",eval(lhs),value)
                        if(f is PsiField && key!=null) {
                            val obj=lhs.qualifierExpression?.let{eval(it).obj} ?: self
                            step(e,"WRITE",f.name,key,x).also { heap[obj to key]=it }
                        } else step(e,"ASSIGN",lhs.referenceName ?: "local","",x).also{vars[f]=it}
                    }
                    is PsiPolyadicExpression -> step(e,"TRANSFORM",e.operationTokenType.toString(),"",
                        *e.operands.map{eval(it)}.toTypedArray())
                    is PsiConditionalExpression -> step(e,"POSSIBLE","?:","",eval(e.thenExpression),eval(e.elseExpression))
                    is PsiSwitchExpression -> {
                        val sources = mutableListOf(eval(e.expression))
                        for(arm in e.body?.statements.orEmpty()) {
                            val body=(arm as? PsiSwitchLabeledRuleStatement)?.body
                            if(body is PsiExpressionStatement) {
                                val saved=vars.toMutableMap()
                                val savedHeap=heap.toMutableMap()
                                sources.add(eval(body.expression))
                                vars=saved;heap=savedHeap
                            } else if(body !is PsiThrowStatement) {
                                notes.add(listOf(place(arm),"Switch-Block nicht modelliert"))
                            }
                        }
                        step(e,"SELECT","switch","",*sources.toTypedArray())
                    }
                    is PsiCallExpression -> call(e)
                    else -> {notes.add(listOf(place(e),"Ausdruck nicht modelliert"));Value()}
                }
            }
            private fun call(e:PsiCallExpression):Value {
                val m=e.resolveMethod()
                val ref=(e as? PsiMethodCallExpression)?.methodExpression
                val name=ref?.referenceName ?: m?.name ?: "?"
                val recv=if(e is PsiNewExpression) step(e,"NEW",e.classReference?.referenceName ?: name)
                    else ref?.qualifierExpression?.let { eval(it) } ?: Value(null,self)
                val args=e.argumentList?.expressions?.map{eval(it)} ?: emptyList()
                val cls=m?.containingClass
                val type=cls?.name.orEmpty()
                if(e is PsiNewExpression) {
                    if(cls?.qualifiedName+"#<init>" in conversions)
                        return step(e,"TRANSFORM",type,"",*args.toTypedArray())
                    if(cls?.isRecord==true) cls.recordComponents.zip(args).forEach { (p,x) ->
                        val key=ids[p] ?: return@forEach
                        heap[recv.obj to key]=step(e,"WRITE",p.name,key,x)
                    } else if(m!=null && m in ids && m.body!=null) run(m,recv.obj,args)
                    return recv
                }
                if(m!=null && m in ids && m.body!=null) {
                    val out=run(m,recv.obj,args)
                    return if(out.id==null) Value() else step(e,"RETURN","$name()","",out)
                }
                if(cls?.isRecord==true && args.isEmpty() && cls.recordComponents.any { it.name==name })
                    return read(e,recv.obj,ids[cls]+"#"+name)
                if(cls?.qualifiedName+"#"+name in conversions)
                    return step(e,"TRANSFORM","$name()","",*(args+recv).toTypedArray())
                if(name=="save" && type.endsWith("Repository") && args.size==1) {
                    var found=false
                    for((slot,x) in heap) {
                        if(slot.first!=args[0].obj) continue
                        val f=fields[slot.second] ?: continue
                        val table=attr(f.containingClass ?: continue,"Table") ?: continue
                        val column=attr(f,"Column") ?: continue
                        step(e,"DB","$table.$column",slot.second,x);found=true
                    }
                    if(found) return args[0]
                }
                if(type.endsWith("Audit") && name=="write")
                    return step(e,"AUDIT","Audit.write","",*args.toTypedArray())
                notes.add(listOf(place(e),"Offene Grenze · $type.$name"))
                step(e,"UNKNOWN","$type.$name","",*(args+recv).toTypedArray())
                return Value()
            }
        }
    }
}
