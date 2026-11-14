package launcher.ui.model

import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import launcher.core.ManifestVersion
import launcher.core.MojangApiClient
import launcher.core.VersionInfo
import launcher.download.DownloadManager
import launcher.launch.GameFilesInstaller
import launcher.launch.LauncherLayout

data class PreparedGame(
    val plan: GameFilesInstaller.Plan,
    val info: VersionInfo,
    val assetCount: Int,
)

/**
 * 游戏文件服务：版本元数据、安装计划、下载校验、natives 展开。
 * 网络与磁盘操作全部在 IO 线程完成，调用方只消费进度回调。
 */
class GameFilesService(private val dataDir: Path) {

    private val api = MojangApiClient()
    private val installer = GameFilesInstaller(dataDir)
    private val vanillaCache = HashMap<String, VersionInfo>()
    private val fabricCache = HashMap<String, VersionInfo>()

    suspend fun fetchManifest(): List<ManifestVersion> = api.fetchManifest()

    suspend fun versionInfo(instance: Instance, manifest: List<ManifestVersion>): VersionInfo =
        withContext(Dispatchers.IO) {
            val vanilla = vanillaCache[instance.versionId] ?: run {
                val entry = manifest.firstOrNull { it.id == instance.versionId }
                    ?: error("版本清单中没有 " + instance.versionId)
                api.fetchVersionInfo(entry).also { vanillaCache[instance.versionId] = it }
            }
            if (instance.loader != Loader.FABRIC) return@withContext vanilla
            val loaderVersion = instance.loaderVersion
                ?: FabricService.loaderVersions(instance.versionId).firstOrNull()
                ?: error("Fabric 没有适用于 " + instance.versionId + " 的加载器")
            val key = instance.versionId + "@" + loaderVersion
            fabricCache[key] ?: FabricService.merge(vanilla, instance.versionId, loaderVersion)
                .also { fabricCache[key] = it }
        }

    fun isInstalled(info: VersionInfo): Boolean = Files.exists(LauncherLayout.versionJar(dataDir, info.id))

    fun installedVersionIds(): Set<String> = runCatching {
        val versionsRoot = LauncherLayout.versionDir(dataDir, "_").parent ?: return@runCatching emptySet()
        if (!Files.isDirectory(versionsRoot)) return@runCatching emptySet()
        Files.list(versionsRoot).use { stream ->
            stream.filter { Files.isDirectory(it) }
                .flatMap { dir ->
                    val ids = mutableListOf<String>()
                    val name = dir.fileName.toString()
                    if (Files.exists(dir.resolve(name + ".jar"))) ids += name
                    if (name.startsWith("fabric-loader-")) {
                        val game = name.removePrefix("fabric-loader-").substringAfter('-', "")
                        if (game.isNotBlank()) ids += game
                    }
                    ids.stream()
                }
                .toList()
                .toSet()
        }
    }.getOrDefault(emptySet())

    /**
     * 构建安装计划并下载/校验全部文件，最后展开 natives。
     * [onProgress] 在 IO 线程回调；调用方自行切回 UI 调度器。
     */
    suspend fun prepare(
        instance: Instance,
        manifest: List<ManifestVersion>,
        concurrency: Int,
        verifyOnly: Boolean,
        onProgress: (DownloadManager.Progress) -> Unit,
    ): PreparedGame = withContext(Dispatchers.IO) {
        val info = versionInfo(instance, manifest)
        val index = runCatching { api.fetchAssetIndex(info) }.getOrNull()
        val plan = installer.buildPlan(info, index, includeAssets = true)
        listOf("mods", "saves", "resourcepacks", "shaderpacks", "logs", "config")
            .forEach { runCatching { Files.createDirectories(instance.gameDir.resolve(it)) } }
        runCatching { Files.createDirectories(instance.gameDir) }

        val dl = DownloadManager(maxConcurrent = concurrency.coerceIn(1, 32))
        val progressJob = launch(Dispatchers.IO) {
            dl.progress.collect { onProgress(it) }
        }
        try {
            onProgress(dl.progress.value)
            val failed = dl.downloadAll(plan.files)
            if (failed.isNotEmpty()) error(failed.size.toString() + " 个文件下载失败：" + failed.first().message)
            installer.extractNatives(plan)
        } finally {
            progressJob.cancelAndJoin()
        }
        PreparedGame(plan, info, index?.objects?.size ?: 0)
    }

    /** 只构建安装计划（不下载），用于启动与复制启动命令。 */
    suspend fun plan(instance: Instance, manifest: List<ManifestVersion>): PreparedGame = withContext(Dispatchers.IO) {
        val info = versionInfo(instance, manifest)
        val index = runCatching { api.fetchAssetIndex(info) }.getOrNull()
        val plan = installer.buildPlan(info, index, includeAssets = true)
        PreparedGame(plan, info, index?.objects?.size ?: 0)
    }

    suspend fun assetCount(info: VersionInfo): Int = withContext(Dispatchers.IO) {
        runCatching { api.fetchAssetIndex(info)?.objects?.size ?: 0 }.getOrDefault(0)
    }

    suspend fun dirSize(dir: Path): Long = withContext(Dispatchers.IO) {
        if (!Files.isDirectory(dir)) return@withContext 0L
        runCatching {
            Files.walk(dir).use { walk ->
                walk.filter { Files.isRegularFile(it) }.mapToLong { runCatching { Files.size(it) }.getOrDefault(0L) }.sum()
            }
        }.getOrDefault(0L)
    }

    suspend fun worldCount(dir: Path): Int = withContext(Dispatchers.IO) {
        val saves = dir.resolve("saves")
        if (!Files.isDirectory(saves)) return@withContext 0
        runCatching {
            Files.list(saves).use { list ->
                list.filter { Files.isDirectory(it) && Files.exists(it.resolve("level.dat")) }.count().toInt()
            }
        }.getOrDefault(0)
    }
}
