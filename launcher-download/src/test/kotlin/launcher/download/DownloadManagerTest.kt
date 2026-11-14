package launcher.download

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicInteger
import kotlin.io.path.div
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 用本机 127.0.0.1 的临时 HTTP server 覆盖下载队列：
 * 成功+校验 / 幂等跳过 / 损坏重下 / sha1 不匹配失败 / HTTP 错误 / 无校验任务。
 */
class DownloadManagerTest {

    private lateinit var server: HttpServer
    private val body = "hello-mc-test-body-0123456789".toByteArray()
    private val expectedSha = java.security.MessageDigest.getInstance("SHA-1")
        .digest(body).joinToString("") { "%02x".format(it) }
    private val hits = AtomicInteger(0)

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/ok") { ex ->
            hits.incrementAndGet()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.getResponseBody().use { it.write(body) }
        }
        server.createContext("/missing") { ex ->
            ex.sendResponseHeaders(404, -1)
            ex.close()
        }
        server.start()
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    private fun url(path: String) = "http://127.0.0.1:${server.address.port}$path"

    @Test
    fun `下载成功并校验落盘`(@org.junit.jupiter.api.io.TempDir dir: Path) = runBlocking {
        val dest = dir / "lib.jar"
        val dm = DownloadManager(2, 2)
        val failed = dm.downloadAll(listOf(DownloadManager.Task("lib", url("/ok"), dest, expectedSha, body.size.toLong())))
        assertTrue(failed.isEmpty(), "不应失败: $failed")
        assertTrue(Files.exists(dest))
        assertContentEquals(body, Files.readAllBytes(dest))
        assertEquals(DownloadManager.TaskState.Done(false), dm.states.value["lib"], "states=${dm.states.value}")
        assertEquals(1, dm.progress.value.finished)
        assertEquals(0, dm.progress.value.failed)
    }

    @Test
    fun `已存在且校验通过直接跳过不访问网络`(@org.junit.jupiter.api.io.TempDir dir: Path) = runBlocking {
        val dest = dir / "lib.jar"
        Files.write(dest, body)
        val dm = DownloadManager(2, 2)
        assertTrue(dm.downloadAll(listOf(DownloadManager.Task("lib", url("/ok"), dest, expectedSha, body.size.toLong()))).isEmpty())
        assertEquals(DownloadManager.TaskState.Done(true), dm.states.value["lib"], "states=${dm.states.value}")
        assertEquals(1, dm.progress.value.skipped)
        assertEquals(0, hits.get(), "跳过时不应请求 server")
    }

    @Test
    fun `已存在但内容损坏则重新下载`(@org.junit.jupiter.api.io.TempDir dir: Path) = runBlocking {
        val dest = dir / "lib.jar"
        Files.write(dest, "corrupted!".toByteArray())
        val dm = DownloadManager(2, 2)
        assertTrue(dm.downloadAll(listOf(DownloadManager.Task("lib", url("/ok"), dest, expectedSha, body.size.toLong()))).isEmpty())
        assertEquals(DownloadManager.TaskState.Done(false), dm.states.value["lib"], "states=${dm.states.value}")
        assertContentEquals(body, Files.readAllBytes(dest))
        assertEquals(1, hits.get())
    }

    @Test
    fun `sha1 不匹配重试后判失败且不留坏文件`(@org.junit.jupiter.api.io.TempDir dir: Path) = runBlocking {
        val dest = dir / "bad.jar"
        val dm = DownloadManager(2, 2)
        val badSha = "0".repeat(40)
        val failed = dm.downloadAll(listOf(DownloadManager.Task("bad", url("/ok"), dest, badSha, body.size.toLong())))
        assertEquals(1, failed.size)
        assertTrue(failed[0].message.contains("SHA-1"), failed[0].message)
        assertFalse(Files.exists(dest))
        assertEquals(1, dm.progress.value.failed)
        assertEquals(2, hits.get(), "maxAttempts=2 应恰好请求两次")
    }

    @Test
    fun `HTTP 错误判失败`(@org.junit.jupiter.api.io.TempDir dir: Path) = runBlocking {
        val dm = DownloadManager(2, 2)
        val failed = dm.downloadAll(listOf(DownloadManager.Task("e404", url("/missing"), dir / "x.jar", null, null)))
        assertEquals(1, failed.size)
        assertTrue(failed[0].message.contains("404"), failed[0].message)
    }

    @Test
    fun `无校验任务正常下载`(@org.junit.jupiter.api.io.TempDir dir: Path) = runBlocking {
        val dest = dir / "nocheck.bin"
        val dm = DownloadManager(2, 2)
        assertTrue(dm.downloadAll(listOf(DownloadManager.Task("nc", url("/ok"), dest, null, null))).isEmpty())
        assertContentEquals(body, Files.readAllBytes(dest))
    }

    @Test
    fun `空任务列表是 no-op`(@org.junit.jupiter.api.io.TempDir dir: Path) = runBlocking {
        val dm = DownloadManager(2, 2)
        assertTrue(dm.downloadAll(emptyList()).isEmpty())
        assertEquals(0, dm.progress.value.total)
    }
}
