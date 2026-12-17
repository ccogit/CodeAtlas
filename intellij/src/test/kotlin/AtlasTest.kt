package atlas

import com.google.gson.JsonParser
import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase
import com.intellij.testFramework.IdeaTestUtil
import com.intellij.pom.java.LanguageLevel
import java.io.File

class AtlasTest: LightJavaCodeInsightFixtureTestCase() {
    override fun getProjectDescriptor() = object: com.intellij.testFramework.LightProjectDescriptor() {
        override fun getSdk() = com.intellij.openapi.projectRoots.JavaSdk.getInstance().createJdk("CodeAtlas Java", System.getProperty("java.home"), false)
    }
    fun testLineage() {
        IdeaTestUtil.setProjectLanguageLevel(project, LanguageLevel.JDK_21)
        val root = File("../fixtures/customer-flow")
        for (f in root.walkTopDown().filter { it.extension=="java" })
            myFixture.addFileToProject("demo/"+f.name,f.readText())
        val entity=myFixture.findClass("demo.CustomerEntity")
        val field=entity.findFieldByName("email",false)!!
        val report=Analyzer(project).scan(field,null)
        val data=JsonParser.parseString(report.json).asJsonObject
        val nodes=data["nodes"].asJsonArray.map { it.asJsonObject }
        val edges=data["edges"].asJsonArray.map { it.asJsonObject }
        fun reachable(start:String):Set<String> {
            val ids=nodes.filter{it["kind"].asString==start}.map{it["id"].asString}.toMutableSet()
            do {
                val changed=ids.addAll(edges.filter{it["a"].asString in ids}.map{it["b"].asString})
            } while(changed)
            return nodes.filter{it["id"].asString in ids}.map{it["kind"].asString}.toSet()
        }
        check(reachable("HTTP").containsAll(setOf("WRITE","DB","AUDIT"))) { report.json }
        check("DB" in reachable("WRITE") && "AUDIT" !in reachable("WRITE"))
        check(report.locations.getValue(data["focus"].asString).offset==field.textOffset)
        check(edges.any { it["kind"].asString=="CALLS" })
        check(edges.any { it["kind"].asString=="DEPENDS_ON" })
        val service=myFixture.findClass("demo.CustomerService")
        val method=service.findMethodsByName("register",false).single()
        val record=myFixture.findClass("demo.RegisterRequest").recordComponents.single()
        for ((target,view) in listOf(entity to "class", method to "method", record to "flow", null to "architecture")) {
            val result=Analyzer(project).scan(target,null)
            val state=JsonParser.parseString(result.json).asJsonObject
            check(state["view"].asString==view)
            if(target!=null) check(state["focus"].asString in result.locations)
        }
    }
}
