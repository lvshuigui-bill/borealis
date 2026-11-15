package launcher.ui

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.UIManager
import javax.swing.filechooser.FileNameExtensionFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 系统文件选择器。
 *
 * Linux 优先走 zenity（GNOME/GTK 系统对话框，与桌面环境一致），
 * macOS 走 AWT 原生 FileDialog，其余平台回退 Swing JFileChooser。
 * 对话框是阻塞式的，调用方必须放在 IO 线程（本类内部已 withContext(Dispatchers.IO)）。
 */
object FileDialogs {

    private val osName = System.getProperty("os.name").orEmpty().lowercase()
    private val isLinux = osName.contains("linux")
    private val isMac = osName.contains("mac")

    suspend fun pickJars(): List<Path> = withContext(Dispatchers.IO) {
        if (isLinux) {
            val result = runZenity(
                "--file-selection",
                "--multiple",
                "--separator=|",
                "--title=选择模组文件",
                "--file-filter=Minecraft 模组 (*.jar) | *.jar",
            )
            if (result != null) {
                if (result.exitCode != 0) return@withContext emptyList()
                return@withContext result.output
                    .split('|')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { Path.of(it) }
            }
        }
        onEdt {
            val chooser = chooser("选择模组文件", initial = null)
            chooser.fileSelectionMode = JFileChooser.FILES_ONLY
            chooser.isMultiSelectionEnabled = true
            chooser.fileFilter = FileNameExtensionFilter("Minecraft 模组 (*.jar)", "jar")
            if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) emptyList()
            else chooser.selectedFiles?.map { it.toPath() }.orEmpty()
        }
    }

    suspend fun pickDirectory(title: String, initial: String? = null): Path? = withContext(Dispatchers.IO) {
        if (isLinux) {
            val result = runZenity(
                "--file-selection",
                "--directory",
                "--title=" + title,
                "--filename=" + initialDirectory(initial) + File.separator,
            )
            if (result != null) {
                if (result.exitCode != 0) return@withContext null
                val path = result.output.trim()
                return@withContext if (path.isEmpty()) null else Path.of(path)
            }
        }
        if (isMac) return@withContext macDirectory(title, initial)
        onEdt {
            val chooser = chooser(title, initial)
            chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            chooser.isMultiSelectionEnabled = false
            if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) null
            else chooser.selectedFile?.toPath()
        }
    }

    suspend fun saveText(title: String, defaultName: String, text: String): Path? = withContext(Dispatchers.IO) {
        val target = if (isLinux) {
            val result = runZenity(
                "--file-selection",
                "--save",
                "--confirm-overwrite",
                "--title=" + title,
                "--filename=" + defaultName,
            )
            if (result == null) {
                onEdt {
                    val chooser = chooser(title, initial = null)
                    chooser.fileSelectionMode = JFileChooser.FILES_ONLY
                    chooser.selectedFile = File(defaultName)
                    if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) null
                    else chooser.selectedFile?.toPath()
                }
            } else if (result.exitCode != 0) {
                return@withContext null
            } else {
                result.output.trim().takeIf { it.isNotEmpty() }?.let { Path.of(it) }
            }
        } else {
            onEdt {
                val chooser = chooser(title, initial = null)
                chooser.fileSelectionMode = JFileChooser.FILES_ONLY
                chooser.selectedFile = File(defaultName)
                if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) null
                else chooser.selectedFile?.toPath()
            }
        } ?: return@withContext null
        runCatching {
            target.parent?.let { Files.createDirectories(it) }
            Files.writeString(target, text)
            target
        }.getOrNull()
    }

    // -----------------------------------------------------------------------
    // 平台实现
    // -----------------------------------------------------------------------

    private class ZenityResult(val exitCode: Int, val output: String)

    /** 启动 zenity 并等待关闭；返回 null 表示 zenity 不可用（调用方回退 Swing）。 */
    private fun runZenity(vararg args: String): ZenityResult? = runCatching {
        val command = mutableListOf("zenity")
        command.addAll(args)
        val process = ProcessBuilder(command).redirectErrorStream(false).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val code = process.waitFor()
        ZenityResult(code, output)
    }.getOrNull()

    private fun macDirectory(title: String, initial: String?): Path? = onEdt {
        System.setProperty("apple.awt.fileDialogForDirectories", "true")
        val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
        initial?.let { runCatching { dialog.directory = it } }
        dialog.isVisible = true
        System.clearProperty("apple.awt.fileDialogForDirectories")
        val directory = dialog.directory ?: return@onEdt null
        val file = dialog.file
        if (file.isNullOrBlank()) Path.of(directory) else Path.of(directory, file)
    }

    private fun <T> onEdt(block: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) return block()
        var value: Any? = null
        SwingUtilities.invokeAndWait { value = block() }
        @Suppress("UNCHECKED_CAST")
        return value as T
    }

    private fun initialDirectory(initial: String?): File {
        val start = initial?.takeIf { it.isNotBlank() }?.let { runCatching { Path.of(it).toFile() }.getOrNull() }
        val fallback = Path.of(System.getProperty("user.home")).toFile()
        if (start == null) return fallback
        return if (start.isDirectory) start else start.parentFile ?: fallback
    }

    private fun chooser(title: String, initial: String?): JFileChooser {
        runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
        val chooser = JFileChooser()
        chooser.dialogTitle = title
        chooser.currentDirectory = initialDirectory(initial)
        return chooser
    }
}
