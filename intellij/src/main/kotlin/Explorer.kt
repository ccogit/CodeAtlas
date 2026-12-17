package atlas

import com.google.gson.Gson
import com.intellij.ide.BrowserUtil
import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.*
import com.intellij.openapi.application.*
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.*
import com.intellij.psi.*
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.ui.content.ContentFactory
import com.intellij.util.Alarm
import com.intellij.util.concurrency.AppExecutorUtil
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.*

private const val NAME = "CodeAtlas"
private fun window(project: Project) = ToolWindowManager.getInstance(project).getToolWindow(NAME)

abstract class InspectAction(private val type: Class<out PsiElement>?) : AnAction() {
    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    private fun subject(e: AnActionEvent): PsiElement? {
        val expected = type ?: return null
        val editor = e.getData(CommonDataKeys.EDITOR)
        val file = e.getData(CommonDataKeys.PSI_FILE)
        val offset = editor?.caretModel?.offset
        val leaf = if (offset != null) file?.findElementAt(offset) else null
        val selection = e.getData(CommonDataKeys.PSI_ELEMENT)
        val ref = leaf?.parent as? PsiReferenceExpression
        val item = ref?.resolve()
        if (expected==PsiField::class.java && item is PsiMethod && item.parameterList.parametersCount==0) {
            item.containingClass?.recordComponents?.firstOrNull { it.name==item.name }?.let { return it }
        }
        val candidate = when {
            expected == PsiField::class.java && leaf?.parent is PsiRecordComponent -> leaf.parent
            expected.isInstance(item) -> item
            expected.isInstance(selection) -> selection
            leaf != null -> PsiTreeUtil.getParentOfType(leaf, expected, false)
            selection is PsiJavaFile && expected == PsiClass::class.java -> selection.classes.firstOrNull()
            else -> null
        }
        return candidate?.takeIf { it.isValid && it.containingFile is PsiJavaFile }
    }

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabled = e.project != null && (type == null || subject(e) != null)
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val tw = window(project) ?: return
        val element = subject(e)
        if (type != null && element == null) return
        val pointer = element?.let { SmartPointerManager.createPointer(it) }
        val module = if (type == null) e.getData(LangDataKeys.MODULE)?.name else null
        tw.activate {
            (tw.contentManager.getContent(0)?.component as? Explorer)?.request(pointer, module)
        }
    }
}

class FieldAction : InspectAction(PsiField::class.java)
class MethodAction : InspectAction(PsiMethod::class.java)
class ClassAction : InspectAction(PsiClass::class.java)
class ModuleAction : InspectAction(null)

class AtlasWindow : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = Explorer(project)
        val content = ContentFactory.getInstance().createContent(panel, "", false)
        content.setDisposer(panel)
        toolWindow.contentManager.addContent(content)
    }
}

private class Explorer(val project: Project) : JPanel(BorderLayout()), Disposable {
    private val status = JLabel("CodeAtlas")
    private val auto = JCheckBox("Automatisch", true)
    private val timer = Alarm(Alarm.ThreadToUse.SWING_THREAD, this)
    private var selected: SmartPsiElementPointer<out PsiElement>? = null
    private var module: String? = null
    private var revision = 0
    private var dirty = false
    private var disposed = false
    private var pending: java.util.concurrent.Future<*>? = null
    private var locations: Map<String, Location> = emptyMap()
    private var viewer: Viewer? = null
    private var latest: Report? = null
    private var requested = false
    private var migration = false
    private val external = JButton("Im Browser öffnen").apply {
        isEnabled = false
        toolTipText = "Zeigt den aktuellen Graphen sofort im Standardbrowser"
        addActionListener { openInBrowser() }
    }
    private val list = JList<String>()
    private var keys: List<String> = emptyList()
    private val template = javaClass.getResourceAsStream("/viewer.html")!!.bufferedReader().use { it.readText() }

