package atlas

import com.intellij.openapi.progress.ProgressManager
import com.intellij.psi.*

private fun PsiModifierListOwner.tag(name:String)=modifierList?.annotations?.firstOrNull {
    it.nameReferenceElement?.referenceName==name
}
private fun PsiAnnotation?.attr(name:String)=(this?.findDeclaredAttributeValue(name) as? PsiLiteralExpression)?.value
private val sql=Regex("""(?is)^\s*(select\s+.+?\s+from\s+|insert\s+into\s+|delete\s+from\s+|merge\s+into\s+|update\s+\S+\s+set\s+|with\s+\w+\s+as\s*\(|from\s+\S+)""")
private val header=Regex("""[\w.]+(?:[;|,\t][\w.]+){1,}""")

internal fun migrationModel(classes:Collection<PsiClass>,ids:Map<PsiElement,String>,place:(PsiElement)->String):Map<String,Any> {
    val objects=mutableListOf<Map<String,Any>>()
    val inputs=mutableListOf<Map<String,String>>()
    val queries=mutableListOf<Map<String,String>>()
    val rules=mutableListOf<Map<String,Any>>()
    for(c in classes){
        ProgressManager.checkCanceled()
        val key=ids[c] ?: continue
        val variables:List<PsiVariable> = if(c.isRecord)c.recordComponents.toList() else c.fields.toList()
        val fields=variables.filterNot { it.hasModifierProperty(PsiModifier.STATIC) }.mapNotNull { f ->
            val id=ids[f] ?: return@mapNotNull null
            val getter=c.findMethodsByName("get"+f.name.orEmpty().replaceFirstChar { it.uppercase() },false)
                .firstOrNull { it.parameterList.parametersCount==0 }
            fun annotation(name:String)=f.tag(name) ?: getter?.tag(name)
            val column=annotation("Column")
            val join=annotation("JoinColumn")
            val primary=annotation("Id")!=null || annotation("EmbeddedId")!=null
            val required=primary || column.attr("nullable")==false || join.attr("nullable")==false ||
                annotation("ManyToOne").attr("optional")==false || annotation("OneToOne").attr("optional")==false ||
                listOf("NotNull","NotBlank","NotEmpty").any { annotation(it)!=null }
            val type=f.type
            val many=type is PsiArrayType || type.presentableText.substringBefore('<') in
                setOf("List","Set","Map","Collection","Iterable","ArrayList","HashSet","SortedSet")
            val base=when {
                type is PsiArrayType -> type.componentType
                type is PsiClassType && (many || type.presentableText.startsWith("Optional<")) -> type.parameters.lastOrNull()
                else -> type
            }
            val ref=if(base is PsiWildcardType)base.bound else base
            val target=(ref as? PsiClassType)?.resolve()?.let { ids[it] }.orEmpty()
            val relation=when {
                annotation("ManyToMany")!=null -> "n:m"
                annotation("ManyToOne")!=null -> "n:1"
                annotation("OneToMany")!=null -> "1:n"
                annotation("OneToOne")!=null -> "1:1"
                target.isEmpty() -> ""
                many -> "1:n"
                else -> "1:1"
            }
            mapOf("id" to id,"name" to f.name.orEmpty(),"type" to type.presentableText,
                "column" to (column.attr("name") ?: ""),"required" to required,
                "length" to (column.attr("length") ?: annotation("Size").attr("max")),
                "primaryKey" to primary,"generated" to (annotation("GeneratedValue")!=null),
                "relation" to relation,"join" to (join.attr("name") ?: ""),
                "referencedColumn" to (join.attr("referencedColumnName") ?: ""),
                "mappedBy" to (annotation("OneToMany").attr("mappedBy") ?: annotation("OneToOne").attr("mappedBy") ?: ""),
                "target" to target,"at" to place(f))
        }
        if(fields.isNotEmpty())objects.add(mapOf("id" to key,"name" to c.name.orEmpty(),
            "table" to (c.tag("Table").attr("name") ?: ""),"schema" to (c.tag("Table").attr("schema") ?: ""),
            "fields" to fields,"at" to place(c)))
        c.accept(object:JavaRecursiveElementWalkingVisitor(){
            fun enclosing(e:PsiElement)=com.intellij.psi.util.PsiTreeUtil.getParentOfType(e,PsiMethod::class.java)?.let { ids[it] } ?: key
            override fun visitClass(aClass:PsiClass){ if(aClass==c)super.visitClass(aClass) }
            override fun visitNewExpression(expression:PsiNewExpression){
                val record=expression.classReference?.resolve() as? PsiClass
                if(record?.isRecord==true){
                    val args=expression.argumentList?.expressions.orEmpty()
                    if(args.size==record.recordComponents.size)record.recordComponents.zip(args).forEach { (component,arg) ->
                        val field=ids[component] ?: return@forEach
                        val trailing=generateSequence(arg.nextSibling){ it.nextSibling }.firstOrNull { it !is PsiWhiteSpace }
                        val comment=(trailing as? PsiComment)?.text?.removePrefix("/*")?.removeSuffix("*/")?.trim().orEmpty()
                        inputs.add(mapOf("field" to field,"method" to enclosing(expression),"expression" to arg.text.take(160),
                            "hint" to comment.take(120),"at" to place(arg)))
                    }
                }
                super.visitNewExpression(expression)
            }
            override fun visitLiteralExpression(expression:PsiLiteralExpression){
                val value=expression.value as? String ?: return
                val call=expression.parent?.parent as? PsiMethodCallExpression
                val kind=when {
                    sql.containsMatchIn(value) -> "SQL"
                    header.matches(value) && (value.contains('.') || call?.parent is PsiField) -> "Dateikopf"
                    call?.methodExpression?.referenceName?.startsWith("get")==true &&
                        call.methodExpression.qualifierExpression?.type?.canonicalText=="java.sql.ResultSet" -> "JDBC"
                    else -> return
                }
                queries.add(mapOf("sql" to value,"at" to place(expression),"method" to enclosing(expression),"kind" to kind))
            }
        })
        for(m in c.methods){
            val body=m.body ?: continue
            val id=ids[m] ?: continue
            val branches=decisionBranches(body,place)
            if(branches.isNotEmpty())rules.add(mapOf("id" to id,"name" to (c.name+"."+m.name),
                "method" to id,"at" to place(m),"branches" to branches))
        }
    }
    return mapOf("inputs" to inputs,"objects" to objects,"queries" to queries,"rules" to rules)
}

