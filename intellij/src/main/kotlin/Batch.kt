package atlas

import com.intellij.psi.*
import com.intellij.psi.util.PsiTreeUtil
import com.google.gson.Gson
import java.io.File

internal data class BatchStep(val name:String,val config:String,val reader:String,val processor:String,val writer:String,
                             val decoding:Set<String>,val mapping:Set<String>,val saves:List<String>)

/** Traverse a single builder expression. Never join callbacks on their generic item type. */
internal fun batchSteps(methods:List<PsiMethod>,ids:Map<PsiElement,String>,edges:Collection<Edge>):List<BatchStep> {
    val calls=edges.filter { it.kind=="CALLS" }.groupBy({it.a},{it.b})
    fun reachable(root:String):Set<String> {
        val seen=mutableSetOf<String>()
        val pending=ArrayDeque(listOf(root))
        while(pending.isNotEmpty()){
            val id=pending.removeFirst()
            if(seen.add(id)) pending.addAll(calls[id].orEmpty())
        }
        return seen
    }
    val result=mutableListOf<BatchStep>()
    for(m in methods){
        if(m.returnType?.presentableText!="Step")continue
        for(start in PsiTreeUtil.findChildrenOfType(m.body,PsiNewExpression::class.java)){
            if(start.classReference?.referenceName!="StepBuilder")continue
            val name=(start.argumentList?.expressions?.firstOrNull() as? PsiLiteralExpression)?.value as? String ?: continue
            val roles=mutableMapOf<String,PsiMethod>()
            var current:PsiExpression=start
            while(true){
                val ref=current.parent as? PsiReferenceExpression ?: break
                val call=ref.parent as? PsiMethodCallExpression ?: break
                current=call
                val role=ref.referenceName ?: continue
                val method=when(role){"reader"->"read";"processor"->"process";"writer"->"write";else->continue}
                val arg=call.argumentList.expressions.singleOrNull() ?: continue
                val cls=(arg.type as? PsiClassType)?.resolve() ?: continue
                cls.findMethodsByName(method,true).singleOrNull { it.body!=null &&
                    it.parameterList.parametersCount==(if(role=="reader")0 else 1) }?.let { roles[role]=it }
            }
            val reader=roles["reader"]?.let { ids[it] } ?: continue
            val processor=roles["processor"]?.let { ids[it] } ?: continue
            val writer=roles["writer"]?.let { ids[it] } ?: continue
            val writeMethods=reachable(writer)
            val saves=methods.filter { ids[it] in writeMethods }.flatMap { body ->
                PsiTreeUtil.findChildrenOfType(body.body,PsiMethodCallExpression::class.java)
                    .filter { it.methodExpression.referenceName in setOf("save","saveAll","persist","merge","update","batchUpdate") }
                    .map { it.methodExpression.text.take(120) }
            }
            result.add(BatchStep(name,ids.getValue(m),reader,processor,writer,reachable(reader),reachable(processor),saves))
        }
    }
    return result
}

internal data class Observation(val job:String,val step:String,val execution:Long,val time:String,
    val origin:String,val source:String,val target:String,val column:String,val key:String,
    val input:String,val expected:String,val stored:String,val status:String)

internal fun observations(roots:Set<File>,steps:List<BatchStep>,focus:String):List<Observation> {
    val names=steps.groupingBy { it.name }.eachCount().filterValues { it==1 }.keys
    val field=focus.substringAfter(':')
    return roots.map { File(it,"target/codeatlas-commits.json") }.distinct().filter {
        it.isFile && it.length() in 1..8_000_000L
    }.flatMap { file ->
        try {
            file.bufferedReader().use { Gson().fromJson(it,Array<Observation?>::class.java) }.orEmpty().filterNotNull()
                .filter { it.step in names && (field.isEmpty() || it.source==field || it.target==field) }
        } catch (_:java.io.IOException) { emptyList() }
          catch (_:com.google.gson.JsonParseException) { emptyList() }
    }
}

