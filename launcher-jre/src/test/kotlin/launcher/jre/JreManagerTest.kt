package launcher.jre

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.io.path.div
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * JRE 池管理：用"假 JRE"（bin/java 是一个打印 openjdk 版本行的 shell 脚本）
 * 覆盖探测/扫描/优先级路径，不依赖网络与真实 JDK 布局。
 */
class JreManagerTest {

    private fun fakeJava(dir: Path, major: Int) {
        val bin = dir / "bin"
        Files.createDirectories(bin)
        Files.writeString(bin / "java", "#!/bin/sh\necho 'openjdk version \"$major.0.1\" 2024-01-01'\n")
        (bin / "java").toFile().setExecutable(true)
    }

    @Test
    fun `poolHomeFor 路径约定`(@TempDir dataDir: Path) {
        assertEquals(dataDir / "jre" / "java21", JreManager(dataDir).poolHomeFor(21))
        assertEquals(dataDir / "jre" / "java8", JreManager(dataDir).poolHomeFor(8))
    }

    @Test
    fun `probe 解析假 JRE 的 major`(@TempDir dataDir: Path) = runBlocking {
        fakeJava(dataDir / "jre" / "java21", 21)
        val install = JreManager(dataDir).probe(dataDir / "jre" / "java21", JavaInstall.Source.POOL)
        assertNotNull(install)
        assertEquals(21, install.major)
        assertTrue(install.versionLine.contains("21.0.1"), install.versionLine)
        assertEquals(JavaInstall.Source.POOL, install.source)
    }

    @Test
    fun `probe 非 JRE 目录返回 null`(@TempDir dataDir: Path) = runBlocking {
        Files.createDirectories(dataDir / "notjre" / "bin")
        assertNull(JreManager(dataDir).probe(dataDir / "notjre", JavaInstall.Source.POOL))
        assertNull(JreManager(dataDir).probe(dataDir / "missing", JavaInstall.Source.POOL))
    }

    @Test
    fun `listPool 扫描并按 major 排序`(@TempDir dataDir: Path) = runBlocking {
        fakeJava(dataDir / "jre" / "java21", 21)
        fakeJava(dataDir / "jre" / "java8", 8)
        Files.createDirectories(dataDir / "jre" / "other") // 非 java 前缀 → 忽略
        val pool = JreManager(dataDir).listPool()
        assertEquals(listOf(8, 21), pool.map { it.major })
        assertTrue(pool.all { it.source == JavaInstall.Source.POOL })
    }

    @Test
    fun `findJava 池优先于系统`(@TempDir dataDir: Path) = runBlocking {
        fakeJava(dataDir / "jre" / "java21", 21)
        val found = JreManager(dataDir).findJava(21)
        assertNotNull(found)
        assertEquals(JavaInstall.Source.POOL, found.source, "本机系统也有 21，但池应优先")
        assertEquals(dataDir / "jre" / "java21", found.home)
    }

    @Test
    fun `detectSystem 在有 JDK 的开发机上非空`(@TempDir dataDir: Path) = runBlocking {
        if (!Files.isDirectory(Paths.get("/usr/lib/jvm"))) return@runBlocking
        val list = JreManager(dataDir).detectSystem()
        assertTrue(list.isNotEmpty(), "系统应有可用 Java")
        assertTrue(list.all { it.major > 0 })
        assertTrue(list.map { it.major }.sorted() == list.map { it.major })
    }

    @Test
    fun `javaExecutable 平台约定`(@TempDir dataDir: Path) {
        val j = JavaInstall(dataDir.resolve("j"), 21, "", JavaInstall.Source.POOL)
        val expected = if (launcher.core.Os.current() == launcher.core.Os.WINDOWS) "java.exe" else "java"
        assertEquals(dataDir.resolve("j/bin").resolve(expected), j.javaExecutable)
    }
}
