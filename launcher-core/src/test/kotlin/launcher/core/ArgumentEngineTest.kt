package launcher.core

import org.json.JSONObject
import org.junit.jupiter.api.Test
import java.nio.file.Paths
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArgumentEngineTest {

    private val engine = ArgumentEngine(
        os = Os.LINUX,
        features = mapOf("custom_feature" to true, "is_demo_user" to false),
    )

    private fun ctx() = TokenContext(
        classpath = "a.jar:b.jar",
        nativesDir = Paths.get("/tmp/natives"),
        gameDir = Paths.get("/tmp/game"),
        assetsRoot = Paths.get("/tmp/assets"),
        assetsIndexName = "legacy",
        versionName = "1.8.9",
        versionType = "release",
        username = "Steve",
        uuid = "abcd-1234",
    )

    // ---------- rulesAllow ----------

    @Test
    fun `无规则视为允许`() {
        assertTrue(engine.rulesAllow(null))
        assertTrue(engine.rulesAllow(emptyList()))
    }

    @Test
    fun `最后一条命中的规则决定结果`() {
        val allow = JSONObject("""{"action":"allow"}""")
        val disallowWin = JSONObject("""{"action":"disallow","os":{"name":"windows"}}""")
        val disallowLinux = JSONObject("""{"action":"disallow","os":{"name":"linux"}}""")
        // windows 规则在 linux 上不命中 → 有效规则是前面的 allow
        assertTrue(engine.rulesAllow(listOf(allow, disallowWin)))
        // 最后命中的是 disallow(linux) → 拒绝
        assertFalse(engine.rulesAllow(listOf(allow, disallowLinux)))
        assertFalse(engine.rulesAllow(listOf(allow, JSONObject("""{"action":"disallow"}"""))))
    }

    @Test
    fun `features 必须全部满足`() {
        assertTrue(engine.rulesAllow(listOf(JSONObject("""{"action":"allow","features":{"custom_feature":true}}"""))))
        assertFalse(engine.rulesAllow(listOf(JSONObject("""{"action":"disallow","features":{"custom_feature":true}}"""))))
        // 要求一个本机不存在的 feature → 规则不命中
        assertFalse(engine.rulesAllow(listOf(JSONObject("""{"action":"allow","features":{"missing_feature":true}}"""))))
    }

    @Test
    fun `any_of 与 none_of 组合语义`() {
        // any_of：windows 或 linux 命中其一 → 规则命中
        val anyOf = JSONObject("""{"action":"allow","any_of":[{"os":{"name":"windows"}},{"os":{"name":"linux"}}]}""")
        assertTrue(engine.rulesAllow(listOf(anyOf)))
        // none_of：linux 命中 → disallow 规则失效（即 linux 上允许）
        val disallowNotLinux = JSONObject("""{"action":"disallow","none_of":[{"os":{"name":"linux"}}]}""")
        assertTrue(engine.rulesAllow(listOf(JSONObject("""{"action":"allow"}"""), disallowNotLinux)))
    }

    // ---------- tokenValue ----------

    @Test
    fun `令牌映射完整`() {
        val c = ctx()
        assertEquals("Steve:abcd-1234", engine.tokenValue("auth_session", c))
        assertEquals("/tmp/game/.launcher_properties", engine.tokenValue("user_properties_file", c))
        assertEquals("legacy", engine.tokenValue("user_type", c))
        assertEquals("", engine.tokenValue("auth_xuid", c))
        assertEquals("a.jar:b.jar", engine.tokenValue("classpath", c))
        assertEquals("/tmp/natives", engine.tokenValue("natives_directory", c))
        assertEquals("1.8.9", engine.tokenValue("version_name", c))
        assertEquals("0", engine.tokenValue("auth_access_token", c))
        assertNull(engine.tokenValue("bogus_token", c))
    }

    // ---------- resolve ----------

    @Test
    fun `纯字符串原样返回`() {
        assertEquals(listOf("-Xmx1024M"), engine.resolve("-Xmx1024M", ctx(), mutableListOf()))
    }

    @Test
    fun `已知令牌被替换`() {
        val warnings = mutableListOf<String>()
        assertEquals(
            listOf("-name Steve -uuid abcd-1234"),
            engine.resolve("-name ${'$'}{auth_player_name} -uuid ${'$'}{auth_uuid}", ctx(), warnings),
        )
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `未知令牌丢弃整个条目并记录告警`() {
        val warnings = mutableListOf<String>()
        // resolve 按"单个参数条目"调用（清单 arguments 数组逐项传入）
        val bad = engine.resolve("bad ${'$'}{bogus} token", ctx(), warnings)
        assertTrue(bad.isEmpty(), "含未知令牌的条目应整体丢弃")
        val good = engine.resolve("-ok", ctx(), warnings)
        assertEquals(listOf("-ok"), good)
        assertEquals(1, warnings.size)
        assertTrue(warnings[0].contains("bogus"))
    }

    @Test
    fun `rules 拒绝的条目不产生参数`() {
        val warnings = mutableListOf<String>()
        val entry = JSONObject("""{"rules":[{"action":"disallow","os":{"name":"linux"}}],"value":"-never"}""")
        assertTrue(engine.resolve(entry, ctx(), warnings).isEmpty())
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `value 数组逐项替换`() {
        val warnings = mutableListOf<String>()
        val entry = JSONObject("""{"value":["-Dfoo=1","${'$'}{natives_directory}"]}""")
        assertEquals(listOf("-Dfoo=1", "/tmp/natives"), engine.resolve(entry, ctx(), warnings))
    }

    @Test
    fun `旧格式 value 按 os 键取值`() {
        val warnings = mutableListOf<String>()
        val entry = JSONObject("""{"value":{"linux":"-Dlinux=true","windows":"-Dwin=true"}}""")
        assertEquals(listOf("-Dlinux=true"), engine.resolve(entry, ctx(), warnings))
    }
}
