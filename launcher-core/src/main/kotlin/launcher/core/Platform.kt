package launcher.core

/**
 * 启动器运行时平台。
 *
 * 所有平台差异（Mojang 规则名、natives 键名、类路径分隔符、java/javaw 选择）
 * 都收敛在这里，上层代码保持平台无关（见开发文档 5.3 节）。
 */
enum class Os(
    /** Mojang rules 中 os.name 的取值：windows / linux / osx */
    val ruleName: String,
    /** 库名中 natives 前缀的取值：natives-windows / natives-linux / natives-macos */
    val nativesKey: String,
) {
    WINDOWS("windows", "windows"),
    LINUX("linux", "linux"),
    MACOS("osx", "macos");

    /**
     * 判断库名里的 natives 键（可带 arch 后缀）是否匹配当前机器。
     * 例：当前为 linux x64 时，`linux` 与 `linux-x86_64` 命中，`linux-x86`/`macos-arm64` 不命中。
     *
     * 注意：Mojang 的 rules 里 os.name 只区分系统（macos 条目对 x64 与 arm64 相同），
     * arch 区分必须靠库名后缀完成（已用真实清单验证）。
     */
    fun matchesNativesKey(key: String): Boolean {
        require(key.startsWith("natives-")) { "不是 natives 键: $key" }
        val rest = key.removePrefix("natives-")
        val base = rest
            .removeSuffix("-x86_64")
            .removeSuffix("-arm64")
            .removeSuffix("-aarch64")
            .removeSuffix("-x86")
            .removeSuffix("-universal")
        val archSuffix = rest.substring(base.length)
        if (base != nativesKey && !(this == MACOS && base == "osx")) return false
        return when (archSuffix) {
            "" -> is64Bit() && !isAppleSilicon()
            "-x86_64" -> is64Bit() && !isArm64()
            "-arm64", "-aarch64" -> isArm64()
            "-x86" -> !is64Bit()
            "-universal" -> true
            else -> false
        }
    }

    companion object {
        fun current(): Os {
            val n = System.getProperty("os.name", "").lowercase()
            return when {
                n.contains("win") -> WINDOWS
                n.contains("mac") || n.contains("osx") -> MACOS
                else -> LINUX
            }
        }

        fun is64Bit(): Boolean {
            val a = System.getProperty("os.arch", "amd64").lowercase()
            return a.contains("64") || a == "aarch64"
        }

        fun isArm64(): Boolean {
            val a = System.getProperty("os.arch", "").lowercase()
            return a == "aarch64" || a == "arm64"
        }

        fun isAppleSilicon(): Boolean = current() == MACOS && isArm64()

        /** Mojang os.arch 规则的取值：x86 / x86_64 / arm64 */
        fun ruleArch(): String = when {
            !is64Bit() -> "x86"
            isArm64() -> "arm64"
            else -> "x86_64"
        }

        fun osVersion(): String = System.getProperty("os.version", "")
    }
}
