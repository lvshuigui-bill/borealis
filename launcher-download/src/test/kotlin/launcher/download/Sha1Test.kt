package launcher.download

import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals

class Sha1Test {

    @Test
    fun `已知测试向量 abc`() {
        val f = Files.createTempFile("sha1", ".txt")
        try {
            Files.writeString(f, "abc")
            assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", Sha1.of(f))
        } finally {
            Files.deleteIfExists(f)
        }
    }

    @Test
    fun `空文件向量`() {
        val f = Files.createTempFile("sha1", ".empty")
        try {
            assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", Sha1.of(f))
        } finally {
            Files.deleteIfExists(f)
        }
    }

    @Test
    fun `与 MessageDigest 直接计算一致（大文件分块路径）`() {
        val f = Files.createTempFile("sha1", ".big")
        try {
            val bytes = ByteArray(700_000) { (it % 251).toByte() }
            Files.write(f, bytes)
            val expect = java.security.MessageDigest.getInstance("SHA-1")
                .digest(bytes).joinToString("") { "%02x".format(it) }
            assertEquals(expect, Sha1.of(f))
        } finally {
            Files.deleteIfExists(f)
        }
    }
}
