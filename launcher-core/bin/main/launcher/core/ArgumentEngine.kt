package launcher.core

import java.nio.file.Path
import org.json.JSONArray
import org.json.JSONObject

/**
 * 启动参数上下文：`${...}` 令牌的值来源。
 * 离线游玩（未接 Mojang 账号系统）：accessToken="0"，uuid 为随机 v4，
 * 这与官方启动器离线模式的约定一致。
 */
data class TokenContext(
    val classpath: String,
    val nativesDir: Path,
    val gameDir: Path,
    val assetsRoot: Path,
    val assetsIndexName: String,
    val versionName: String,
    val versionType: String,
    val username: String,
    val uuid: String,
    val accessToken: String = "0",
    val clientId: String = "0",
    val launcherName: String = "mc-launcher",
    val launcherVersion: String = "0.1.0",
)

/**
 * Mojang 规则引擎 + `${...}` 令牌替换。
 *
 * 这是"参数构造层"的核心（开发文档 5.3 节）：上层只拿到解析后的具体参数字符串列表，
 * 不关心 rules 语义与平台差异。
 *
 * 规则语义（与官方一致）：
 * - 无 rules → 允许；
 * - 有 rules → 最后一条"命中"的规则决定 allow/disallow；
 * - 条件字段：os(name/arch/version 正则)、features（须全部满足）、any_of / none_of。
 */
class ArgumentEngine(
    val os: Os = Os.current(),
    private val features: Map<String, Boolean> = emptyMap(),
) {

    fun rulesAllow(rules: List<JSONObject>?): Boolean {
        if (rules.isNullOrEmpty()) return true
        var action: String? = null
        for (r in rules) if (ruleMatches(r)) action = r.optString("action")
        return action == "allow"
    }

    private fun ruleMatches(rule: JSONObject): Boolean {
        if (rule.has("os")) {
            val o = rule.getJSONObject("os")
            if (o.has("name") && o.getString("name") != os.ruleName) return false
            if (o.has("arch") && o.getString("arch") != Os.ruleArch()) return false
            if (o.has("version") && !Regex(o.getString("version")).matches(Os.osVersion())) return false
        }
        if (rule.has("features")) {
            val f = rule.getJSONObject("features")
            for (key in f.keys()) {
                if ((features[key] ?: false) != f.getBoolean(key)) return false
            }
        }
        if (rule.has("any_of")) {
            val arr = rule.getJSONArray("any_of")
            if ((0 until arr.length()).none { ruleMatches(arr.getJSONObject(it)) }) return false
        }
        if (rule.has("none_of")) {
            val arr = rule.getJSONArray("none_of")
            if ((0 until arr.length()).any { ruleMatches(arr.getJSONObject(it)) }) return false
        }
        return true
    }

    fun tokenValue(token: String, ctx: TokenContext): String? = when (token) {
        "natives_directory" -> ctx.nativesDir.toString()
        "classpath" -> ctx.classpath
        "game_directory" -> ctx.gameDir.toString()
        "assets_root" -> ctx.assetsRoot.toString()
        "assets_index_name" -> ctx.assetsIndexName
        "version_name" -> ctx.versionName
        "version_type" -> ctx.versionType
        "auth_player_name" -> ctx.username
        "auth_uuid" -> ctx.uuid
        "auth_access_token" -> ctx.accessToken
        "auth_session" -> "${ctx.username}:${ctx.uuid}"
        "clientid" -> ctx.clientId
        "auth_xuid" -> ""
        "user_type" -> "legacy"
        "user_properties_file" -> ctx.gameDir.resolve(".launcher_properties").toString()
        "launcher_name" -> ctx.launcherName
        "launcher_version" -> ctx.launcherVersion
        else -> null
    }

    /**
     * 把一个参数条目（String 或带 rules 的 JSONObject）解析为具体参数字符串列表。
     * 遇到无法替换的令牌 → 丢弃整个条目并记录告警（宁缺勿错）。
     */
    fun resolve(entry: Any, ctx: TokenContext, warnings: MutableList<String>): List<String> {
        val values: List<String> = when (entry) {
            is String -> listOf(entry)
            is JSONObject -> {
                if (!rulesAllow(ruleList(entry.opt("rules")))) return emptyList()
                when (val v = entry.opt("value")) {
                    is String -> listOf(v)
                    is JSONArray -> (0 until v.length()).map { v.getString(it) }
                    is JSONObject -> // 旧格式：按 os 键取值，如 {"windows":"...","linux":"..."}
                        (v.optString(os.ruleName, v.optString(os.nativesKey, "")))
                            .takeIf { it.isNotEmpty() }?.let(::listOf) ?: emptyList()
                    else -> emptyList()
                }
            }
            else -> emptyList()
        }
        val result = mutableListOf<String>()
        for (item in values) {
            if ("\${" in item) {
                val (substituted, ok) = substituteTokens(item, ctx)
                if (!ok) {
                    warnings.add("丢弃含未知令牌的参数: $item")
                    continue
                }
                result += substituted
            } else {
                result += item
            }
        }
        return result
    }

    private fun substituteTokens(s: String, ctx: TokenContext): Pair<String, Boolean> {
        var ok = true
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            if (s[i] == '$' && i + 1 < s.length && s[i + 1] == '{') {
                val end = s.indexOf('}', i + 2)
                if (end > 0) {
                    val token = s.substring(i + 2, end)
                    val v = tokenValue(token, ctx)
                    if (v == null) ok = false else out.append(v)
                    i = end + 1
                    continue
                }
            }
            out.append(s[i])
            i++
        }
        return out.toString() to ok
    }

    private fun ruleList(v: Any?): List<JSONObject> = when (v) {
        is JSONArray -> (0 until v.length()).map { v.getJSONObject(it) }
        else -> emptyList()
    }
}
