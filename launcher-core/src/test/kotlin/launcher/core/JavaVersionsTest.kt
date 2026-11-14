package launcher.core

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JavaVersionsTest {

    @Test
    fun `fallbackMajorFor 覆盖新旧编号体系`() {
        val table = mapOf(
            // 新编号 YY.N[.M] 与周快照 → 25
            "26.3" to 25,
            "25.1" to 25,
            "25w31a" to 25,
            "24w50a" to 25,
            // 1.20.5 及以上 → 21
            "1.21.4" to 21,
            "1.20.5" to 21,
            "1.20.6" to 21,
            // 1.17 ~ 1.20.4 → 17
            "1.20.4" to 17,
            "1.20" to 17,
            "1.19.4" to 17,
            "1.17" to 17,
            "1.16.5" to 8, // 1.16 仍是 Java 8 时代，1.17 起才要求 17
            // 更老 → 8
            "1.12.2" to 8,
            "1.8.9" to 8,
            "1.7.10" to 8,
            "b1.7.3" to 8,
            "a1.2.3" to 8,
        )
        for ((id, expected) in table) {
            assertEquals(expected, JavaVersions.fallbackMajorFor(id), "version id: $id")
        }
    }

    @Test
    fun `fallbackMajorFor 容忍首尾空白`() {
        assertEquals(21, JavaVersions.fallbackMajorFor("  1.21.4  "))
    }

    @Test
    fun `parseMajorFromVersionOutput 兼容新旧两种输出格式`() {
        // 新版（Java 9+）
        assertEquals(21, JavaVersions.parseMajorFromVersionOutput("openjdk version \"21.0.5\" 2024-10-15"))
        assertEquals(17, JavaVersions.parseMajorFromVersionOutput("openjdk version \"17.0.12\" 2024-07-16"))
        // Java 8 旧版 "1.x" 前缀
        assertEquals(8, JavaVersions.parseMajorFromVersionOutput("java version \"1.8.0_412\""))
        // 多行输出中定位
        assertEquals(21, JavaVersions.parseMajorFromVersionOutput(
            "openjdk version \"21.0.5\" 2024-10-15\nOpenJDK Runtime Environment (build 21.0.5+11)\n"
        ))
        // 无版本信息
        assertNull(JavaVersions.parseMajorFromVersionOutput("no version info here"))
        assertNull(JavaVersions.parseMajorFromVersionOutput(""))
    }
}
