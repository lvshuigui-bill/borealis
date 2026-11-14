package launcher.ui.model

import launcher.core.ArtifactInfo
import launcher.core.Http
import launcher.core.LibraryEntry
import launcher.core.VersionInfo
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject

/**
 * Fabric 加载器：读取官方 meta 的 loader 列表，并把官方 profile JSON
 * 合并进 vanilla 的 [VersionInfo]，让下载、natives、参数构造全部复用同一条链路。
 */
object FabricService {

    private const val META = "https://meta.fabricmc.net/v2"

    /**
     * 已知的近期 loader 候选。Fabric meta 的「某游戏全部 loader」接口会返回
     * 数百 KB 的 launcherMeta 并经常被限速；改为直接探测 profile/json（3 KB），
     * 既快又只返回真正适用于该版本的 loader。
     */
    private val knownLoaders = listOf(
        "0.20.1", "0.19.1", "0.18.3", "0.17.3", "0.16.14", "0.16.9",
    )

    suspend fun loaderVersions(gameVersion: String, preferred: List<String> = emptyList()): List<String> {
        if (gameVersion.isBlank()) return emptyList()
        val candidates = (preferred + knownLoaders).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        return coroutineScope {
            candidates.take(3).map { candidate ->
                async { if (profileAvailable(gameVersion, candidate)) candidate else null }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun profileAvailable(gameVersion: String, loaderVersion: String): Boolean = runCatching {
        val profile = JSONObject(Http.getString("$META/versions/loader/$gameVersion/$loaderVersion/profile/json"))
        profile.optString("mainClass").isNotBlank()
    }.getOrDefault(false)

    suspend fun merge(vanilla: VersionInfo, gameVersion: String, loaderVersion: String): VersionInfo {
        val profile = JSONObject(Http.getString("$META/versions/loader/$gameVersion/$loaderVersion/profile/json"))
        val extraLibs = parseLibraries(profile.optJSONArray("libraries"))
        val merged = LinkedHashMap<String, LibraryEntry>()
        vanilla.libraries.forEach { merged[libraryKey(it.name)] = it }
        // 同名 group:artifact 由 Fabric 提供的新版本覆盖（ASM / Mixin 版本必须与 loader 一致）
        extraLibs.forEach { merged[libraryKey(it.name)] = it }
        val args = profile.optJSONObject("arguments")
        return vanilla.copy(
            mainClass = profile.optString("mainClass").takeIf { it.isNotBlank() } ?: vanilla.mainClass,
            jvmArguments = vanilla.jvmArguments + argList(args?.opt("jvm")),
            gameArguments = vanilla.gameArguments + argList(args?.opt("game")),
            libraries = merged.values.toList(),
        )
    }

    private fun libraryKey(name: String): String = name.split(':').take(2).joinToString(":")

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
            if (name.isBlank()) return@mapNotNull null
            val base = o.optString("url").takeIf { it.isNotBlank() } ?: "https://maven.fabricmc.net/"
            val path = mavenPath(name)
            LibraryEntry(
                name = name,
                artifact = ArtifactInfo(
                    url = base.trimEnd('/') + "/" + path,
                    sha1 = o.optString("sha1"),
                    size = o.optLong("size", 0),
                    path = path,
                ),
                rules = emptyList(),
            )
        }
    }

    /** group:artifact:version[:classifier][@ext] → Maven 仓库相对路径 */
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
        return group.replace('.', '/') + "/" + artifact + "/" + version + "/" + file
    }
}
