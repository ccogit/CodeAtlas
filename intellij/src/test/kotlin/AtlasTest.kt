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

    fun testMigrationSources() {
        IdeaTestUtil.setProjectLanguageLevel(project, LanguageLevel.JDK_21)
        val root = File("../demo")
        val objects = listOf("Vertrag","Vorgang","Partner","Risiko","Beitrag","Deckung","Selbstbeteiligung")
        val needed = objects.flatMap { listOf("$it.java","Host$it.java") }.toSet() + setOf("TargetChecks.java",
            "PolicyAssembler.java", "MigrationException.java", "BadRecord.java", "HostPolicy.java")
        for (module in listOf("domain","rules","storage","mapping")) {
            for (file in File(root, "$module/src/main/java").walkTopDown()) {
                if (file.extension=="java" && (module=="rules" || file.name in needed))
                    myFixture.addFileToProject("lab/migration/$module/"+file.name, file.readText())
            }
        }
        val field = myFixture.findClass("lab.migration.storage.Beitrag").findFieldByName("annualPremium",false)!!
        val data = JsonParser.parseString(Analyzer(project).scan(field,null).json).asJsonObject
        val nodes = data["nodes"].asJsonArray.map { it.asJsonObject }
        val incoming = data["edges"].asJsonArray.map { it.asJsonObject }.groupBy { it["b"].asString }
        for(line in File(root,"lineage.csv").readLines().drop(1)) {
            val parts = line.split(';')
            val pending = ArrayDeque(nodes.filter {
                it["kind"].asString=="WRITE" && it["field"].asString.endsWith(".storage."+parts[2].replace('.','#'))
            }.map { it["id"].asString })
            val seen = mutableSetOf<String>()
            while(pending.isNotEmpty()){
                val id=pending.removeFirst()
                if(seen.add(id)) incoming[id].orEmpty().forEach { pending.add(it["a"].asString) }
            }
            val sources=nodes.filter {
                it["id"].asString in seen && it["field"].asString.contains(".domain.Host")
            }.map { it["field"].asString.substringAfterLast('.').replace('#','.') }
                .filter { !it.startsWith("HostPolicy.") }.toSet()
            check(sources==parts[1].split(',').toSet()) { "Wrong sources for ${parts[2]}: $sources (expected ${parts[1]})" }
        }
    }
}
