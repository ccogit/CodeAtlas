package atlas

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.Disposer
import com.intellij.ui.jcef.JBCefApp
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefBrowserBase
import com.intellij.ui.jcef.JBCefJSQuery
import javax.swing.JComponent

internal class Viewer(val component: JComponent, val render: (String) -> Unit)

/**
 * The only class that touches JCEF. The browser is a separate IDE plugin that can be disabled,
 * so a missing class must not keep the tool window from opening.
 */
internal object EmbeddedViewer {
    fun create(parent: Disposable, project: com.intellij.openapi.project.Project, navigate: (String) -> Unit): Viewer? {
        if (!JBCefApp.isSupported()) return null
        val browser = JBCefBrowser()
        Disposer.register(parent, browser)
        val query = JBCefJSQuery.create(browser as JBCefBrowserBase)
        Disposer.register(parent, query)
        query.addHandler { id ->
            ApplicationManager.getApplication().invokeLater { navigate(id) }
            null
        }
        val state = com.intellij.ide.util.PropertiesComponent.getInstance(project)
        val save = JBCefJSQuery.create(browser as JBCefBrowserBase)
        Disposer.register(parent, save)
        save.addHandler { json ->
            state.setValue("codeatlas.migration.v1", json)
            null
        }
        val bridge = "window.atlasOpen = function(id){ ${query.inject("id")} };"
        return Viewer(browser.component) { html ->
            val previous=com.google.gson.Gson().toJson(state.getValue("codeatlas.migration.v1"))
            val editing=if(html.contains("/*ATLAS_EDITS*/"))
                "window.atlasEdits=$previous;window.atlasSave=function(json){ ${save.inject("json")} };" else ""
            browser.loadHTML(html.replaceFirst("/*IDE_BRIDGE*/", bridge+editing))
        }
    }
}