    init {
        val toolbar = JPanel(FlowLayout(FlowLayout.LEFT))
        toolbar.add(JButton("Migration").apply { addActionListener { request(null, null, true) } })
        toolbar.add(JButton("Architektur").apply { addActionListener { request(null, null) } })
        toolbar.add(JButton("Aktualisieren").apply { addActionListener { refresh() } })
        toolbar.add(external)
        toolbar.add(auto)
        toolbar.add(status)
        add(toolbar, BorderLayout.NORTH)
        viewer = try {
            EmbeddedViewer.create(this, project, ::navigate)
        } catch (error: LinkageError) {
            // The JCEF plugin is disabled or missing. Graphs open in the external browser instead.
            Logger.getInstance(Explorer::class.java).warn("CodeAtlas: no embedded browser", error)
            null
        }
        add(viewer?.component ?: JScrollPane(list), BorderLayout.CENTER)
        list.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) keys.getOrNull(list.selectedIndex)?.let { navigate(it) }
            }
        })
        EditorFactory.getInstance().eventMulticaster.addDocumentListener(object : DocumentListener {
            override fun documentChanged(event: DocumentEvent) {
                val file = FileDocumentManager.getInstance().getFile(event.document) ?: return
                if (file.extension != "java") return
                ApplicationManager.getApplication().invokeLater {
                    if (project.isDisposed || disposed || !auto.isSelected) return@invokeLater
                    if (!com.intellij.openapi.roots.ProjectFileIndex.getInstance(project).isInContent(file)) return@invokeLater
                    dirty = true
                    timer.cancelAllRequests()
                    if (isShowing) timer.addRequest({ refresh() }, 900)
                }
            }
        }, this)
        addHierarchyListener { if (isShowing && dirty && auto.isSelected) refresh() }
        timer.addRequest({ if (revision == 0) refresh() }, 150)
    }

    private fun navigate(id: String) {
        if (project.isDisposed || disposed) return
        val pos = locations[id] ?: return
        if (pos.file.isValid) OpenFileDescriptor(project, pos.file, pos.offset).navigate(true)
    }

    fun request(pointer: SmartPsiElementPointer<out PsiElement>?, name: String?, consulting: Boolean = false) {
        migration = consulting
        selected = pointer
        module = name
        requested = true
        refresh()
    }

    private fun refresh() {
        dirty = false
        timer.cancelAllRequests()
        pending?.cancel(false)
        val serial = ++revision
        val consulting = migration
        val pointer = selected
        val mod = module
        status.text = "Analysiere Java-Projekt …"
        pending = ReadAction.nonBlocking<Report> {
            val element = pointer?.element
            if (pointer != null && element == null) Report.empty("Symbol nicht mehr vorhanden")
            else Analyzer(project).scan(element, mod, consulting)
        }.inSmartMode(project).withDocumentsCommitted(project).expireWith(this)
            .finishOnUiThread(ModalityState.nonModal()) { report ->
                if (serial == revision && !disposed) showReport(report)
            }.submit(AppExecutorUtil.getAppExecutorService())
    }

    private fun showReport(report: Report) {
        locations = report.locations
        status.text = report.summary
        latest = report
        external.isEnabled = true
        val embedded = viewer
        if (embedded != null) {
            embedded.render(page(report))
        } else {
            status.text += " · Ohne JCEF: Graph im Browser, Doppelklick öffnet Quelltext"
            keys = locations.keys.toList()
            list.setListData(keys.map { report.labels[it] ?: it }.toTypedArray())
            // Only an explicit request opens a browser tab, never the rescan after an edit.
            if (requested) openInBrowser()
        }
        requested = false
    }

    private val flowTemplate by lazy {
        val elk = javaClass.getResourceAsStream("/elk/elk.bundled.js")!!.bufferedReader().use { it.readText() }
        template.replace("<!--ELK-->", "<script type='text/javascript'>$elk</script>")
    }
    private val migrationTemplate by lazy {
        val scripts=listOf("migration-data.js","migration-export.js","migration-ui.js").joinToString("\n") { name ->
            javaClass.getResourceAsStream("/$name")!!.bufferedReader().use { it.readText() }
        }
        val css=javaClass.getResourceAsStream("/migration.css")!!.bufferedReader().use { it.readText() }
        flowTemplate.replace("<!--MIGRATION_STYLE-->","<style>$css</style>").replace("/*MIGRATION_UI*/",scripts)
    }
    private fun page(report: Report) = if(report.json.contains("\"migration\":{"))
        migrationTemplate.replace("/*GRAPH*/", report.json)
    else (if (report.json.contains("\"view\":\"flow\"")) flowTemplate else template).replace("/*GRAPH*/", report.json)

    /** One file per project in the IDE cache, so reloading the tab shows the latest opened graph. */
    private fun openInBrowser() {
        val report = latest ?: return
        AppExecutorUtil.getAppExecutorService().execute {
            try {
                val file = Path.of(PathManager.getSystemPath(), "codeatlas", project.locationHash + ".html")
                Files.createDirectories(file.parent)
                Files.writeString(file, page(report))
                BrowserUtil.browse(file)
            } catch (error: IOException) {
                ApplicationManager.getApplication().invokeLater {
                    if (!disposed) status.text = "Browser-Ansicht fehlgeschlagen: ${error.message}"
                }
            }
        }
    }

    override fun dispose() { disposed=true; pending?.cancel(false); locations = emptyMap() }
}

internal data class Location(val file: VirtualFile, val offset: Int)
internal class Report(val json: String, val locations: Map<String,Location>,
                      val labels: Map<String,String>, val summary: String) {
    companion object {
        fun empty(message: String) = Report(Gson().toJson(mapOf("view" to "architecture",
            "nodes" to emptyList<String>(), "edges" to emptyList<String>(),
            "diagnostics" to listOf(listOf("CodeAtlas",message)))), emptyMap(),emptyMap(),message)
    }
}
