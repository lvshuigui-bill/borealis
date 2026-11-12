package launcher.download

import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest

/** 流式 SHA-1（不整文件驻留内存）。Mojang 清单里的校验位都是 sha1。 */
object Sha1 {
    fun of(file: Path): String {
        val md = MessageDigest.getInstance("SHA-1")
        Files.newInputStream(file).use { ins ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = ins.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
