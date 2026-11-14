package launcher.core

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 本测试基于"当前机器"断言（linux x64 开发机）：
 * Os.current() 读取 os.name/os.arch，与机器绑定是 Platform 的设计意图（开发文档 5.3 节）。
 */
class PlatformTest {

    @Test
    fun `当前机器识别为 linux 且架构判断自洽`() {
        val name = System.getProperty("os.name", "").lowercase()
        val expectedOs = when {
            name.contains("win") -> Os.WINDOWS
            name.contains("mac") || name.contains("osx") -> Os.MACOS
            else -> Os.LINUX
        }
        assertEquals(expectedOs, Os.current())
        val expectedArch = if (!Os.is64Bit()) "x86" else if (Os.isArm64()) "arm64" else "x86_64"
        assertEquals(expectedArch, Os.ruleArch())
        assertFalse(Os.isAppleSilicon() && Os.current() != Os.MACOS)
    }

    @Test
    fun `matchesNativesKey 命中当前机器的平台与架构`() {
        if (Os.current() == Os.LINUX && Os.is64Bit() && !Os.isArm64()) {
            // 本机（linux x64）
            assertTrue(Os.LINUX.matchesNativesKey("natives-linux"))
            assertTrue(Os.LINUX.matchesNativesKey("natives-linux-x86_64"))
            assertFalse(Os.LINUX.matchesNativesKey("natives-linux-x86"))
            assertFalse(Os.LINUX.matchesNativesKey("natives-windows"))
            assertFalse(Os.LINUX.matchesNativesKey("natives-macos"))
            assertFalse(Os.WINDOWS.matchesNativesKey("natives-linux"))
            // universal 只通配架构、不通配系统：mac 专属 jar 在 linux 上不命中
            assertFalse(Os.LINUX.matchesNativesKey("natives-macos-universal"))
            assertTrue(Os.MACOS.matchesNativesKey("natives-macos-universal"))
            // MACOS 枚举接受 osx 别名（Mojang 规则里的历史写法）
            assertTrue(Os.MACOS.matchesNativesKey("natives-osx"))
        }
    }

    @Test
    fun `非 natives 前缀抛异常`() {
        assertFailsWith<IllegalArgumentException> {
            Os.LINUX.matchesNativesKey("not-a-key")
        }
    }
}
