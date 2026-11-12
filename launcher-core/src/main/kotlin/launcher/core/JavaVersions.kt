package launcher.core

/**
 * Java 版本相关工具。
 *
 * 权威来源始终是 version.json 的 `javaVersion.majorVersion` 字段
 * （1.8.9 → 8，1.21.11 → 21，26.3 → 25，均已用真实清单验证）；
 * [fallbackMajorFor] 只是在尚未拿到 json 时用于展示/预判（见开发文档 3.2 节）。
 */
object JavaVersions {

    /**
     * 回退估算：
     * - 新编号体系 `YY.N[.M]`（如 26.3）与 2025 年起的周快照（如 25w31a）→ 25
     * - 1.20.5 及以上 → 21
     * - 1.17 ~ 1.20.4 → 17
     * - 更老版本 → 8
     */
    fun fallbackMajorFor(mcVersionId: String): Int {
        val id = mcVersionId.trim()
        if (id.matches(Regex("""^\d{2}\.\d+(\.\d+)?$"""))) return 25
        if (id.matches(Regex("""^\d{2}w\d{2}[a-z]?$"""))) return 25
        if (!id.startsWith("1.")) return 8 // 如 b1.7.3 等远古版本
        val parts = id.substring(2).split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val minor = parts.getOrNull(0) ?: 0
        val patch = parts.getOrNull(1) ?: 0
        return when {
            minor > 20 -> 21
            minor == 20 && patch >= 5 -> 21
            minor >= 17 -> 17
            else -> 8
        }
    }

    /**
     * 从 `java -version` 的输出解析 major 版本。
     * 兼容新版（`openjdk version "21.0.5" ...`）与 Java 8 旧版（`java version "1.8.0_412"`）。
     */
    fun parseMajorFromVersionOutput(text: String): Int? {
        Regex("""version "(\d+)(?:\.(\d+))?(?:\..*)?\"""").find(text)?.let { m ->
            val major = m.groupValues[1].toIntOrNull() ?: return@let
            val second = m.groupValues[2].toIntOrNull() ?: 0
            return if (major == 1) second else major
        }
        Regex("""^\s*openjdk\s+(\d+)(?:\.\d+)*""", RegexOption.MULTILINE).find(text)?.let {
            return it.groupValues[1].toIntOrNull()
        }
        Regex("""^\s*java\s+(\d+)\s*$""", RegexOption.MULTILINE).find(text)?.let {
            return it.groupValues[1].toIntOrNull()
        }
        return null
    }
}
