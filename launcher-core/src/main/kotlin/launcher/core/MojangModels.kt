package launcher.core

import org.json.JSONArray
import org.json.JSONObject

// ---------- 数据模型（与 Mojang 清单 JSON 一一对应） ----------

data class ManifestVersion(
    val id: String,
    val type: String, // release / snapshot / old_release
    val url: String,
    val releaseTime: String,
    val sha1: String,
)

data class ArtifactInfo(
    val url: String,
    val sha1: String,
    val size: Long,
    val path: String? = null, // 库条目在 libraries 仓库中的相对路径
)

data class LibraryEntry(
    val name: String,
    val artifact: ArtifactInfo?,
    /** 旧格式（≤1.12）：downloads.classifiers，natives 按平台存放于此 */
    val classifiers: Map<String, ArtifactInfo> = emptyMap(),
    /** 旧格式（≤1.12）：os 名 → classifier 键，如 {linux: natives-linux} */
    val nativesMap: Map<String, String> = emptyMap(),
    val rules: List<JSONObject> = emptyList(),
) {
    /** 现代格式（1.13+）：形如 `org.lwjgl:lwjgl:3.4.3:natives-linux` 中的 `natives-linux`；普通库为 null */
    val nativesKey: String?
        get() = name.substringAfterLast(':', "").takeIf { it.startsWith("natives-") }

    /** 旧格式下，当前平台对应的 natives classifier 键（无则 null） */
    fun legacyNativesClassifier(os: Os): String? = nativesMap[os.ruleName]
}

data class VersionInfo(
    val id: String,
    val type: String,
    val mainClass: String?,
    /** 1.13 之前的旧格式启动参数（单个空格分隔字符串） */
    val minecraftArguments: String?,
    /** arguments.jvm：元素为 String 或 JSONObject（带 rules）；旧版本为空 */
    val jvmArguments: List<Any>,
    /** arguments.game：同上 */
    val gameArguments: List<Any>,
    /** 权威 Java major 版本（javaVersion.majorVersion 字段），缺失时为 null */
    val javaMajorVersion: Int?,
    val client: ArtifactInfo?,
    val libraries: List<LibraryEntry>,
    val assetsId: String,
    val assetIndex: ArtifactInfo?,
    val raw: JSONObject,
)

data class AssetObject(val hash: String, val size: Long)

data class AssetIndex(val id: String?, val objects: Map<String, AssetObject>) {
    companion object {
        const val OBJECTS_BASE = "https://resources.download.minecraft.net"
        fun objectUrl(hash: String): String = "$OBJECTS_BASE/${hash.take(2)}/$hash"
    }
}

// ---------- JSON 解析 ----------

object MojangJson {

    fun parseManifest(raw: JSONObject): List<ManifestVersion> {
        val arr = raw.getJSONArray("versions")
        return (0 until arr.length()).map { i ->
            val v = arr.getJSONObject(i)
            ManifestVersion(
                id = v.getString("id"),
                type = v.getString("type"),
                url = v.getString("url"),
                releaseTime = v.optString("releaseTime", v.optString("time", "")),
                sha1 = v.optString("sha1", ""),
            )
        }
    }

    fun parseVersion(raw: JSONObject): VersionInfo {
        val args = raw.optJSONObject("arguments")
        return VersionInfo(
            id = raw.getString("id"),
            type = raw.optString("type", "release"),
            mainClass = raw.optString("mainClass")?.takeIf { it.isNotBlank() },
            minecraftArguments = raw.optString("minecraftArguments")?.takeIf { it.isNotBlank() },
            jvmArguments = argumentList(args?.opt("jvm")),
            gameArguments = argumentList(args?.opt("game")),
            javaMajorVersion = raw.optJSONObject("javaVersion")?.optInt("majorVersion", -1)?.takeIf { it > 0 },
            client = artifact(raw.optJSONObject("downloads")?.optJSONObject("client")),
            libraries = parseLibraries(raw.optJSONArray("libraries")),
            assetsId = raw.optString("assets", ""),
            assetIndex = artifact(raw.optJSONObject("assetIndex")),
            raw = raw,
        )
    }

    fun parseAssetIndex(raw: JSONObject): AssetIndex {
        val objects = raw.optJSONObject("objects") ?: JSONObject()
        val map = linkedMapOf<String, AssetObject>()
        for (key in objects.keys()) {
            val o = objects.getJSONObject(key)
            map[key] = AssetObject(hash = o.getString("hash"), size = o.optLong("size", 0))
        }
        return AssetIndex(id = raw.optString("id")?.takeIf { it.isNotBlank() }, objects = map)
    }

    private fun argumentList(v: Any?): List<Any> = when (v) {
        is JSONArray -> (0 until v.length()).map { val e = v.get(it); if (e is JSONObject || e is String) e else null }
            .filterNotNull()
        is String -> listOf(v)
        else -> emptyList()
    }

    private fun artifact(o: JSONObject?): ArtifactInfo? {
        o ?: return null
        val url = o.optString("url")
        if (url.isBlank()) return null
        return ArtifactInfo(
            url = url,
            sha1 = o.optString("sha1", ""),
            size = o.optLong("size", 0),
            path = o.optString("path")?.takeIf { it.isNotBlank() },
        )
    }

    private fun parseLibraries(arr: JSONArray?): List<LibraryEntry> {
        arr ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val l = arr.getJSONObject(i)
            val rulesArr = l.optJSONArray("rules")
            val downloads = l.optJSONObject("downloads")
            // 现代格式：downloads.artifact；远古格式（≤1.7）：顶层 url + url_hash
            val art = artifact(downloads?.optJSONObject("artifact"))
                ?: l.optString("url")?.takeIf { it.isNotBlank() }?.let {
                    ArtifactInfo(url = it, sha1 = l.optString("url_hash", ""), size = l.optLong("size", 0), path = null)
                }
            // 旧格式（≤1.12）：downloads.classifiers + natives 映射
            val classifiers = mutableMapOf<String, ArtifactInfo>()
            downloads?.optJSONObject("classifiers")?.let { c ->
                for (key in c.keys()) {
                    artifact(c.optJSONObject(key))?.let { classifiers[key] = it }
                }
            }
            val nativesMap = mutableMapOf<String, String>()
            l.optJSONObject("natives")?.let { n ->
                for (key in n.keys()) {
                    nativesMap[key] = n.getString(key)
                }
            }
            LibraryEntry(
                name = l.getString("name"),
                artifact = art,
                classifiers = classifiers,
                nativesMap = nativesMap,
                rules = if (rulesArr == null) emptyList() else (0 until rulesArr.length()).map { rulesArr.getJSONObject(it) },
            )
        }
    }
}
