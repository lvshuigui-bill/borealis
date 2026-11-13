package launcher.ui

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JFileChooser
import javax.swing.UIManager
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * 系统文件选择器。
 *
 * Linux 优先调用 zenity / kdialog / yad（GTK 系统对话框），macOS 用 osascript，
 * Windows 用 PowerShell 的 FolderBrowserDialog / OpenFileDialog；只有这些工具都不可用时
 * 才退回 Swing JFileChooser。这样不会在 GNOME/KDE 上弹出自带的 Motif 风格窗口。
 */
object SystemDialogs {

    fun pickDirectory(title: String = "选择文件夹", initial: String? = null): Path? =
        pick(title, directory = true, extension = null, multiple = false, initial = initial).firstOrNull()

    fun pickFile(title: String, extension: String, initial: String? = null): Path? =
        pick(title, directory = false, extension = extension, multiple = false, initial = initial).firstOrNull()

    fun pickFiles(title: String, extension: String, initial: String? = null): List<Path> =
        pick(title, directory = false, extension = extension, multiple = true, initial = initial)

    private sealed interface Result {
        data class Ok(val paths: List<Path>) : Result
        data object Cancelled : Result
        data object Unavailable : Result
    }

    private fun pick(
        title: String,
        directory: Boolean,
        extension: String?,
        multiple: Boolean,
        initial: String?,
    ): List<Path> {
        val os = System.getProperty("os.name").lowercase()
        val result = when {
            os.contains("linux") -> linux(title, directory, extension, multiple, initial)
            os.contains("mac") -> mac(title, directory, extension, multiple, initial)
            os.contains("win") -> windows(title, directory, extension, multiple, initial)
            else -> Result.Unavailable
        }
        return when (result) {
            is Result.Ok -> result.paths
            Result.Cancelled -> emptyList()
            Result.Unavailable -> swing(title, directory, extension, multiple, initial).orEmpty()
        }
    }

    // -----------------------------------------------------------------------
    // Linux
    // -----------------------------------------------------------------------

    private fun linux(
        title: String,
        directory: Boolean,
        extension: String?,
        multiple: Boolean,
        initial: String?,
    ): Result {
        val start = initialDirectory(initial)
        val zenity = which("zenity")
        if (zenity != null) {
            val cmd = mutableListOf(zenity, "--file-selection", "--title=$title")
            if (directory) cmd += "--directory"
            if (multiple) {
                cmd += "--multiple"
                cmd += "--separator=|"
            }
            if (!directory && extension != null) {
                cmd += "--file-filter=${extension.uppercase()} (*.$extension) | *.$extension"
                cmd += "--file-filter=所有文件 | *"
            }
            cmd += "--filename=${start.trimEnd('/')}/"
            val r = run(cmd)
            when {
                r.code == 0 -> parsePaths(r.output).takeIf { it.isNotEmpty() }?.let { return Result.Ok(it) } ?: return Result.Cancelled
                r.code == 1 -> return Result.Cancelled
            }
        }
        val kdialog = which("kdialog")
        if (kdialog != null) {
            val cmd = if (directory) {
                mutableListOf(kdialog, "--getexistingdirectory", start, "--title", title)
            } else {
                mutableListOf(kdialog, "--getopenfilename", start, extension?.let { "$it|$it 文件" } ?: "*", "--title", title, "--multiple")
            }
            val r = run(cmd)
            if (r.code == 0) {
                val paths = parsePaths(r.output)
                if (paths.isNotEmpty()) return Result.Ok(paths)
                return Result.Cancelled
            }
            if (r.code == 1) return Result.Cancelled
        }
        val yad = which("yad")
        if (yad != null) {
            val cmd = mutableListOf(yad, "--file", "--title=$title")
            if (directory) cmd += "--directory"
            if (multiple) {
                cmd += "--multiple"
                cmd += "--separator=|"
            }
            if (!directory && extension != null) cmd += "--file-filter=*.$extension"
            cmd += "--filename=${start.trimEnd('/')}/"
            val r = run(cmd)
            if (r.code == 0) {
                val paths = parsePaths(r.output)
                if (paths.isNotEmpty()) return Result.Ok(paths)
                return Result.Cancelled
            }
            if (r.code == 1) return Result.Cancelled
        }
        return Result.Unavailable
    }

    // -----------------------------------------------------------------------
    // macOS / Windows
    // -----------------------------------------------------------------------

