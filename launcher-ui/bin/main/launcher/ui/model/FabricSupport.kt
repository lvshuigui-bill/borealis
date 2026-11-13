package launcher.ui.model

import launcher.core.ArtifactInfo
import launcher.core.Http
import launcher.core.LibraryEntry
import launcher.core.VersionInfo
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fabric 安装支持。
 *
 * Fabric 官方提供“合并后的 profile JSON”（含 mainClass / libraries / arguments），
 * 以 vanilla 版本为父（inheritsFrom）。这里把它合并成 LaunchBuilder 可直接消费的
 * [VersionInfo]：保留 vanilla 的 id / client jar / assets，替换 mainClass 并追加库与参数。
 * 这样现有下载、校验、natives、参数构造链路完全复用。
 */
object FabricSupport {

    private const val META = "https://meta.fabricmc.net/v2"

    suspend fun loaderVersions(gameVersion: String): List<String> = runCatching {
        val arr = JSONArray(Http.getString("$META/versions/loader/$gameVersion"))
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.optJSONObject("loader")?.optString("version")?.takeIf { it.isNotBlank() }
        }.distinct()
    }.getOrDefault(emptyList())

    suspend fun profile(gameVersion: String, loaderVersion: String): JSONObject =
        JSONObject(Http.getString("$META/versions/loader/$gameVersion/$loaderVersion/profile/json"))

    fun merge(vanilla: VersionInfo, profile: JSONObject): VersionInfo {
        val fabricLibs = parseLibraries(profile.optJSONArray("libraries"))
        val merged = LinkedHashMap<String, LibraryEntry>()
        vanilla.libraries.forEach { merged[it.name.split(':').take(2).joinToString(":")] = it }
        // 同名 group:artifact 由 Fabric 版本覆盖（ASM 等版本必须一致）
        fabricLibs.forEach { merged[it.name.split(':').take(2).joinToString(":")] = it }

        val args = profile.optJSONObject("arguments")
        val extraJvm = argList(args?.opt("jvm"))
        val extraGame = argList(args?.opt("game"))

        return vanilla.copy(
            mainClass = profile.optString("mainClass").takeIf { it.isNotBlank() } ?: vanilla.mainClass,
            jvmArguments = vanilla.jvmArguments + extraJvm,
            gameArguments = vanilla.gameArguments + extraGame,
            libraries = merged.values.toList(),
        )
    }

    private fun argList(v: Any?): List<Any> = when (v) {
        is JSONArray -> (0 until v.length()).mapNotNull { v.opt(it) }.filter { it is String || it is JSONObject }
        is String -> listOf(v)
        else -> emptyList()
    }

    private fun parseLibraries(arr: JSONArray?): List<LibraryEntry> {
        arr ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("name")
            val base = o.optString("url").takeIf { it.isNotBlank() } ?: "https://maven.fabricmc.net/"
            if (name.isBlank()) return@mapNotNull null
            val path = mavenPath(name)
            val url = base.trimEnd('/') + "/" + path
            LibraryEntry(
                name = name,
                artifact = ArtifactInfo(
                    url = url,
                    sha1 = o.optString("sha1"),
                    size = o.optLong("size", 0),
                    path = path,
                ),
                rules = emptyList(),
            )
        }
    }

    /** group:artifact:version[:classifier][@ext] → Maven 相对路径 */
    private fun mavenPath(name: String): String {
        val parts = name.split(':')
        if (parts.size < 3) return name.replace(':', '/') + ".jar"
        val group = parts[0]
        val artifact = parts[1]
        val rawVersion = parts[2]
        val ext = rawVersion.substringAfter('@', "jar")
        val version = rawVersion.substringBefore('@')
        val classifier = parts.getOrNull(3)?.substringBefore('@')?.takeIf { it.isNotBlank() }
        val file = buildString {
            append(artifact).append('-').append(version)
            if (classifier != null) append('-').append(classifier)
            append('.').append(ext)
        }
        return "${group.replace('.', '/')}/$artifact/$version/$file"
    }
}
