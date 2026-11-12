package launcher.core

import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator

object PathUtils {
    /** 递归删除目录（不存在则忽略） */
    fun deleteDirRecursive(dir: Path) {
        if (!Files.exists(dir)) return
        Files.walk(dir).sorted(Comparator.reverseOrder()).use { walk ->
            walk.forEach { p -> Files.deleteIfExists(p) }
        }
    }

    /** 列出目录直接子项 */
    fun list(dir: Path): List<Path> {
        if (!Files.isDirectory(dir)) return emptyList()
        return Files.list(dir).use { s -> s.toList() }
    }
}
