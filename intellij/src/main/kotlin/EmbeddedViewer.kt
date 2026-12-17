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
    fun create(parent: Disposable, navigate: (String) -> Unit): Viewer? {
        if (!JBCefApp.isSupported()) return null
        val browser = JBCefBrowser()
        Disposer.register(parent, browser)
        val query = JBCefJSQuery.create(browser as JBCefBrowserBase)
        Disposer.register(parent, query)
        query.addHandler { id ->
            ApplicationManager.getApplication().invokeLater { navigate(id) }
            null
        }
        val bridge = "window.atlasOpen = function(id){ ${query.inject("id")} };"
        return Viewer(browser.component) { html -> browser.loadHTML(html.replaceFirst("/*IDE_BRIDGE*/", bridge)) }
    }
}
