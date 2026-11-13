package launcher.ui.model

import launcher.core.Http
import launcher.download.Sha1
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Modrinth v2 API 客户端（搜索 / 版本解析 / 下载）。
 *
 * 只使用官方公开 API，不需要 API Key；CurseForge 的搜索接口需要 Key，
 * 因此“双源”当前以 Modrinth 为主源，CurseForge 选项会在界面上明确提示不可用。
 */
class ModrinthClient {

    companion object {
        const val BASE = "https://api.modrinth.com/v2"
        val USER_AGENT = "mc-launcher/0.1 (Compose Desktop)"
    }

    data class SearchResult(val items: List<StoreItem>, val totalHits: Int)

    data class VersionFile(
        val url: String,
        val fileName: String,
        val sha1: String,
        val size: Long,
    )

    data class ModVersion(
        val id: String,
        val projectId: String,
        val versionNumber: String,
        val name: String,
        val versionType: String,
        val gameVersions: List<String>,
        val loaders: List<String>,
        val datePublished: String,
        val file: VersionFile?,
        val dependencies: List<JSONObject> = emptyList(),
    )

    fun categorySlug(label: String): String? = when (label) {
        "全部" -> null
        "性能" -> "optimization"
        "物品管理" -> "storage"
        "地图" -> "worldgen"
        "工具" -> "utility"
        "装饰" -> "decoration"
        "科技" -> "technology"
        "魔法" -> "magic"
        "冒险" -> "adventure"
        "库" -> "library"
        "光影" -> "shaders"
        "卡通" -> "cartoon"
        "写实" -> "realistic"
        else -> null
    }

    suspend fun search(
        query: String,
        projectType: String?,
        category: String,
        sort: StoreSort,
        limit: Int = 24,
        offset: Int = 0,
    ): SearchResult {
        val facets = JSONArray()
        if (projectType != null) facets.put(JSONArray().put("project_type:$projectType"))
        categorySlug(category)?.let { facets.put(JSONArray().put("categories:$it")) }
        val url = buildString {
            append(BASE).append("/search?query=").append(enc(query))
            append("&limit=").append(limit.coerceIn(1, 100))
            append("&offset=").append(offset.coerceAtLeast(0))
            append("&index=").append(sort.index)
            if (facets.length() > 0) append("&facets=").append(enc(facets.toString()))
        }
        val root = JSONObject(Http.getString(url))
        val hits = root.optJSONArray("hits") ?: JSONArray()
        val items = (0 until hits.length()).mapNotNull { parseSearchHit(hits.optJSONObject(it)) }
        return SearchResult(items, root.optInt("total_hits", items.size))
    }

    suspend fun featuredModpack(): StoreItem? {
        val r = runCatching { search("", "modpack", "全部", StoreSort.DOWNLOADS, limit = 1, offset = 0) }.getOrNull()
        return r?.items?.firstOrNull()
    }

    suspend fun projectVersions(projectId: String, gameVersion: String?, loader: String?): List<ModVersion> {
        val url = buildString {
            append(BASE).append("/project/").append(projectId).append("/version?")
            val q = mutableListOf<String>()
            if (!gameVersion.isNullOrBlank()) q += "game_versions=" + enc(JSONArray().put(gameVersion).toString())
            if (!loader.isNullOrBlank()) q += "loaders=" + enc(JSONArray().put(loader).toString())
            append(q.joinToString("&"))
        }
        val arr = JSONArray(Http.getString(url))
        return (0 until arr.length()).mapNotNull { parseVersion(arr.optJSONObject(it)) }
    }

    /** 通过已安装 jar 的 SHA-1 反查 Modrinth 版本（用于检查更新 / 识别项目） */
    suspend fun versionByHash(sha1: String): ModVersion? = runCatching {
        val root = JSONObject(Http.getString("$BASE/version_file/$sha1?algorithm=sha1"))
        parseVersion(root)
    }.getOrNull()

    suspend fun download(file: VersionFile, dest: Path, onProgress: (Long) -> Unit = {}) {
        Files.createDirectories(dest.parent)
        val part = dest.resolveSibling(dest.fileName.toString() + ".part")
        runCatching { Files.deleteIfExists(part) }
        try {
            Http.streamToFile(file.url, part) { onProgress(it) }
            if (file.sha1.isNotBlank()) {
                val actual = Sha1.of(part)
                require(actual.equals(file.sha1, ignoreCase = true)) { "SHA-1 不匹配: 期望 ${file.sha1}，实际 $actual" }
            }
            Files.move(part, dest, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: Exception) {
            runCatching { Files.deleteIfExists(part) }
            throw e
        }
    }

    fun projectUrl(item: StoreItem): String {
        val type = when (item.projectType) {
            "mod" -> "mod"
            "shader" -> "shader"
            "resourcepack" -> "resourcepack"
            "modpack" -> "modpack"
            "datapack" -> "datapack"
            else -> "project"
        }
        return "https://modrinth.com/$type/${item.slug}"
    }

    private fun parseSearchHit(o: JSONObject?): StoreItem? {
        o ?: return null
        val id = o.optString("project_id")
        if (id.isBlank()) return null
        return StoreItem(
            projectId = id,
            slug = o.optString("slug", id),
            title = o.optString("title", "未命名"),
            description = o.optString("description", ""),
            author = o.optString("author", ""),
            iconUrl = o.optString("icon_url").takeIf { it.isNotBlank() },
            downloads = o.optLong("downloads", 0),
            updated = o.optString("date_modified", ""),
            categories = o.optJSONArray("categories")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
            gameVersions = o.optJSONArray("versions")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
            projectType = o.optString("project_type", "mod"),
            source = "Modrinth",
        )
    }

    private fun parseVersion(o: JSONObject?): ModVersion? {
        o ?: return null
        val files = o.optJSONArray("files") ?: JSONArray()
        val primary = (0 until files.length())
            .mapNotNull { files.optJSONObject(it) }
            .firstOrNull { it.optBoolean("primary", false) }
            ?: (0 until files.length()).mapNotNull { files.optJSONObject(it) }.firstOrNull()
        val file = primary?.let { f ->
            VersionFile(
                url = f.optString("url"),
                fileName = f.optString("filename"),
                sha1 = f.optJSONObject("hashes")?.optString("sha1", "") ?: "",
                size = f.optLong("size", 0),
            )
        }?.takeIf { it.url.isNotBlank() && it.fileName.isNotBlank() }
        return ModVersion(
            id = o.optString("id"),
            projectId = o.optString("project_id"),
            versionNumber = o.optString("version_number"),
            name = o.optString("name"),
            versionType = o.optString("version_type"),
            gameVersions = o.optJSONArray("game_versions")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
            loaders = o.optJSONArray("loaders")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
            datePublished = o.optString("date_published"),
            file = file,
            dependencies = o.optJSONArray("dependencies")?.let { a ->
                (0 until a.length()).mapNotNull { a.optJSONObject(it) }
            } ?: emptyList(),
        )
    }

    private fun enc(s: String): String = URLEncoder.encode(s, Charsets.UTF_8)
}
