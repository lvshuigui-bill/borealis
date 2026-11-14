package launcher.launch

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 游戏进程拉起与诊断：真实子进程（/bin/sh），验证流捕获、退出码、
 * 日志文件、环形缓冲区上限、output 流。
 */
class GameLauncherTest {

    @Test
    fun `拉起 捕获双流 返回退出码 写日志`(@TempDir d: Path) = runBlocking {
        val launcher = GameLauncher(bufferSize = 10)
        val script = "echo OUT-OK; echo ERR-OK >&2; for i in \$(seq 1 50); do echo line\$i; done; exit 3"
        val cmd = LaunchBuilder.Command(
            executable = Paths.get("/bin/sh"),
            args = listOf("-c", script),
            workingDir = d,
        )
        val log = GameLauncher.newLogFile(d.resolve("logs"))
        val code = launcher.launch(cmd, log)
        assertEquals(3, code)
        assertEquals(3, launcher.lastExitCode)
        // 52 行输出 > 缓冲区 10 → 只留最后 10 行（OUT-OK/ERR-OK 已被挤出，属预期）
        val tail = launcher.tail()
        assertEquals(10, tail.size, "环形缓冲区上限 10: $tail")
        assertEquals("[OUT] line50", tail.last())
        // 全量日志文件不受缓冲区限制
        val logText = Files.readString(log)
        assertTrue(logText.contains("OUT-OK"))
        assertTrue(logText.contains("ERR-OK"))
        assertTrue(logText.contains("exit code: 3"))
    }

    @Test
    fun `output SharedFlow 实时发射`(@TempDir d: Path) = runBlocking {
        val launcher = GameLauncher()
        val received = mutableListOf<String>()
        val job = launch {
            launcher.output.take(2).collect { received += it }
        }
        val code = launcher.launch(
            LaunchBuilder.Command(Paths.get("/bin/sh"), listOf("-c", "echo A; echo B; exit 0"), d),
        )
        assertEquals(0, code)
        withTimeout(10_000) { job.join() }
        assertTrue(received.size >= 2, received.toString())
        assertTrue(received.any { it.endsWith("A") })
        assertTrue(received.any { it.endsWith("B") })
    }

    @Test
    fun `newLogFile 建目录且命名符合时间戳格式`(@TempDir d: Path) {
        val p = GameLauncher.newLogFile(d.resolve("logs"))
        // newLogFile 只建目录与命名，文件在首次写日志时创建
        assertTrue(Files.isDirectory(d.resolve("logs")))
        assertTrue(
            p.fileName.toString().matches(Regex("launch-\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}\\.log")),
            p.fileName.toString(),
        )
    }
}