private fun decisionBranches(body:PsiCodeBlock,place:(PsiElement)->String):List<Map<String,String>> {
    val branches=mutableListOf<Map<String,String>>()
    if((body.statements.singleOrNull() as? PsiReturnStatement)?.returnValue is PsiReferenceExpression)return branches
    fun and(a:String,b:String)=if(a.isEmpty()) b else "($a) && ($b)"
    // A terminal arm determines which inputs can reach the next statement.
    fun visit(e:PsiElement?,condition:String):Boolean {
        if(e==null)return false
        fun emit(result:String,kind:String){
            branches.add(mapOf("condition" to condition.ifBlank { "Immer" },"result" to result,
                "at" to place(e),"kind" to kind))
        }
        when(e){
            is PsiBlockStatement -> return visit(e.codeBlock,condition)
            is PsiCodeBlock -> {
                var guard=condition
                for(s in e.statements){
                    if(s is PsiIfStatement){
                        val test=s.condition?.text ?: continue
                        val yes=visit(s.thenBranch,and(guard,test))
                        val no=visit(s.elseBranch,and(guard,"!($test)"))
                        if(yes && no)return true
                        if(yes || no)guard=and(guard,if(yes)"!($test)" else test)
                    }else if(visit(s,guard))return true
                }
            }
            is PsiIfStatement -> {
                val test=e.condition?.text ?: return false
                val yes=visit(e.thenBranch,and(condition,test))
                val no=visit(e.elseBranch,and(condition,"!($test)"))
                return yes && no
            }
            is PsiReturnStatement -> {
                if(e.returnValue==null && condition.isNotEmpty())emit("return","return")
                else visit(e.returnValue,condition)
                return true
            }
            is PsiThrowStatement -> { emit(e.text,"throw"); return true }
            is PsiYieldStatement -> { visit(e.expression,condition);return true }
            is PsiConditionalExpression -> {
                val test=e.condition.text
                visit(e.thenExpression,and(condition,test))
                visit(e.elseExpression,and(condition,"!($test)"))
                return true
            }
            is PsiSwitchBlock -> {
                val selector=e.expression?.text.orEmpty()
                var branch=condition
                for(s in e.body?.statements.orEmpty()){
                    if(s is PsiSwitchLabelStatementBase){
                        val labels=s.caseLabelElementList?.text.orEmpty()
                        branch=and(condition,if(s.text.startsWith("default"))"$selector · sonst" else "$selector ∈ {$labels}")
                        if(s is PsiSwitchLabeledRuleStatement){
                            val arm=s.body
                            if(arm is PsiExpressionStatement)visit(arm.expression,branch) else visit(arm,branch)
                        }
                    }else visit(s,branch)
                }
                return e is PsiSwitchExpression
            }
            is PsiExpressionStatement -> if(condition.isNotEmpty())emit(e.expression.text,"statement")
            is PsiExpression -> emit(e.text,"return")
            is PsiTryStatement -> {
                visit(e.tryBlock,condition)
                for(handler in e.catchSections)visit(handler.catchBlock,and(condition,"catch "+handler.parameter?.text.orEmpty()))
                visit(e.finallyBlock,condition)
            }
        }
        return false
    }
    visit(body,"")
    return branches
}