    private fun mac(
        title: String,
        directory: Boolean,
        extension: String?,
        multiple: Boolean,
        initial: String?,
    ): Result {
        val prompt = title.replace("\"", "\\\"")
        val script = when {
            directory -> "POSIX path of (choose folder with prompt \"$prompt\")"
            multiple -> """
                set xs to choose file with prompt "$prompt"${extension?.let { " of type {\"$it\"}" } ?: ""} with multiple selections allowed
                set out to ""
                repeat with x in xs
                    set out to out & POSIX path of x & linefeed
                end repeat
                return out
            """.trimIndent()
            else -> "POSIX path of (choose file with prompt \"$prompt\"${extension?.let { " of type {\"$it\"}" } ?: ""})"
        }
        val r = run(listOf("osascript", "-e", script))
        return when (r.code) {
            0 -> parsePaths(r.output).takeIf { it.isNotEmpty() }?.let { Result.Ok(it) } ?: Result.Cancelled
            1 -> Result.Cancelled
            else -> Result.Unavailable
        }
    }

    private fun windows(
        title: String,
        directory: Boolean,
        extension: String?,
        multiple: Boolean,
        initial: String?,
    ): Result {
        val safeTitle = title.replace("'", "''")
        val start = initialDirectory(initial).replace("'", "''")
        val script = if (directory) {
            """
                Add-Type -AssemblyName System.Windows.Forms
                ${'$'}d = New-Object System.Windows.Forms.FolderBrowserDialog
                ${'$'}d.Description = '$safeTitle'
                ${'$'}d.SelectedPath = '$start'
                if (${'$'}d.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK) { [Console]::Out.Write(${'$'}d.SelectedPath) }
            """.trimIndent()
        } else {
            """
                Add-Type -AssemblyName System.Windows.Forms
                ${'$'}d = New-Object System.Windows.Forms.OpenFileDialog
                ${'$'}d.Title = '$safeTitle'
                ${'$'}d.InitialDirectory = '$start'
                ${'$'}d.Filter = '${extension?.let { "${it.uppercase()} (*.$it)|*.$it|" } ?: ""}所有文件 (*.*)|*.*'
                ${'$'}d.Multiselect = ${if (multiple) "true" else "false"}
                if (${'$'}d.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK) { [Console]::Out.Write((${'$'}d.FileNames -join [Environment]::NewLine)) }
            """.trimIndent()
        }
        val powershell = which("powershell") ?: which("pwsh") ?: return Result.Unavailable
        val r = run(listOf(powershell, "-NoProfile", "-STA", "-Command", script))
        return when (r.code) {
            0 -> parsePaths(r.output).takeIf { it.isNotEmpty() }?.let { Result.Ok(it) } ?: Result.Cancelled
            1 -> Result.Cancelled
            else -> Result.Unavailable
        }
    }

    // -----------------------------------------------------------------------
    // 工具
    // -----------------------------------------------------------------------

    private data class RunResult(val code: Int, val output: String)

    private fun run(cmd: List<String>): RunResult = runCatching {
        val p = ProcessBuilder(cmd).redirectErrorStream(true).start()
        val output = p.inputStream.bufferedReader().use { it.readText() }
        val code = p.waitFor()
        RunResult(code, output)
    }.getOrElse { RunResult(-1, "") }

    private fun which(name: String): String? {
        val path = System.getenv("PATH").orEmpty()
        return path.split(File.pathSeparator)
            .asSequence()
            .filter { it.isNotBlank() }
            .map { Path.of(it, name) }
            .firstOrNull { Files.isExecutable(it) }
            ?.toString()
    }

    private fun initialDirectory(initial: String?): String {
        val home = Path.of(System.getProperty("user.home"))
        val path = initial?.takeIf { it.isNotBlank() }?.let { runCatching { Path.of(it) }.getOrNull() }
        return when {
            path == null -> home.toString()
            Files.isDirectory(path) -> path.toAbsolutePath().toString()
            path.parent != null -> path.parent.toAbsolutePath().toString()
            else -> home.toString()
        }
    }

    private fun parsePaths(output: String): List<Path> {
        val text = output.trim()
        if (text.isEmpty()) return emptyList()
        val parts = if (text.contains("|")) text.split("|") else text.lines()
        return parts.mapNotNull { raw ->
            val line = raw.trim().removePrefix("file://")
            if (line.isBlank()) return@mapNotNull null
            val looksAbsolute = line.startsWith("/") || Regex("^[A-Za-z]:[\\\\/]").containsMatchIn(line)
            if (!looksAbsolute) return@mapNotNull null
            runCatching { Path.of(line) }.getOrNull()
        }
    }

    private fun swing(
        title: String,
        directory: Boolean,
        extension: String?,
        multiple: Boolean,
        initial: String?,
    ): List<Path>? {
        runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
        val chooser = JFileChooser().apply {
            dialogTitle = title
            fileSelectionMode = if (directory) JFileChooser.DIRECTORIES_ONLY else JFileChooser.FILES_ONLY
            isMultiSelectionEnabled = multiple && !directory
            currentDirectory = File(initialDirectory(initial))
            if (!directory && extension != null) {
                fileFilter = FileNameExtensionFilter("$extension 文件", extension)
            }
        }
        if (chooser.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) return null
        return chooser.selectedFiles?.map { it.toPath() }.orEmpty()
    }
}
