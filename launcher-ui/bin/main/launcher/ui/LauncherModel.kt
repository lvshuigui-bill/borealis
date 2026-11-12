package launcher.ui

import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import launcher.core.ArgumentEngine
import launcher.core.JavaVersions
import launcher.core.LauncherPaths
import launcher.core.MojangApiClient
import launcher.core.ManifestVersion
import launcher.core.TokenContext
import launcher.core.VersionInfo
import launcher.download.DownloadManager
import launcher.jre.JavaInstall
import launcher.jre.JreManager
import launcher.launch.GameFilesInstaller
import launcher.launch.GameLauncher
import launcher.launch.LaunchBuilder
import launcher.launch.LauncherLayout

/**
 * 界面状态与操作编排（UI 层只消费 StateFlow，不做阻塞 I/O —— 开发文档 4.3 节）。
 */
class LauncherModel(private val dataDir: Path = LauncherPaths.dataDir()) {

    private val api = MojangApiClient()
    private val jre = JreManager(dataDir)
    private val installer = GameFilesInstaller(dataDir)
    private val dl = DownloadManager(maxConcurrent = 12)
    private val game = GameLauncher()
    private val builder = LaunchBuilder(ArgumentEngine())

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    data class State(
        val versions: List<ManifestVersion> = emptyList(),
        val latestRelease: String = "",
        val selected: String = "",
        val info: VersionInfo? = null,
        val assetCount: Int = 0,
        val busy: String? = null,
        val error: String? = null,
        val requiredJava: Int? = null,
        val javaInstall: JavaInstall? = null,
        val progress: DownloadManager.Progress? = null,
        val installed: Boolean = false,
        val status: String? = null,
        val exitCode: Int? = null,
        val stopped: Boolean = false,
        val lines: List<String> = emptyList(),
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private fun log(msg: String) {
        println("[model] ${java.time.LocalDateTime.now()} $msg")
        System.out.flush()
    }

    init {
        log("UI 初始化")
        refresh()
    }

    fun refresh() {
        scope.launch {
            _state.update { it.copy(busy = "拉取版本清单 ...", error = null) }
            runCatching {
                val all = api.fetchManifest()
                val latest = all.firstOrNull { it.type == "release" }
                // 优先恢复上次启动的版本，其次最新正式版
                val last = readLastVersion()
                val preferred = if (last != null && all.any { it.id == last }) last else latest?.id
                val hadSelection = _state.value.info != null
                _state.update { s ->
                    s.copy(
                        versions = all,
                        latestRelease = latest?.id.orEmpty(),
                        selected = s.selected.ifBlank { preferred.orEmpty() },
                        busy = null,
                    )
                }
                // 首次加载自动选中并拉取版本信息（避免信息卡永远停在"加载中"）
                if (!hadSelection && preferred != null) {
                    selectVersion(preferred)
                }
            }.onFailure { e ->
                _state.update { it.copy(busy = null, error = "版本清单拉取失败: ${e.message}") }
            }
        }
    }

    fun selectVersion(id: String) {
        val clean = id.trim()
        if (clean.isEmpty()) return
        if (_state.value.selected == clean && _state.value.info != null) return
        log("selectVersion $clean")
        _state.update { it.copy(selected = clean) }
        scope.launch {
            _state.update { it.copy(busy = "加载 $clean ...", info = null, javaInstall = null, installed = false, error = null) }
            runCatching {
                val manifest = _state.value.versions.ifEmpty { api.fetchManifest() }
                val v = manifest.first { it.id == clean }
                val info = api.fetchVersionInfo(v)
                val idx = api.fetchAssetIndex(info)
                val required = info.javaMajorVersion ?: JavaVersions.fallbackMajorFor(clean)
                val java = jre.findJava(required)
                // 本地已有完整客户端 jar → 视为文件就绪（无需再点一次下载）
                val ready = Files.exists(LauncherLayout.versionJar(dataDir, info.id))
                _state.update { s ->
                    s.copy(
                        info = info,
                        assetCount = idx?.objects?.size ?: 0,
                        requiredJava = required,
                        javaInstall = java,
                        installed = ready,
                        status = if (ready) (s.status ?: "文件已就绪") else s.status,
                        busy = null,
                    )
                }
                log("selectVersion $clean 完成: java=$required, matched=${java?.major}")
            }.onFailure { e ->
                log("selectVersion $clean 失败: ${e.message}")
                _state.update { it.copy(busy = null, error = e.message ?: "未知错误") }
            }
        }
    }

    fun ensureJava() {
        val major = _state.value.requiredJava ?: return
        scope.launch {
            _state.update { it.copy(busy = "准备 JRE $major ...", error = null) }
            runCatching {
                val java = jre.ensureJava(major) { line ->
                    _state.update { s -> s.copy(lines = (s.lines + line).takeLast(2000)) }
                }
                _state.update { s -> s.copy(javaInstall = java, busy = null, status = "JRE $major 就绪") }
            }.onFailure { e ->
                _state.update { it.copy(busy = null, error = "JRE 准备失败: ${e.message}") }
            }
        }
    }

    fun install() {
        if (_state.value.busy != null) return // 防并发：下载/启动期间忽略重复触发
        val info = _state.value.info ?: return
        log("install ${info.id} 开始")
        scope.launch {
            _state.update { it.copy(busy = "下载游戏文件 ...", installed = false, progress = null, error = null) }
            val progressJob = launch {
                dl.progress.collect { p -> _state.update { it.copy(progress = p) } }
            }
            runCatching {
                val idx = api.fetchAssetIndex(info)
                val plan = installer.buildPlan(info, idx, includeAssets = true)
                val failed = dl.downloadAll(plan.files)
                installer.extractNatives(plan)
                if (failed.isNotEmpty()) {
                    error("${failed.size} 个文件失败: " + failed.first().message)
                }
                _state.update { s -> s.copy(installed = true, busy = null, progress = null, status = "文件下载与 SHA-1 校验完成") }
                log("install ${info.id} 完成")
            }.onFailure { e ->
                _state.update { it.copy(busy = null, error = "下载失败: ${e.message}") }
            }
            progressJob.cancel()
        }
    }

    fun launch() {
        val st = _state.value
        val info = st.info ?: return
        val java = st.javaInstall ?: return
        if (st.busy != null) return // 防并发：下载/启动期间忽略重复触发
        log("launch ${info.id} 开始 (java ${java.major} @ ${java.home})")
        scope.launch {
            _state.update { it.copy(busy = "启动游戏 ...", lines = emptyList(), exitCode = null, status = null, error = null) }
            val collector = launch {
                game.output.collect { line ->
                    _state.update { s -> s.copy(lines = (s.lines + line).takeLast(2000)) }
                }
            }
            runCatching {
                val idx = api.fetchAssetIndex(info)
                val plan = installer.buildPlan(info, idx, includeAssets = true)
                val missing = plan.files.filter { !Files.exists(it.dest) }
                if (missing.isNotEmpty()) {
                    val failed = dl.downloadAll(missing)
                    if (failed.isNotEmpty()) error("文件不完整: " + failed.first().message)
                }
                installer.extractNatives(plan)
                val username = "Player"
                val tokens = TokenContext(
                    classpath = "",
                    nativesDir = plan.nativesDir,
                    gameDir = plan.versionDir,
                    assetsRoot = LauncherLayout.assetsDir(dataDir),
                    assetsIndexName = info.assetsId,
                    versionName = info.id,
                    versionType = info.type,
                    username = username,
                    uuid = UUID.randomUUID().toString(),
                )
                val cmd = builder.build(plan, java, tokens)
                val logFile = GameLauncher.newLogFile(dataDir.resolve("logs"))
                saveLastVersion(info.id)
                val code = game.launch(cmd, logFile)
                log("launch ${info.id} 结束: exit=$code, log=$logFile")
                _state.update { s ->
                    val msg = if (s.stopped) "已停止游戏（日志: $logFile）"
                    else "进程结束，退出码 $code（日志: $logFile）"
                    s.copy(exitCode = code, status = msg, stopped = false, busy = null)
                }
            }.onFailure { e ->
                _state.update { it.copy(busy = null, error = "启动失败: ${e.message}") }
            }
            collector.cancel()
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    private fun readLastVersion(): String? =
        runCatching { Files.readString(dataDir.resolve("launcher.last")).trim() }.getOrNull()?.ifBlank { null }

    private fun saveLastVersion(id: String) {
        runCatching { Files.writeString(dataDir.resolve("launcher.last"), id) }
    }

    /** 终止正在运行的游戏进程 */
    fun killGame() {
        log("killGame 请求")
        _state.update { it.copy(stopped = true) }
        scope.launch {
            runCatching { game.kill() }
        }
    }

    fun close() {
        scope.cancel()
    }
}
