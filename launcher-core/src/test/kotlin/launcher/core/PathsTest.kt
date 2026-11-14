package launcher.core

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PathsTest {

    @Test
    fun `deleteDirRecursive 递归删除嵌套目录`() {
        val dir = Files.createTempDirectory("pu")
        try {
            val nested = dir.resolve("a/b/c")
            Files.createDirectories(nested)
            Files.writeString(nested.resolve("f.txt"), "x")
            Files.writeString(dir.resolve("top.txt"), "x")
            PathUtils.deleteDirRecursive(dir)
            assertTrue(!Files.exists(dir))
        } finally {
            PathUtils.deleteDirRecursive(dir)
        }
    }

    @Test
    fun `deleteDirRecursive 对不存在的目录不抛异常`() {
        val dir = Files.createTempDirectory("pu")
        try {
            PathUtils.deleteDirRecursive(dir.resolve("missing"))
        } finally {
            PathUtils.deleteDirRecursive(dir)
        }
    }

    @Test
    fun `list 只返回直接子项，目录不存在返回空`() {
        val dir = Files.createTempDirectory("pu")
        try {
            Files.createFile(dir.resolve("f1"))
            val sub = Files.createDirectories(dir.resolve("sub"))
            Files.createFile(sub.resolve("f2"))
            val names = PathUtils.list(dir).map { it.fileName.toString() }.toSet()
            assertEquals(setOf("f1", "sub"), names)
            assertTrue(PathUtils.list(dir.resolve("missing")).isEmpty())
        } finally {
            PathUtils.deleteDirRecursive(dir)
        }
    }

    @Test
    fun `dataDir 优先级 系统属性 高于默认`() {
        val key = "mcLauncher.dataDir"
        val saved = System.getProperty(key)
        try {
            System.setProperty(key, "/tmp/e2e-data")
            assertEquals(Paths.get("/tmp/e2e-data"), LauncherPaths.dataDir())
            System.clearProperty(key)
            if (System.getenv("MC_LAUNCHER_DATA_DIR").isNullOrBlank()) {
                val d = LauncherPaths.dataDir()
                assertEquals(".mc-launcher", d.fileName.toString())
                assertEquals(Paths.get(System.getProperty("user.home")), d.parent)
            }
        } finally {
            if (saved == null) System.clearProperty(key) else System.setProperty(key, saved)
        }
    }

    @Test
    fun `ensureAll 创建完整目录布局`() {
        val dir = Files.createTempDirectory("pu")
        try {
            LauncherPaths.ensureAll(dir)
            for (sub in listOf("versions", "libraries", "assets", "jre", "logs")) {
                assertTrue(Files.isDirectory(dir.resolve(sub)), "缺少 $sub")
            }
        } finally {
            PathUtils.deleteDirRecursive(dir)
        }
    }
}
