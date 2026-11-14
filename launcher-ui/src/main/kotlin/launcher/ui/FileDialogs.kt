package launcher.ui

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JFileChooser
import javax.swing.UIManager
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * 系统文件选择器。使用 Swing 原生实现，Linux / macOS / Windows 行为一致；
 * 只在用户主动点击导入/导出时调用，不会在无头测试路径上触发。
 */
object FileDialogs {

    fun pickJars(): List<Path> {
        val chooser = chooser("选择模组文件", initial = null)
        chooser.fileSelectionMode = JFileChooser.FILES_ONLY
        chooser.isMultiSelectionEnabled = true
        chooser.fileFilter = FileNameExtensionFilter("Minecraft 模组 (*.jar)", "jar")
        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return emptyList()
        return chooser.selectedFiles?.map { it.toPath() }.orEmpty()
    }

    fun pickDirectory(title: String, initial: String? = null): Path? {
        val chooser = chooser(title, initial)
        chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        chooser.isMultiSelectionEnabled = false
        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return null
        return chooser.selectedFile?.toPath()
    }

    fun saveText(title: String, defaultName: String, text: String): Path? {
        val chooser = chooser(title, initial = null)
        chooser.fileSelectionMode = JFileChooser.FILES_ONLY
        chooser.selectedFile = File(defaultName)
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return null
        val target = chooser.selectedFile?.toPath() ?: return null
        return runCatching {
            target.parent?.let { Files.createDirectories(it) }
            Files.writeString(target, text)
            target
        }.getOrNull()
    }

    private fun chooser(title: String, initial: String?): JFileChooser {
        runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
        val chooser = JFileChooser()
        chooser.dialogTitle = title
        val start = initial?.takeIf { it.isNotBlank() }?.let { runCatching { Path.of(it).toFile() }.getOrNull() }
            ?: Path.of(System.getProperty("user.home")).toFile()
        chooser.currentDirectory = if (start.isDirectory) start else start.parentFile ?: start
        return chooser
    }
}
