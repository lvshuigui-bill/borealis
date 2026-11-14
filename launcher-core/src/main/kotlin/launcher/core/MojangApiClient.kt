package launcher.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * 轻量 HTTP 工具：JDK 自带 HttpClient，零额外依赖。
 * 全部阻塞操作都收敛在 Dispatchers.IO，UI 线程永不碰网络。
 */
object Http {
    // 连接超时需小于调用方的单次预算（如 Fabric 列表 20s），否则超时后仍在空转连接。
    val client: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(12))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    private fun request(url: String, timeout: Duration): HttpRequest =
        HttpRequest.newBuilder(URI.create(url)).timeout(timeout).GET().build()

    suspend fun getString(url: String): String = withContext(Dispatchers.IO) {
        client.send(request(url, Duration.ofMinutes(2)), HttpResponse.BodyHandlers.ofString()).body()
    }

    /** 流式下载到文件，返回实际字节数；[onProgress] 每下载 1MB 回调一次（用于进度）。 */
    suspend fun streamToFile(url: String, dest: java.nio.file.Path, onProgress: ((Long) -> Unit)? = null): Long =
        withContext(Dispatchers.IO) {
            dest.toFile().parentFile?.mkdirs()
            val resp = client.send(request(url, Duration.ofMinutes(10)), HttpResponse.BodyHandlers.ofInputStream())
            if (resp.statusCode() !in 200..299) error("HTTP ${resp.statusCode()} for $url")
            var total = 0L
            var lastReported = 0L
            val buf = ByteArray(64 * 1024)
            java.nio.file.Files.newOutputStream(dest).use { out ->
                resp.body().use { ins ->
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        total += n
                        if (onProgress != null && total / (1024 * 1024) > lastReported / (1024 * 1024)) {
                            lastReported = total
                            onProgress(total)
                        }
                    }
                }
            }
            total
        }
}

/**
 * Mojang 元数据接口客户端。
 *
 * 端点（已验证）：
 * - 版本清单：piston-meta.mojang.com/mc/game/version_manifest_v2.json
 * - 单版本 json / 资源索引：清单条目里的 url
 * - 资源对象：resources.download.minecraft.net/<hash 前 2 位>/<hash>
 */
class MojangApiClient {

    companion object {
        const val MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    }

    suspend fun fetchManifest(): List<ManifestVersion> =
        MojangJson.parseManifest(org.json.JSONObject(Http.getString(MANIFEST_URL)))

    suspend fun fetchVersionInfo(v: ManifestVersion): VersionInfo =
        MojangJson.parseVersion(org.json.JSONObject(Http.getString(v.url)))

    suspend fun fetchAssetIndex(info: VersionInfo): AssetIndex? {
        val ai = info.assetIndex ?: return null
        return MojangJson.parseAssetIndex(org.json.JSONObject(Http.getString(ai.url)))
    }
}
