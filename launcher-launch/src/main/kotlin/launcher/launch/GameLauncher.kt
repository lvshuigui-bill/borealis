package launcher.launch

import java.nio.file.Files
import java.util.concurrent.TimeUnit
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * 游戏进程拉起与诊断（开发文档 5.4 节，必须项）：
 *
 * - stdout / stderr 各自独立协程读取，避免管道写满导致死锁；
 * - 全量写入日志文件（logs/launch-<时间>.log）；
 * - 内存保留最近 [bufferSize] 行，供 UI 失败对话框展示；
 * - 等待进程结束并返回退出码，"一闪而过"的失败从此可诊断。
 */
class GameLauncher(private val bufferSize: Int = 4000) {

    private val _output = MutableSharedFlow<String>(replay = 500, extraBufferCapacity = 2000)
    /** 游戏 stdout/stderr 行流（UI 订阅） */
    val output: SharedFlow<String> = _output.asSharedFlow()

    private val buffer = ArrayDeque<String>()
    private val lock = Any()

    @Volatile
    var lastExitCode: Int? = null
        private set

    @Volatile
    private var current: Process? = null

    /** 当前游戏进程 PID（未运行时为 null），供启动栏展示。 */
    val currentPid: Long?
        get() = current?.pid()

    fun tail(n: Int = 200): List<String> = synchronized(lock) { buffer.takeLast(n).toList() }

    /** 优雅停止：先 SIGTERM（游戏会走 "Stopping!" 正常退出路径），超时再 SIGKILL 兜底 */
    fun kill() {
        val p = current ?: return
        p.destroy()
        Thread {
            try {
                if (!p.waitFor(8, TimeUnit.SECONDS)) {
                    p.destroyForcibly()
                }
            } catch (_: InterruptedException) {
            }
        }.apply { isDaemon = true }.start()
    }

    /** 阻塞式运行（CLI 用）：拉起 → 读流 → 等待退出，返回退出码 */
    fun runBlocking(cmd: LaunchBuilder.Command, logFile: Path? = null, onLine: (String) -> Unit = {}): Int =
        kotlinx.coroutines.runBlocking { launch(cmd, logFile, onLine) }

    /** 协程式运行：拉起进程，等待其退出，返回退出码 */
    suspend fun launch(
        cmd: LaunchBuilder.Command,
        logFile: Path? = null,
        onLine: (String) -> Unit = {},
    ): Int = withContext(Dispatchers.IO) {
        val log = logFile?.let { f ->
            f.toFile().parentFile?.mkdirs()
            f
        }
        val pb = ProcessBuilder(listOf(cmd.executable.toString()) + cmd.args)
        pb.directory(cmd.workingDir.toFile())
        synchronized(lock) { buffer.clear() }
        lastExitCode = null
        log?.let { writeLine(it, "=== ${LocalDateTime.now()} launch ${cmd.idForLog()} ===") }
        cmd.warnings.forEach { w -> log?.let { writeLine(it, "WARNING: $w") } }

        val proc = pb.start()
        current = proc
        val outJob = coroutineScope {
            launch(Dispatchers.IO) {
                proc.inputStream.bufferedReader().use { r -> r.forEachLine { emit("OUT", it, log, onLine) } }
            }
            launch(Dispatchers.IO) {
                proc.errorStream.bufferedReader().use { r -> r.forEachLine { emit("ERR", it, log, onLine) } }
            }
            proc.waitFor()
        }
        current = null
        lastExitCode = outJob
        log?.let { writeLine(it, "=== exit code: $outJob ===") }
        onLine("[launcher] 进程退出，退出码 $outJob")
        outJob
    }

    private fun LaunchBuilder.Command.idForLog(): String = workingDir.fileName.toString()

    private fun emit(prefix: String, line: String, log: Path?, onLine: (String) -> Unit) {
        val tagged = "[$prefix] $line"
        synchronized(lock) {
            buffer.addLast(tagged)
            while (buffer.size > bufferSize) buffer.removeFirst()
        }
        _output.tryEmit(tagged)
        onLine(tagged)
        if (log != null) writeLine(log, tagged)
    }

    private fun writeLine(file: Path, line: String) {
        try {
            Files.write(
                file,
                "$line\n".toByteArray(),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND,
            )
        } catch (_: Exception) {
        }
    }

    companion object {
        val TS_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
        fun newLogFile(logsDir: Path): Path {
            Files.createDirectories(logsDir)
            return logsDir.resolve("launch-${LocalDateTime.now().format(TS_FORMAT)}.log")
        }
    }
}
