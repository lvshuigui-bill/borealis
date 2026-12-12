package launcher.ui.model

import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import launcher.download.Sha1
import org.json.JSONArray
import org.json.JSONObject

/**
 * Modrinth v2 客户端：搜索、版本解析、文件下载。
 * 所有网络与磁盘操作都在 IO 调度器；UI 只接收进度回调。
 */
class ModrinthService {

    data class Page(val items: List<StoreItem>, val totalHits: Int)

    data class VersionFile(
        val fileName: String,
        val url: String,
        val size: Long,
        val sha1: String?,
    )

    data class ModVersion(
        val id: String,
        val versionNumber: String,
        val gameVersions: List<String>,
        val loaders: List<String>,
        val datePublished: String,
        val file: VersionFile?,
    )

    private val client: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(12))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(40))
            .header("User-Agent", "BorealisLauncher/0.4 (local launcher)")
            .GET()
            .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() !in 200..299) error("HTTP " + response.statusCode())
        response.body()
    }

    suspend fun search(
        query: String,
        projectType: String?,
        category: String,
        sort: StoreSort,
        gameVersion: String?,
        loader: String?,
        limit: Int,
        offset: Int,
    ): Page = withContext(Dispatchers.IO) {
        val facets = JSONArray()
        if (projectType != null) facets.put(JSONArray().put("project_type:" + projectType))
        if (category.isNotBlank() && category != "全部") facets.put(JSONArray().put("categories:" + category))
        if (!gameVersion.isNullOrBlank()) facets.put(JSONArray().put("versions:" + gameVersion))
        if (!loader.isNullOrBlank()) facets.put(JSONArray().put("categories:" + loader))
        val url = buildString {
            append("https://api.modrinth.com/v2/search?query=")
            append(encode(query))
            if (facets.length() > 0) append("&facets=").append(encode(facets.toString()))
            append("&index=").append(sort.apiIndex)
            append("&limit=").append(limit.coerceIn(1, 50))
            append("&offset=").append(offset.coerceAtLeast(0))
        }
        val root = JSONObject(get(url))
        val hits = root.optJSONArray("hits") ?: JSONArray()
        val items = (0 until hits.length()).mapNotNull { i -> parseHit(hits.optJSONObject(i), gameVersion, loader) }
        Page(items, root.optInt("total_hits", items.size))
    }

    suspend fun featuredModpack(): StoreItem? = runCatching {
        search("", "modpack", "全部", StoreSort.DOWNLOADS, null, null, 1, 0).items.firstOrNull()
    }.getOrNull()

    suspend fun projectVersions(projectId: String, gameVersion: String?, loader: String?): List<ModVersion> =
        withContext(Dispatchers.IO) {
            val url = buildString {
                append("https://api.modrinth.com/v2/project/").append(projectId).append("/version")
                val params = mutableListOf<String>()
                if (!gameVersion.isNullOrBlank()) params += "game_versions=" + encode(JSONArray().put(gameVersion).toString())
                if (!loader.isNullOrBlank()) params += "loaders=" + encode(JSONArray().put(loader).toString())
                if (params.isNotEmpty()) append("?").append(params.joinToString("&"))
            }
            val arr = JSONArray(get(url))
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val files = o.optJSONArray("files") ?: JSONArray()
                val fileObj = (0 until files.length())
                    .mapNotNull { files.optJSONObject(it) }
                    .firstOrNull { it.optBoolean("primary", false) }
                    ?: (0 until files.length()).mapNotNull { files.optJSONObject(it) }.firstOrNull()
                val file = fileObj?.let {
                    VersionFile(
                        fileName = it.optString("filename"),
                        url = it.optString("url"),
                        size = it.optLong("size", 0),
                        sha1 = it.optJSONObject("hashes")?.optString("sha1")?.takeIf { s -> s.isNotBlank() },
                    )
                }?.takeIf { it.fileName.isNotBlank() && it.url.isNotBlank() }
                ModVersion(
                    id = o.optString("id"),
                    versionNumber = o.optString("version_number"),
                    gameVersions = o.optJSONArray("game_versions")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it) } }.orEmpty(),
                    loaders = o.optJSONArray("loaders")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it) } }.orEmpty(),
                    datePublished = o.optString("date_published"),
                    file = file,
                )
            }
        }

    suspend fun download(file: VersionFile, dest: Path, onProgress: (Long) -> Unit = {}): Path =
        withContext(Dispatchers.IO) {
            dest.toFile().parentFile?.mkdirs()
            val part = dest.resolveSibling(dest.fileName.toString() + ".part")
            val request = HttpRequest.newBuilder(URI.create(file.url))
                .timeout(Duration.ofMinutes(10))
                .header("User-Agent", "BorealisLauncher/0.4 (local launcher)")
                .GET()
                .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
            if (response.statusCode() !in 200..299) error("HTTP " + response.statusCode())
            var received = 0L
            var reported = 0L
            try {
                Files.newOutputStream(part).use { out ->
                    response.body().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            received += n
                            if (received / 1048576 > reported / 1048576) {
                                reported = received
                                onProgress(received)
                            }
                        }
                    }
                }
                onProgress(received)
                if (!file.sha1.isNullOrBlank()) {
                    val actual = Sha1.of(part)
                    if (!actual.equals(file.sha1, true)) {
                        Files.deleteIfExists(part)
                        error("SHA-1 校验失败")
                    }
                }
                Files.move(part, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                dest
            } catch (e: Exception) {
                runCatching { Files.deleteIfExists(part) }
                throw e
            }
        }

    private fun parseHit(o: JSONObject?, gameVersion: String?, loader: String?): StoreItem? {
        o ?: return null
        val projectId = o.optString("project_id").takeIf { it.isNotBlank() } ?: return null
        val categories = o.optJSONArray("categories")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it) } }.orEmpty()
        val versions = o.optJSONArray("versions")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it) } }.orEmpty()
        val knownLoaders = listOf("fabric", "forge", "neoforge", "quilt", "liteloader", "rift")
        val loaders = categories.filter { it.lowercase() in knownLoaders }
        val versionOk = gameVersion.isNullOrBlank() || versions.isEmpty() || gameVersion in versions
        val loaderOk = loader.isNullOrBlank() || loaders.isEmpty() || loaders.any { it.equals(loader, true) }
        val reason = when {
            !versionOk -> "不兼容 " + gameVersion
            !loaderOk -> "需要 " + loaders.joinToString("/")
            else -> null
        }
        return StoreItem(
            projectId = projectId,
            slug = o.optString("slug"),
            title = o.optString("title"),
            description = o.optString("description"),
            author = o.optString("author"),
            iconUrl = o.optString("icon_url").takeIf { it.isNotBlank() },
            downloads = o.optLong("downloads", 0),
            updated = o.optString("date_modified"),
            categories = categories,
            gameVersions = versions,
            loaders = loaders,
            projectType = o.optString("project_type"),
            source = "Modrinth",
            compatible = reason == null,
            incompatibleReason = reason,
        )
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20")
}
