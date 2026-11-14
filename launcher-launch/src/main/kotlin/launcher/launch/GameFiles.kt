package launcher.launch

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import launcher.core.ArgumentEngine
import launcher.core.AssetIndex
import launcher.core.PathUtils
import launcher.core.VersionInfo

/**
 * 游戏文件安装器（开发文档第 4 章）。
 *
 * 职责：
 * - 从 version.json 生成"安装计划"：需要哪些文件、放到哪、用什么 SHA-1 校验；
 * - natives jar 展开：保留 jar 内 `os/arch/...` 路径 + 扁平叶子副本 + 26.x 子目录
 *   （布局已用 LWJGL 真实加载行为实测验证，见开发文档 5.2）；
 * - assets 按 hash 命名，天然幂等，多版本共享。
 */
class GameFilesInstaller(
    private val dataDir: Path,
    private val engine: ArgumentEngine = ArgumentEngine(),
) {

    data class Plan(
        val versionInfo: VersionInfo,
        val dataDir: Path,
        val versionDir: Path,
        val nativesDir: Path,
        val clientJar: Path,
        /** classpath 条目（清单顺序，客户端 jar 在最后） */
        val classpathJars: List<Path>,
        /** 需要展开的 natives jar */
        val nativeJars: List<Path>,
        /** 全部待下载文件（含 assets） */
        val files: List<launcher.download.DownloadManager.Task>,
        val assetsCount: Int,
    )

    suspend fun buildPlan(
        info: VersionInfo,
        assetIndex: AssetIndex?,
        includeAssets: Boolean,
    ): Plan = withContext(Dispatchers.IO) {
        val versionDir = LauncherLayout.versionDir(dataDir, info.id)
        val nativesDir = versionDir.resolve("natives")
        val clientJar = versionDir.resolve("${info.id}.jar")

        val classpathJars = mutableListOf<Path>()
        val nativeJars = mutableListOf<Path>()
        val files = mutableListOf<launcher.download.DownloadManager.Task>()
        val libsRoot = LauncherLayout.librariesDir(dataDir)

        // 1) libraries：rules 允许 → 按 natives 键分类
        //    现代格式（1.13+）：natives 是独立库条目，名字带 :natives-<平台>
        //    旧格式（≤1.12）：主 artifact（可能为空壳）上 classpath，
        //                    natives 取 downloads.classifiers[natives[os]] 展开
        for (lib in info.libraries) {
            val art = lib.artifact ?: continue
            if (!engine.rulesAllow(lib.rules)) continue
            val key = lib.nativesKey
            val isNative = key != null && engine.os.matchesNativesKey(key)
            val dest = libsRoot.resolve(art.path ?: lib.name.replace(':', '/'))
            if (isNative) {
                nativeJars.add(dest)
            } else {
                classpathJars.add(dest)
            }
            files.add(
                launcher.download.DownloadManager.Task(
                    lib.name, art.url, dest, art.sha1, art.size,
                ),
            )
            val legacyKey = lib.legacyNativesClassifier(engine.os)
            if (legacyKey != null) {
                val natArt = lib.classifiers[legacyKey]
                if (natArt != null) {
                    val natDest = libsRoot.resolve(natArt.path ?: lib.name.replace(':', '/') + "-$legacyKey.jar")
                    nativeJars.add(natDest)
                    files.add(
                        launcher.download.DownloadManager.Task(
                            "${lib.name} ($legacyKey)", natArt.url, natDest, natArt.sha1, natArt.size,
                        ),
                    )
                }
            }
        }

        // 2) 客户端 jar（classpath 末尾）
        info.client?.let { c ->
            files.add(
                launcher.download.DownloadManager.Task(
                    "${info.id} (client.jar)", c.url, clientJar, c.sha1, c.size,
                ),
            )
            classpathJars.add(clientJar)
        }

        // 3) assets：先索引文件（assets/indexes/<id>.json，游戏启动时必读），再对象文件
        var assetsCount = 0
        if (includeAssets && assetIndex != null) {
            info.assetIndex?.let { ai ->
                val indexDest = LauncherLayout.assetsDir(dataDir)
                    .resolve("indexes").resolve("${info.assetsId}.json")
                files.add(
                    launcher.download.DownloadManager.Task(
                        "assets-index:${info.assetsId}", ai.url, indexDest, ai.sha1, ai.size,
                    ),
                )
            }
            val objRoot = LauncherLayout.assetsDir(dataDir).resolve("objects")
            for ((name, obj) in assetIndex.objects) {
                val url = AssetIndex.objectUrl(obj.hash)
                val dest = objRoot.resolve(obj.hash.take(2)).resolve(obj.hash)
                files.add(launcher.download.DownloadManager.Task("assets:$name", url, dest, null, obj.size))
                assetsCount++
            }
        }

        Files.createDirectories(versionDir)
        Plan(info, dataDir, versionDir, nativesDir, clientJar, classpathJars, nativeJars, files, assetsCount)
    }

    /**
     * 把 natives jar 展开到 [Plan.nativesDir]。返回展开的文件数；0 表示无需展开。
     *
     * 布局（对 1.8.9 ~ 26.3 全兼容）：
     * ```
     * natives/
     * ├── linux/x64/org/lwjgl/liblwjgl.so   保留 jar 内路径（java.library.path 含 <root> 时的搜索 1）
     * ├── liblwjgl.so                        扁平叶子副本（java.library.path 含 <root> 时的搜索 2）
     * ├── java/liblwjgl.so                   26.x 把 java.library.path 指向 <root>/java
     * └── jna/ lwjgl/ netty/                 26.x 运行时 scratch 目录（空目录即可）
     * ```
     */
    suspend fun extractNatives(plan: Plan): Int = withContext(Dispatchers.IO) {
        val marker = plan.nativesDir.resolve(".extracted")
        val fingerprint = plan.nativeJars.joinToString("|") { it.fileName.toString() }
        if (Files.exists(marker) && runCatching { Files.readString(marker) }.getOrNull() == fingerprint) {
            return@withContext 0
        }
        if (Files.exists(plan.nativesDir)) PathUtils.deleteDirRecursive(plan.nativesDir)
        Files.createDirectories(plan.nativesDir)
        for (sub in listOf("java", "jna", "lwjgl", "netty")) Files.createDirectories(plan.nativesDir.resolve(sub))

        var count = 0
        for (jar in plan.nativeJars) {
            if (!Files.exists(jar)) continue
            ZipInputStream(Files.newInputStream(jar)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && !entry.name.startsWith("META-INF/")) {
                        val rel = plan.nativesDir.resolve(entry.name).normalize()
                        require(rel.startsWith(plan.nativesDir)) { "非法 zip 条目: ${entry.name}" }
                        rel.parent?.let { Files.createDirectories(it) }
                        Files.newOutputStream(rel).use { zis.copyTo(it) }
                        // 扁平副本：让 java.library.path 指向 natives/ 或 natives/java/ 都能命中。
                        // 仅对含子目录的条目（jar 内真实路径形如 os/arch/.../x.so）；
                        // 根条目（无 /）复制进 natives/ 会指向自身，进 java/ 纯属多余。
                        if (entry.name.contains('/')) {
                            for (flatDir in listOf(plan.nativesDir, plan.nativesDir.resolve("java"))) {
                                val flat = flatDir.resolve(rel.fileName)
                                if (!Files.exists(flat)) Files.copy(rel, flat, StandardCopyOption.REPLACE_EXISTING)
                            }
                        }
                        count++
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        Files.writeString(marker, fingerprint)
        count
    }
}

/** 数据目录布局的统一入口（core.LauncherPaths 的具体化） */
object LauncherLayout {
    fun versionDir(dataDir: Path, id: String): Path = dataDir.resolve("versions").resolve(sanitize(id))
    fun versionJar(dataDir: Path, id: String): Path = versionDir(dataDir, id).resolve("$id.jar")
    fun librariesDir(dataDir: Path): Path = dataDir.resolve("libraries")
    fun assetsDir(dataDir: Path): Path = dataDir.resolve("assets")

    private fun sanitize(id: String): String = id.replace(Regex("""[\\/:*?"<>|]"""), "_")
}
