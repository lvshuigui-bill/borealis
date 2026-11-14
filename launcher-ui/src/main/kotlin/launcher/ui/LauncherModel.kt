package launcher.ui

import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import launcher.core.ArgumentEngine
import launcher.core.JavaVersions
import launcher.core.LauncherPaths
import launcher.core.ManifestVersion
import launcher.core.MojangApiClient
import launcher.core.TokenContext
import launcher.core.VersionInfo
import launcher.download.DownloadManager
import launcher.download.Sha1
import launcher.jre.JavaInstall
import launcher.jre.JreManager
import launcher.launch.GameFilesInstaller
import launcher.launch.GameLauncher
import launcher.launch.LaunchBuilder
import launcher.launch.LauncherLayout
import launcher.ui.design.fmtBytes
import launcher.ui.design.slugify
import launcher.ui.model.Account
import launcher.ui.model.AccountType
import launcher.ui.model.AppSettings
import launcher.ui.model.Busy
import launcher.ui.model.BusyKind
import launcher.ui.model.ConfigStore
import launcher.ui.model.ConsoleLine
import launcher.ui.model.ConsoleTab
import launcher.ui.model.ContentTab
import launcher.ui.model.CrashInfo
import launcher.ui.model.DetailTab
import launcher.ui.model.FabricSupport
import launcher.ui.model.Instance
import launcher.ui.model.Loader
import launcher.ui.model.LogLevel
import launcher.ui.model.ModEntry
import launcher.ui.model.ModScanner
import launcher.ui.model.ModrinthClient
import launcher.ui.model.Page
import launcher.ui.model.RunningInfo
import launcher.ui.model.State
import launcher.ui.model.StoreItem
import launcher.ui.model.StoreSort
import launcher.ui.model.StoreSource
import launcher.ui.model.TaskStatus
import launcher.ui.model.UiTask
import launcher.ui.model.VersionFilter
import launcher.ui.model.VersionMeta
import launcher.ui.model.WizardSource
import launcher.ui.model.WizardState
import org.json.JSONObject

/**
 * 界面状态与操作编排（UI 层只消费 StateFlow，不做阻塞 I/O）。
 *
 * v3 的七个页面共用同一个模型：
 * - 实例（创建/复制/重命名/删除/切换）持久化到 ui-state.json；
 * - 游戏文件下载、JRE 补装、启动/停止/崩溃诊断复用 core/download/jre/launch 模块；
 * - 模组管理直接扫描实例 mods 目录，安装/更新走 Modrinth 官方 API；
 * - 控制台、下载托盘、崩溃弹窗都是同一状态机的投影（S0–S7）。
 */
class LauncherModel(private val dataDir: Path = LauncherPaths.dataDir()) {

    private val api = MojangApiClient()
    private val jre = JreManager(dataDir)
    private val installer = GameFilesInstaller(dataDir)
    private var dl = DownloadManager(maxConcurrent = 12)
    private val game = GameLauncher()
    private val builder = LaunchBuilder(ArgumentEngine())
    private val configStore = ConfigStore(dataDir)
    private val modrinth = ModrinthClient()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var opJob: Job? = null

    private var pendingLaunch = false
    private var searchJob: Job? = null
    private var toastJob: Job? = null
    private var loadToken = 0
    private var loaderToken = 0
    private var storeSeq = 0
    private var stopRequested = false

    private val versionInfoCache = java.util.concurrent.ConcurrentHashMap<String, VersionInfo>()
    private val fabricCache = java.util.concurrent.ConcurrentHashMap<String, VersionInfo>()
    private val hashProjectCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String?, String?>>()

    init {
        log("UI 初始化 dataDir=$dataDir")
        scope.launch { bootstrap() }
    }

    // -----------------------------------------------------------------------
    // 初始化 / 配置
    // -----------------------------------------------------------------------

    private suspend fun bootstrap() {
        LauncherPaths.ensureAll(dataDir)
        val cfg = configStore.load()
        val accounts = cfg.accounts.ifEmpty {
            listOf(Account(name = "Steve", type = AccountType.OFFLINE, avatar = "steve"))
        }
        val active = cfg.activeAccountId?.takeIf { id -> accounts.any { it.id == id } } ?: accounts.first().id
        _state.update {
            it.copy(
                instances = cfg.instances,
                accounts = accounts,
                activeAccountId = active,
                settings = cfg.settings,
                selectedId = cfg.selectedId,
                manifestLoading = true,
            )
        }
        runCatching { loadManifest() }
            .onFailure { e ->
                log("版本清单拉取失败: ${e.message}")
                _state.update { it.copy(manifestLoading = false, error = "版本清单拉取失败: ${e.message}") }
            }

        scanInstalledVersions()
        if (_state.value.instances.isEmpty()) createBootstrapInstance()
        val first = _state.value.selectedId?.takeIf { id -> _state.value.instances.any { it.id == id } }
            ?: _state.value.instances.firstOrNull()?.id
        _state.update { it.copy(selectedId = first, manifestLoading = false) }
        persist()

        first?.let { id -> _state.value.instances.firstOrNull { it.id == id }?.let { loadInstance(it) } }
        loadJavaList()
        loadVersionMetas()
        refreshStore(initial = true)
        log("初始化完成: instances=${_state.value.instances.size}, selected=${_state.value.selected?.name}")
    }

    private suspend fun loadManifest() {
        _state.update { it.copy(manifestLoading = true) }
        val all = api.fetchManifest()
        _state.update { it.copy(manifest = all, manifestLoading = false) }
    }

    private fun scanInstalledVersions() {
        val versions = runCatching {
            Files.list(dataDir.resolve("versions")).use { stream ->
                stream.filter { Files.isDirectory(it) }
                    .map { it.fileName.toString() }
                    .filter { id -> Files.exists(LauncherLayout.versionJar(dataDir, id)) }
                    .toList()
                    .toSet()
            }
        }.getOrDefault(emptySet())
        _state.update { it.copy(installedVersions = versions) }
    }

    private fun createBootstrapInstance() {
        val manifest = _state.value.manifest
        val installed = _state.value.installedVersions
        // 默认实例优先使用已安装的最新正式版，避免首次打开时所有页面都是“未下载”。
        val latestInstalled = manifest
            .filter { it.type == "release" && it.id in installed }
            .maxByOrNull { it.releaseTime }
            ?.id
        val latest = latestInstalled
            ?: manifest.firstOrNull { it.type == "release" }?.id
            ?: manifest.firstOrNull()?.id
            ?: readLastVersion()
            ?: "1.21.11"
        val id = UUID.randomUUID().toString()
        val inst = Instance(
            id = id,
            name = "生存主实例",
            versionId = latest,
            icon = "grass",
            memoryMb = _state.value.settings.defaultMemoryMb,
            dir = dataDir.resolve("instances").resolve("survival-${id.take(6)}").toString(),
        )
        runCatching { Files.createDirectories(inst.gameDir) }
        _state.update { it.copy(instances = listOf(inst), selectedId = inst.id) }
        log("创建默认实例 ${inst.name} (${inst.versionId})")
    }

    private var persistJob: Job? = null

    private fun persist() {
        val s = _state.value
        val cfg = ConfigStore.Config(
            instances = s.instances,
            accounts = s.accounts,
            activeAccountId = s.activeAccountId,
            selectedId = s.selectedId,
            settings = s.settings,
        )
        // 串行写盘：后到的快照必须等先到的写完才落盘。并发写会让磁盘顺序 = 完成顺序而非快照顺序，
        // 旧快照后写就会把新变更"盖回"（删了实例 B 的配置条目又被含 B 的旧快照复活）。
        val prev = persistJob
        persistJob = scope.launch(Dispatchers.IO) {
            prev?.join()
            runCatching { configStore.save(cfg) }
        }
    }

    private fun updateInstance(instance: Instance) {
        _state.update { s -> s.copy(instances = s.instances.map { if (it.id == instance.id) instance else it }) }
        persist()
    }

    // -----------------------------------------------------------------------
    // 日志 / 控制台
    // -----------------------------------------------------------------------

    private fun log(msg: String) {
        println("[model] ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS"))} $msg")
        System.out.flush()
    }

    private fun appendLog(level: String, stream: ConsoleTab, text: String) {
        val line = ConsoleLine(
            time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")),
            level = level,
            stream = stream,
            text = text,
        )
        _state.update { it.copy(lines = (it.lines + line).takeLast(3000)) }
    }

    private fun appendGameLine(tagged: String) {
        val stream = if (tagged.startsWith("[ERR]")) ConsoleTab.STDERR else ConsoleTab.STDOUT
        val text = tagged.removePrefix("[OUT] ").removePrefix("[ERR] ")
        val level = when {
            text.contains("ERROR", true) || text.contains("Exception", true) || text.startsWith("Caused by", true) -> "ERROR"
            text.contains("WARN", true) -> "WARN"
            else -> "INFO"
        }
        appendLog(level, stream, text)
    }

    fun setConsoleExpanded(expanded: Boolean) {
        _state.update { it.copy(consoleExpanded = expanded) }
    }

    fun toggleTray() = _state.update { it.copy(trayOpen = !it.trayOpen) }
    fun setTrayOpen(open: Boolean) = _state.update { it.copy(trayOpen = open) }

    fun clearTasks() {
        _state.update { it.copy(tasks = emptyList(), trayOpen = false) }
        toast("已清除下载记录")
    }

    fun toggleConsole() {
        _state.update { it.copy(consoleExpanded = !it.consoleExpanded) }
    }

    fun setConsoleTab(tab: ConsoleTab) = _state.update { it.copy(consoleTab = tab) }
    fun setConsoleLevel(level: LogLevel) = _state.update { it.copy(consoleLevel = level) }
    fun setConsoleAutoScroll(value: Boolean) = _state.update { it.copy(consoleAutoScroll = value) }

    fun clearConsole() {
        _state.update { it.copy(lines = emptyList()) }
    }

    fun copyConsole() {
        val s = _state.value
        val text = s.lines.filter { it.stream == s.consoleTab }.joinToString("\n") { "[${it.time}] ${it.level} ${it.text}" }
        clipboard(text)
        toast("控制台内容已复制")
    }

    fun exportConsole() {
        val s = _state.value
        val text = s.lines.joinToString("\n") { "[${it.time}] ${it.level} ${it.text}" }
        scope.launch(Dispatchers.IO) {
            runCatching {
                val file = dataDir.resolve("logs").resolve(
                    "ui-console-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))}.log",
                )
                Files.createDirectories(file.parent)
                Files.writeString(file, text)
                withContext(Dispatchers.Main) { toast("控制台已导出：${file.fileName}") }
            }.onFailure { e -> withContext(Dispatchers.Main) { toast("导出失败：${e.message}") } }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _state.update { it.copy(toast = null) }
    }

    fun toast(message: String) {
        _state.update { it.copy(toast = message) }
        toastJob?.cancel()
        toastJob = scope.launch {
            delay(3400)
            _state.update { if (it.toast == message) it.copy(toast = null) else it }
        }
    }

    fun copyText(text: String) {
        clipboard(text)
        toast("已复制到剪贴板")
    }

    private fun clipboard(text: String) {
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        }
    }

    // -----------------------------------------------------------------------
    // 页面 / 实例选择
    // -----------------------------------------------------------------------

    fun openPage(page: Page) {
        _state.update {
            it.copy(
                page = page,
                accountMenuOpen = false,
                instanceMenuOpen = false,
                playMenuOpen = false,
            )
        }
        when (page) {
            Page.SETTINGS -> loadJavaList()
            Page.STORE -> if (_state.value.store.items.isEmpty()) refreshStore()
            Page.WIZARD -> openWizard()
            Page.DETAIL -> if (_state.value.selected == null) {
                _state.update { it.copy(page = Page.INSTANCES) }
            }
            else -> Unit
        }
    }

    fun openInstance(id: String, tab: DetailTab = DetailTab.MODS) {
        val inst = _state.value.instances.firstOrNull { it.id == id } ?: return
        _state.update {
            it.copy(
                page = Page.DETAIL,
                detailTab = tab,
                selectedId = id,
                consoleExpanded = false,
                accountMenuOpen = false,
                instanceMenuOpen = false,
                playMenuOpen = false,
            )
        }
        persist()
        loadInstance(inst)
        if (tab == DetailTab.VERSIONS) loadVersionMetas()
        if (tab == DetailTab.MODS) scanMods()
    }

    fun backToInstances() {
        _state.update { it.copy(page = Page.INSTANCES) }
    }

    fun selectDetailTab(tab: DetailTab) {
        _state.update { it.copy(detailTab = tab) }
        when (tab) {
            DetailTab.MODS -> scanMods()
            DetailTab.VERSIONS -> {
                loadVersionMetas()
                val inst = _state.value.selected
                if (inst?.loader == Loader.FABRIC) loadLoaderVersions(inst.versionId)
            }
            else -> Unit
        }
    }

    fun selectInstance(id: String) {
        val inst = _state.value.instances.firstOrNull { it.id == id } ?: return
        _state.update {
            it.copy(
                selectedId = id,
                instanceMenuOpen = false,
                crash = null,
                error = null,
            )
        }
        persist()
        loadInstance(inst)
    }

    private fun loadInstance(instance: Instance) {
        val token = ++loadToken
        scope.launch {
            _state.update {
                it.copy(
                    info = null,
                    requiredJava = null,
                    javaInstall = null,
                    installed = false,
                    mods = emptyList(),
                    modsLoading = true,
                    error = null,
                )
            }
            runCatching {
                val info = versionInfoFor(instance)
                val idx = runCatching { api.fetchAssetIndex(info) }.getOrNull()
                val required = instance.javaMajor
                    ?: info.javaMajorVersion
                    ?: JavaVersions.fallbackMajorFor(instance.versionId)
                val java = jre.findJava(required)
                val ready = isInstalled(instance, info)
                val mods = withContext(Dispatchers.IO) { ModScanner.scan(instance.gameDir.resolve("mods")) }
                val size = withContext(Dispatchers.IO) { dirSize(instance.gameDir) }
                val worlds = withContext(Dispatchers.IO) { countWorlds(instance.gameDir.resolve("saves")) }
                if (token != loadToken) return@launch
                _state.update { s ->
                    s.copy(
                        info = info,
                        requiredJava = required,
                        javaInstall = java,
                        installed = ready,
                        assetCount = idx?.objects?.size ?: 0,
                        mods = mods,
                        modsLoading = false,
                        instanceSizes = s.instanceSizes + (instance.id to size),
                        worldCounts = s.worldCounts + (instance.id to worlds),
                        status = if (ready) "文件已就绪" else "文件未下载",
                    )
                }
                log("加载实例 ${instance.name}: ${instance.versionId} java=$required matched=${java?.major} installed=$ready mods=${mods.size}")
                if (mods.isNotEmpty()) identifyMods(instance, mods)
            }.onFailure { e ->
                if (token != loadToken) return@launch
                log("加载实例失败: ${e.message}")
                // 网络不可用时退回本地事实：已下载的文件、Java、模组不该被显示成“未就绪”。
                val mods = runCatching { withContext(Dispatchers.IO) { ModScanner.scan(instance.gameDir.resolve("mods")) } }.getOrDefault(emptyList())
                val size = runCatching { withContext(Dispatchers.IO) { dirSize(instance.gameDir) } }.getOrDefault(0L)
                val worlds = runCatching { withContext(Dispatchers.IO) { countWorlds(instance.gameDir.resolve("saves")) } }.getOrDefault(0)
                val required = instance.javaMajor ?: JavaVersions.fallbackMajorFor(instance.versionId)
                val java = runCatching { jre.findJava(required) }.getOrNull()
                val jarReady = runCatching { Files.exists(LauncherLayout.versionJar(dataDir, instance.versionId)) }.getOrDefault(false)
                _state.update { s ->
                    s.copy(
                        requiredJava = required,
                        javaInstall = java,
                        installed = jarReady,
                        mods = mods,
                        modsLoading = false,
                        instanceSizes = s.instanceSizes + (instance.id to size),
                        worldCounts = s.worldCounts + (instance.id to worlds),
                        status = if (jarReady) "文件已就绪（离线校验）" else "文件未下载",
                    )
                }
                runCatching { if (mods.isNotEmpty()) identifyMods(instance, mods) }
                toast("版本信息获取失败，已显示本地状态")
            }
        }
    }

    fun refreshInstance() {
        _state.value.selected?.let { loadInstance(it) }
    }

    private suspend fun versionInfoFor(instance: Instance): VersionInfo {
        val manifest = _state.value.manifest.ifEmpty {
            val all = api.fetchManifest()
            _state.update { it.copy(manifest = all) }
            all
        }
        val vanilla = versionInfoCache[instance.versionId] ?: run {
            val mv = manifest.firstOrNull { it.id == instance.versionId }
                ?: error("版本清单中找不到 ${instance.versionId}")
            api.fetchVersionInfo(mv).also { versionInfoCache[instance.versionId] = it }
        }
        if (instance.loader == Loader.FABRIC) {
            val lv = instance.loaderVersion
                ?: FabricSupport.loaderVersions(instance.versionId).firstOrNull()
                ?: error("Fabric 没有适用于 ${instance.versionId} 的加载器")
            val key = "${instance.versionId}@$lv"
            return fabricCache[key] ?: FabricSupport.merge(
                vanilla,
                FabricSupport.profile(instance.versionId, lv),
            ).also { fabricCache[key] = it }
        }
        if (instance.loader != Loader.VANILLA) {
            log("加载器 ${instance.loader.label} 尚未支持，按原版处理")
        }
        return vanilla
    }

    private fun isInstalled(instance: Instance, info: VersionInfo): Boolean =
        Files.exists(LauncherLayout.versionJar(dataDir, info.id))

    private fun requiredJavaFor(instance: Instance, info: VersionInfo): Int =
        instance.javaMajor ?: info.javaMajorVersion ?: JavaVersions.fallbackMajorFor(instance.versionId)

    // -----------------------------------------------------------------------
    // 启动状态机 / 下载 / JRE
    // -----------------------------------------------------------------------

    fun launch() {
        val s = _state.value
        if (s.activeAccount == null) {
            _state.update { it.copy(accountMenuOpen = true) }
            toast("请先添加或选择一个账号")
            return
        }
        if (s.running != null) {
            toast("游戏已在运行")
            return
        }
        if (opJob?.isActive == true) {
            // 文件刚就绪时按钮已可用，但收尾（重扫模组/落盘）可能还在跑。
            // 直接丢弃这次点击会让人以为“点了没反应”，改为排队等当前任务结束再启动。
            if (!pendingLaunch) {
                pendingLaunch = true
                log("启动已排队：当前任务仍在收尾")
                toast("正在收尾，完成后自动启动")
                val running = opJob
                scope.launch {
                    runCatching { running?.join() }
                    pendingLaunch = false
                    launch()
                }
            }
            return
        }
        pendingLaunch = false
        var instance = s.selected
        if (instance == null) {
            if (s.instances.isEmpty()) {
                createBootstrapInstance()
                instance = _state.value.selected
            } else {
                instance = s.instances.first()
                _state.update { it.copy(selectedId = instance.id) }
            }
        }
        if (instance == null) {
            toast("请先创建实例")
            return
        }
        val target = instance
        _state.update { it.copy(crash = null, error = null, status = null, exitCode = null, playMenuOpen = false) }
        opJob = scope.launch {
            try {
                launchFlow(target)
            } catch (e: CancellationException) {
                _state.update { it.copy(busy = null, progress = null) }
                throw e
            } catch (e: Exception) {
                log("启动失败: ${e.message}")
                _state.update { it.copy(busy = null, progress = null, error = "启动失败: ${e.message}") }
                toast("启动失败：${e.message}")
            }
        }
    }

    private suspend fun launchFlow(instance: Instance) {
        stopRequested = false
        _state.update { it.copy(crash = null, error = null, exitCode = null) }
        val info = versionInfoFor(instance)
        if (!isInstalled(instance, info)) {
            appendLog("INFO", ConsoleTab.STDOUT, "[launcher] 游戏文件未就绪，先下载 ${info.id}")
            ensureGameFiles(instance)
        }
        val required = requiredJavaFor(instance, info)
        var java = jre.findJava(required)
        if (java == null) java = ensureJava(required)
        doLaunch(instance, info, java)
    }

    private suspend fun ensureGameFiles(instance: Instance, switchFrom: String? = null) {
        val info = versionInfoFor(instance)
        val idx = api.fetchAssetIndex(info)
        val plan = installer.buildPlan(info, idx, includeAssets = true)
        listOf("mods", "saves", "resourcepacks", "shaderpacks", "logs").forEach {
            runCatching { Files.createDirectories(instance.gameDir.resolve(it)) }
        }
        runCatching { Files.createDirectories(instance.gameDir) }
        val taskId = "game-${instance.id}"
        val kind = if (switchFrom != null) BusyKind.VERSION_SWITCH else BusyKind.GAME_DOWNLOAD
        val label = if (switchFrom != null) "切换版本 $switchFrom → ${info.id}" else "下载游戏文件 ${info.id}"
        _state.update {
            it.copy(
                busy = Busy(kind, label, 0f),
                progress = null,
                installed = false,
                error = null,
                tasks = it.tasks.filterNot { t -> t.id == taskId } + UiTask(
                    id = taskId,
                    title = "${info.id} · 游戏文件",
                    subtitle = "准备下载 ${plan.files.size} 个文件",
                    progress = 0f,
                ),
            )
        }
        log("ensureGameFiles ${info.id}: ${plan.files.size} 个文件, assets=${plan.assetsCount}")
        val progressJob = scope.launch {
            dl.progress.collect { p ->
                val pct = when {
                    p.bytesTotal > 0 -> (p.bytesDone.toFloat() / p.bytesTotal).coerceIn(0f, 1f)
                    p.total > 0 -> p.finished.toFloat() / p.total
                    else -> 0f
                }
                _state.update { s ->
                    s.copy(
                        progress = p,
                        busy = s.busy?.copy(percent = pct),
                        tasks = s.tasks.map { t ->
                            if (t.id == taskId) t.copy(
                                progress = pct,
                                subtitle = "${p.finished}/${p.total} 文件 · ${fmtBytes(p.bytesDone)} / ${fmtBytes(p.bytesTotal)}" +
                                    if (p.failed > 0) " · 失败 ${p.failed}" else "",
                            ) else t
                        },
                    )
                }
            }
        }
        try {
            val failed = dl.downloadAll(plan.files)
            if (failed.isNotEmpty()) error("${failed.size} 个文件失败：${failed.first().message}")
            _state.update { s ->
                s.copy(
                    busy = Busy(BusyKind.GAME_VERIFY, "校验文件与展开 natives…", 1f),
                    tasks = s.tasks.map {
                        if (it.id == taskId) it.copy(status = TaskStatus.VERIFYING, progress = 1f, subtitle = "SHA-1 校验通过 · 展开 natives…") else it
                    },
                )
            }
            installer.extractNatives(plan)
            if (instance.loader == Loader.FABRIC && instance.fabricApi) {
                runCatching { ensureFabricApi(instance) }
                    .onFailure { log("Fabric API 安装失败（可稍后从下载中心安装）: ${it.message}") }
            }
            _state.update { s ->
                s.copy(
                    busy = null,
                    progress = null,
                    installed = true,
                    installedVersions = s.installedVersions + info.id,
                    status = "文件下载与 SHA-1 校验完成",
                )
            }
            completeTask(taskId, "文件就绪")
            appendLog("INFO", ConsoleTab.STDOUT, "[launcher] ${info.id} 文件下载与 SHA-1 校验完成")
            log("ensureGameFiles ${info.id} 完成")
        } catch (e: CancellationException) {
            _state.update { s ->
                s.copy(
                    busy = null,
                    progress = null,
                    tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.CANCELED, subtitle = "已取消") else it },
                )
            }
            toast("已取消下载")
            throw e
        } catch (e: Exception) {
            _state.update { s ->
                s.copy(
                    busy = null,
                    progress = null,
                    error = "下载失败: ${e.message}",
                    tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it },
                )
            }
            log("ensureGameFiles 失败: ${e.message}")
            throw e
        } finally {
            progressJob.cancel()
        }
    }

    private suspend fun ensureJava(required: Int): JavaInstall {
        val taskId = "java-$required"
        _state.update { s ->
            s.copy(
                busy = Busy(BusyKind.JAVA, "准备 Java $required（Temurin）…", null),
                error = null,
                tasks = s.tasks.filterNot { it.id == taskId } + UiTask(
                    id = taskId,
                    title = "Java $required · Temurin JRE",
                    subtitle = "检测本地 JRE 池与系统 Java…",
                    progress = null,
                ),
            )
        }
        try {
            val java = jre.ensureJava(required) { line -> appendLog("INFO", ConsoleTab.STDOUT, line) }
            _state.update { s -> s.copy(javaInstall = java, busy = null, status = "Java $required 就绪") }
            completeTask(taskId, "已就绪")
            appendLog("INFO", ConsoleTab.STDOUT, "[launcher] Java $required 就绪：${java.home}")
            loadJavaList()
            return java
        } catch (e: Exception) {
            _state.update { s ->
                s.copy(
                    busy = null,
                    error = "Java $required 准备失败: ${e.message}",
                    tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it },
                )
            }
            throw e
        }
    }

    private suspend fun doLaunch(instance: Instance, info: VersionInfo, java: JavaInstall) {
        val idx = api.fetchAssetIndex(info)
        val plan = installer.buildPlan(info, idx, includeAssets = true)
        Files.createDirectories(instance.gameDir)
        val launchPlan = plan.copy(versionDir = instance.gameDir, nativesDir = plan.nativesDir)
        val account = _state.value.activeAccount ?: error("未登录")
        val tokens = TokenContext(
            classpath = "",
            nativesDir = plan.nativesDir,
            gameDir = instance.gameDir,
            assetsRoot = LauncherLayout.assetsDir(dataDir),
            assetsIndexName = info.assetsId,
            versionName = info.id,
            versionType = info.type,
            username = account.name,
            uuid = account.uuid,
        )
        val cmd = builder.build(
            plan = launchPlan,
            java = java,
            tokens = tokens,
            useJavaw = true,
            maxMemoryMb = instance.memoryMb,
            extraJvmArgs = splitArgs(instance.jvmArgs),
        )
        val logFile = GameLauncher.newLogFile(dataDir.resolve("logs"))
        saveLastVersion(instance.versionId)
        val started = System.currentTimeMillis()
        stopRequested = false
        _state.update {
            it.copy(
                busy = Busy(BusyKind.LAUNCH, "启动游戏…", null, cancelable = false),
                running = RunningInfo(instance.id, null, started, logFile),
                status = "正在启动 ${instance.name}…",
                consoleExpanded = it.consoleExpanded,
            )
        }
        updateInstance(instance.copy(lastPlayed = started))
        appendLog("INFO", ConsoleTab.STDOUT, "[launcher] 启动 ${instance.name} · ${instance.versionId} · ${instance.loader.label} · Java ${java.major}")
        appendLog("INFO", ConsoleTab.STDOUT, "[launcher] 日志文件：$logFile")
        val pidJob = scope.launch {
            delay(500)
            val pid = game.currentPid
            if (pid != null) _state.update { s -> s.running?.let { r -> s.copy(running = r.copy(pid = pid)) } ?: s }
        }
        // game.launch 理论上只返回退出码；若它抛异常，状态收尾也不能跳过——
        // 否则 running/exitCode/status 永久悬空，启动栏卡在"正在停止游戏…"，只能重启应用。
        var code: Int? = null
        var launchError: Exception? = null
        try {
            code = game.launch(cmd, logFile) { line -> appendGameLine(line) }
        } catch (e: Exception) {
            launchError = e
            log("game.launch 异常（收尾状态）: ${e.message}")
        } finally {
            pidJob.cancel()
        }
        val elapsed = (System.currentTimeMillis() - started) / 1000
        val stopped = stopRequested
        val hardFailed = !stopped && launchError != null
        val crashLines = _state.value.lines
            .filter { it.level == "ERROR" || it.stream == ConsoleTab.STDERR }
            .takeLast(14)
            .ifEmpty { _state.value.lines.takeLast(10) }
        _state.update { s ->
            s.copy(
                busy = null,
                running = null,
                exitCode = code,
                status = when {
                    stopped -> "已停止游戏（日志：${logFile.fileName}）"
                    hardFailed -> "启动异常结束：${launchError!!.message}"
                    else -> "进程结束，退出码 $code"
                },
                crash = if (!stopped && (hardFailed || code != 0)) CrashInfo(
                    instanceId = instance.id,
                    exitCode = code ?: -1, // 退出码未能回收（launch 异常）时以 -1 占位
                    logFile = logFile,
                    lines = crashLines,
                ) else null,
            )
        }
        updateInstance(
            instance.copy(
                playSeconds = instance.playSeconds + elapsed,
                lastPlayed = System.currentTimeMillis(),
            ),
        )
        appendLog(
            if (code == 0 || stopped) "INFO" else "ERROR",
            if (code == 0 || stopped) ConsoleTab.STDOUT else ConsoleTab.STDERR,
            "[launcher] 进程退出，退出码 $code" +
                (if (stopped) "（用户停止）" else if (hardFailed) "（启动异常：${launchError!!.message}）" else ""),
        )
        log("launch ${instance.name} 结束 exit=$code stopped=$stopped log=$logFile")
    }

    fun stopGame() {
        if (_state.value.running == null) return
        stopRequested = true
        _state.update { it.copy(status = "正在停止游戏…") }
        log("stopGame 请求")
        game.kill()
    }

    fun cancelOperation() {
        if (opJob?.isActive != true) return
        log("取消当前操作")
        opJob?.cancel()
        _state.update { s ->
            s.copy(
                busy = null,
                progress = null,
                tasks = s.tasks.map { if (it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING) it.copy(status = TaskStatus.CANCELED, subtitle = "已取消") else it },
            )
        }
        toast("已取消当前任务")
    }

    fun install() {
        val instance = _state.value.selected ?: run {
            toast("请先创建实例")
            return
        }
        if (opJob?.isActive == true) return
        opJob = scope.launch {
            try {
                ensureGameFiles(instance)
            } catch (_: CancellationException) {
            } catch (e: Exception) {
                toast("下载失败：${e.message}")
            }
        }
    }

    fun reverify() = install()

    fun dismissError() = _state.update { it.copy(error = null) }

    fun dismissCrash() = _state.update { it.copy(crash = null) }

    fun retryLaunch() {
        _state.update { it.copy(crash = null, error = null) }
        launch()
    }

    fun viewConsoleFromCrash() {
        _state.update { it.copy(crash = null, consoleExpanded = true) }
    }

    fun exportCrashZip() {
        val crash = _state.value.crash ?: return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val out = dataDir.resolve("logs").resolve(
                    "crash-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))}.zip",
                )
                Files.createDirectories(out.parent)
                ZipOutputStream(Files.newOutputStream(out)).use { zos ->
                    if (Files.exists(crash.logFile)) {
                        zos.putNextEntry(ZipEntry(crash.logFile.fileName.toString()))
                        Files.copy(crash.logFile, zos)
                        zos.closeEntry()
                    }
                    zos.putNextEntry(ZipEntry("console.txt"))
                    zos.write(crash.lines.joinToString("\n") { "[${it.time}] ${it.level} ${it.text}" }.toByteArray())
                    zos.closeEntry()
                    zos.putNextEntry(ZipEntry("crash.txt"))
                    zos.write("exit code: ${crash.exitCode}\nlog: ${crash.logFile}\n".toByteArray())
                    zos.closeEntry()
                }
                withContext(Dispatchers.Main) {
                    toast("崩溃日志已导出：${out.fileName}")
                    openPath(out.parent)
                }
            }.onFailure { e -> withContext(Dispatchers.Main) { toast("导出失败：${e.message}") } }
        }
    }

    fun openLogFolder() {
        openPath(dataDir.resolve("logs"))
    }

    // -----------------------------------------------------------------------
    // 实例操作
    // -----------------------------------------------------------------------

    fun openInstanceFolder(instance: Instance? = null) {
        val inst = instance ?: _state.value.selected ?: return
        openPath(inst.gameDir)
    }

    fun openDataFolder() = openPath(dataDir)

    fun requestRename(instance: Instance) {
        _state.update { it.copy(renameInstance = instance, editName = instance.name) }
    }

    fun setEditName(value: String) = _state.update { it.copy(editName = value) }
    fun closeRename() = _state.update { it.copy(renameInstance = null) }

    fun confirmRename() {
        val inst = _state.value.renameInstance ?: return
        val name = _state.value.editName.trim()
        if (name.isEmpty()) {
            toast("名称不能为空")
            return
        }
        updateInstance(inst.copy(name = name))
        _state.update { it.copy(renameInstance = null) }
        toast("已重命名为 $name")
    }

    fun requestDelete(instance: Instance) = _state.update { it.copy(confirmDeleteInstance = instance) }
    fun closeDelete() = _state.update { it.copy(confirmDeleteInstance = null) }

    fun confirmDelete() {
        val inst = _state.value.confirmDeleteInstance ?: return
        _state.update { s ->
            val rest = s.instances.filterNot { it.id == inst.id }
            val next = if (s.selectedId == inst.id) rest.firstOrNull()?.id else s.selectedId
            s.copy(instances = rest, selectedId = next, confirmDeleteInstance = null, page = Page.INSTANCES)
        }
        persist()
        scope.launch(Dispatchers.IO) {
            runCatching { if (Files.exists(inst.gameDir)) launcher.core.PathUtils.deleteDirRecursive(inst.gameDir) }
        }
        toast("已删除实例 ${inst.name}")
        _state.value.selected?.let { loadInstance(it) }
    }

    fun duplicateInstance(instance: Instance) {
        val newId = UUID.randomUUID().toString()
        val newDir = dataDir.resolve("instances").resolve("${slugify(instance.name, "instance")}-${newId.take(6)}")
        scope.launch(Dispatchers.IO) {
            runCatching { copyDir(instance.gameDir, newDir) }
            withContext(Dispatchers.Main) {
                val copy = instance.copy(
                    id = newId,
                    name = "${instance.name} 副本",
                    dir = newDir.toString(),
                    created = System.currentTimeMillis(),
                    lastPlayed = null,
                    playSeconds = 0,
                )
                _state.update { s -> s.copy(instances = s.instances + copy) }
                persist()
                toast("已复制实例：${copy.name}")
            }
        }
    }

    fun updateInstanceSettings(
        memoryMb: Int? = null,
        jvmArgs: String? = null,
        javaMajor: Int? = null,
        clearJava: Boolean = false,
        notes: String? = null,
    ) {
        val inst = _state.value.selected ?: return
        val updated = inst.copy(
            memoryMb = memoryMb ?: inst.memoryMb,
            jvmArgs = jvmArgs ?: inst.jvmArgs,
            javaMajor = if (clearJava) null else (javaMajor ?: inst.javaMajor),
            notes = notes ?: inst.notes,
        )
        updateInstance(updated)
        if (clearJava) _state.update { it.copy(javaInstall = null) }
        refreshInstance()
        if (memoryMb != null) toast("内存已设为 ${memoryMb} MB")
    }

    fun setNotes(notes: String) {
        val inst = _state.value.selected ?: return
        updateInstance(inst.copy(notes = notes))
    }

    fun setLoader(loader: Loader) {
        val inst = _state.value.selected ?: return
        if (!loader.supported) {
            toast("${loader.label} 加载器将在后续版本支持")
            return
        }
        if (inst.loader == loader) return
        val updated = inst.copy(loader = loader, loaderVersion = if (loader == Loader.FABRIC) null else null)
        updateInstance(updated)
        if (loader == Loader.FABRIC) {
            loadLoaderVersions(inst.versionId)
            scope.launch {
                val lv = fabricLoaderVersions(inst.versionId).firstOrNull()
                if (lv != null) {
                    updateInstance(updated.copy(loaderVersion = lv))
                    _state.update { it.copy(loaderVersions = _state.value.loaderVersions.ifEmpty { listOf(lv) }) }
                    loadInstance(_state.value.instances.first { it.id == inst.id })
                } else {
                    toast("该版本没有可用的 Fabric 加载器")
                }
            }
        } else {
            loadInstance(updated)
        }
    }

    fun setLoaderVersion(version: String) {
        val inst = _state.value.selected ?: return
        updateInstance(inst.copy(loaderVersion = version))
        loadInstance(_state.value.instances.first { it.id == inst.id })
    }

    fun setFabricApi(enabled: Boolean) {
        val inst = _state.value.selected ?: return
        updateInstance(inst.copy(fabricApi = enabled))
    }

    fun setInstanceJava(major: Int?) {
        val inst = _state.value.selected ?: return
        updateInstance(inst.copy(javaMajor = major))
        refreshInstance()
    }

    fun switchVersion(versionId: String) {
        val inst = _state.value.selected ?: return
        if (inst.versionId == versionId) return
        val old = inst
        val updated = inst.copy(versionId = versionId, loaderVersion = if (inst.loader == Loader.FABRIC) null else inst.loaderVersion)
        updateInstance(updated)
        if (updated.loader == Loader.FABRIC) {
            scope.launch {
                val lv = FabricSupport.loaderVersions(versionId).firstOrNull()
                if (lv != null) {
                    updateInstance(updated.copy(loaderVersion = lv))
                }
            }
        }
        _state.update { it.copy(busy = null, error = null) }
        scope.launch { loadInstance(_state.value.instances.first { it.id == inst.id }) }
        if (Files.exists(LauncherLayout.versionJar(dataDir, versionId))) {
            toast("已切换到 $versionId")
        } else {
            toast("已选择 $versionId，点击启动或下载并切换以安装文件")
        }
        if (updated.versionId == old.versionId) return
    }

    fun downloadAndSwitch(versionId: String) {
        val inst = _state.value.selected ?: return
        if (opJob?.isActive == true) {
            toast("正在执行其他任务")
            return
        }
        val old = inst
        val updated = inst.copy(
            versionId = versionId,
            loaderVersion = if (inst.loader == Loader.FABRIC) null else inst.loaderVersion,
        )
        updateInstance(updated)
        _state.update { it.copy(page = Page.DETAIL, detailTab = DetailTab.VERSIONS) }
        opJob = scope.launch {
            try {
                if (updated.loader == Loader.FABRIC && updated.loaderVersion == null) {
                    val lv = FabricSupport.loaderVersions(versionId).firstOrNull()
                        ?: error("该版本没有可用的 Fabric 加载器")
                    updateInstance(updated.copy(loaderVersion = lv))
                }
                val current = _state.value.instances.first { it.id == inst.id }
                ensureGameFiles(current, switchFrom = old.versionId)
                loadInstance(current)
                toast("已切换到 $versionId")
            } catch (e: CancellationException) {
                updateInstance(old)
                loadInstance(old)
            } catch (e: Exception) {
                updateInstance(old)
                loadInstance(old)
                toast("切换失败：${e.message}")
            }
        }
    }

    // -----------------------------------------------------------------------
    // 版本列表
    // -----------------------------------------------------------------------

    fun setVersionFilter(filter: VersionFilter) {
        _state.update { it.copy(versionFilter = filter) }
        loadVersionMetas(filter)
    }

    fun setVersionQuery(query: String) = _state.update { it.copy(versionQuery = query) }

    fun loadVersionMetas(filter: VersionFilter = _state.value.versionFilter) {
        val manifest = _state.value.manifest
        if (manifest.isEmpty()) return
        val wanted = manifest.filter { it.type == filter.type }.take(18)
        val missing = wanted.filter { it.id !in _state.value.versionMeta }
        if (missing.isEmpty()) return
        _state.update { it.copy(versionsLoading = true) }
        scope.launch {
            val sem = Semaphore(4)
            val metas = coroutineScope {
                missing.map { mv ->
                    async {
                        sem.withPermit {
                            runCatching {
                                val info = versionInfoCache[mv.id] ?: api.fetchVersionInfo(mv).also { versionInfoCache[mv.id] = it }
                                mv.id to VersionMeta(
                                    javaMajor = info.javaMajorVersion ?: JavaVersions.fallbackMajorFor(mv.id),
                                    clientSize = info.client?.size ?: 0L,
                                    releaseTime = mv.releaseTime,
                                )
                            }.getOrNull()
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            _state.update { s ->
                s.copy(
                    versionMeta = s.versionMeta + metas.toMap(),
                    versionsLoading = false,
                )
            }
        }
    }

    /** 取 Fabric 加载器版本列表（meta.fabricmc.net）：20s 超时，空响应自动重试一次。
     *  偶发空/超时若不重试：向导版本列表为空、finishWizard 会误把 Fabric 实例回退成原版。 */
    private suspend fun fabricLoaderVersions(gameVersion: String): List<String> {
        // 该接口在弱网下会偶发超时/空响应：最多三次，间隔退避，避免把“网络抖动”误判成“无加载器”。
        repeat(3) { attempt ->
            val list = runCatching { withTimeoutOrNull(20_000) { FabricSupport.loaderVersions(gameVersion) } }.getOrNull().orEmpty()
            if (list.isNotEmpty()) return list
            if (attempt < 2) delay(600L * (attempt + 1))
        }
        return emptyList()
    }

    fun loadLoaderVersions(gameVersion: String) {
        val token = ++loaderToken
        scope.launch {
            val versions = fabricLoaderVersions(gameVersion)
            if (token != loaderToken) return@launch
            _state.update { s ->
                val w = s.wizard
                val auto = if (s.page == Page.WIZARD && w.loader == Loader.FABRIC && w.loaderVersion.isNullOrBlank()) {
                    w.copy(loaderVersion = versions.firstOrNull())
                } else w
                s.copy(loaderVersions = versions, wizard = auto)
            }
        }
    }

    // -----------------------------------------------------------------------
    // 模组
    // -----------------------------------------------------------------------

    fun scanMods(identify: Boolean = true) {
        val inst = _state.value.selected ?: return
        _state.update { it.copy(modsLoading = true) }
        scope.launch {
            val mods = withContext(Dispatchers.IO) { ModScanner.scan(inst.gameDir.resolve("mods")) }
            _state.update { s -> s.copy(mods = mods, modsLoading = false, modsSelection = s.modsSelection.filter { f -> mods.any { it.fileName == f } }.toSet()) }
            if (identify && mods.isNotEmpty()) identifyMods(inst, mods)
        }
    }

    private fun identifyMods(instance: Instance, mods: List<ModEntry>) {
        scope.launch(Dispatchers.IO) {
            val sem = Semaphore(3)
            val results = coroutineScope {
                mods.map { mod ->
                    async {
                        sem.withPermit {
                            runCatching {
                                val file = instance.gameDir.resolve("mods").resolve(mod.fileName)
                                val sha = Sha1.of(file)
                                val cached = hashProjectCache[sha]
                                val pair = cached ?: run {
                                    val v = modrinth.versionByHash(sha)
                                    (v?.projectId to v?.versionNumber).also { hashProjectCache[sha] = it }
                                }
                                Triple(mod.fileName, pair.first, pair.second)
                            }.getOrNull()
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            if (results.isEmpty()) return@launch
            withContext(Dispatchers.Main) {
                _state.update { s ->
                    s.copy(mods = s.mods.map { m ->
                        val r = results.firstOrNull { it.first == m.fileName } ?: return@map m
                        m.copy(projectId = r.second ?: m.projectId)
                    })
                }
            }
        }
    }

    fun setModsSelection(selection: Set<String>) = _state.update { it.copy(modsSelection = selection) }

    fun toggleMod(fileName: String) {
        val inst = _state.value.selected ?: return
        val mod = _state.value.mods.firstOrNull { it.fileName == fileName } ?: return
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    ModScanner.toggle(inst.gameDir.resolve("mods").resolve(mod.fileName), !mod.enabled)
                }
                scanMods(identify = false)
                toast(if (mod.enabled) "已禁用 ${mod.name}" else "已启用 ${mod.name}")
            }.onFailure { toast("操作失败：${it.message}") }
        }
    }

    fun importMods(files: List<Path>) {
        val inst = _state.value.selected ?: return
        if (files.isEmpty()) return
        scope.launch {
            var n = 0
            withContext(Dispatchers.IO) {
                val modsDir = inst.gameDir.resolve("mods")
                Files.createDirectories(modsDir)
                files.filter { ModScanner.isModFile(it.fileName.toString()) }.forEach { src ->
                    runCatching {
                        Files.copy(src, modsDir.resolve(src.fileName), StandardCopyOption.REPLACE_EXISTING)
                        n++
                    }
                }
            }
            scanMods(identify = true)
            toast(if (n > 0) "已导入 $n 个模组" else "没有可导入的 .jar 文件")
        }
    }

    fun setSelectedModsEnabled(enabled: Boolean) {
        val inst = _state.value.selected ?: return
        val files = _state.value.modsSelection
        if (files.isEmpty()) return
        scope.launch {
            withContext(Dispatchers.IO) {
                files.forEach { f ->
                    val path = inst.gameDir.resolve("mods").resolve(f)
                    runCatching { ModScanner.toggle(path, enabled) }
                }
            }
            scanMods(identify = false)
            _state.update { it.copy(modsSelection = emptySet()) }
            toast(if (enabled) "已启用 ${files.size} 个模组" else "已禁用 ${files.size} 个模组")
        }
    }

    fun deleteSelectedMods() {
        val inst = _state.value.selected ?: return
        val files = _state.value.modsSelection
        if (files.isEmpty()) return
        scope.launch {
            val n = withContext(Dispatchers.IO) {
                ModScanner.delete(files.map { inst.gameDir.resolve("mods").resolve(it) })
            }
            scanMods(identify = false)
            toast("已删除 $n 个模组")
        }
    }

    fun setAllSelectedMods(selected: Boolean) {
        _state.update { s -> s.copy(modsSelection = if (selected) s.mods.map { it.fileName }.toSet() else emptySet()) }
    }

    fun checkModUpdates() {
        val inst = _state.value.selected ?: return
        val mods = _state.value.mods
        if (mods.isEmpty()) {
            toast("没有已安装的模组")
            return
        }
        if (_state.value.modUpdatesChecking) return
        _state.update { it.copy(modUpdatesChecking = true) }
        scope.launch(Dispatchers.IO) {
            val sem = Semaphore(3)
            val updates = coroutineScope {
                mods.map { mod ->
                    async {
                        sem.withPermit {
                            runCatching {
                                val file = inst.gameDir.resolve("mods").resolve(mod.fileName)
                                val sha = Sha1.of(file)
                                val v = modrinth.versionByHash(sha) ?: return@runCatching null
                                val versions = modrinth.projectVersions(v.projectId, inst.versionId, if (inst.loader == Loader.FABRIC) "fabric" else null)
                                // 只接受发布时间晚于已装版本、且文件 SHA-1 不同的版本，避免“更新”到旧版或同一构建。
                                val latest = versions
                                    .filter { it.datePublished > v.datePublished && !it.file?.sha1.equals(sha, ignoreCase = true) }
                                    .maxByOrNull { it.datePublished }
                                if (latest == null) null else Triple(mod.fileName, v.projectId, latest.versionNumber)
                            }.getOrNull()
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            withContext(Dispatchers.Main) {
                _state.update { s ->
                    s.copy(
                        modUpdatesChecking = false,
                        mods = s.mods.map { m ->
                            val u = updates.firstOrNull { it.first == m.fileName } ?: return@map m.copy(updateVersion = null)
                            m.copy(projectId = u.second, updateVersion = u.third)
                        },
                    )
                }
                toast(if (updates.isEmpty()) "所有模组均为最新" else "${updates.size} 个模组可更新")
            }
        }
    }

    fun installModUpdate(fileName: String) {
        val inst = _state.value.selected ?: return
        val mod = _state.value.mods.firstOrNull { it.fileName == fileName } ?: return
        val projectId = mod.projectId ?: return toast("无法识别该模组的 Modrinth 项目")
        scope.launch {
            runCatching {
                val versions = modrinth.projectVersions(projectId, inst.versionId, if (inst.loader == Loader.FABRIC) "fabric" else null)
                val v = versions.firstOrNull { it.versionNumber == mod.updateVersion }
                    ?: versions.maxByOrNull { it.datePublished }
                    ?: error("没有兼容版本")
                val file = v.file ?: error("没有可下载文件")
                installVersionFile(v, inst.gameDir.resolve("mods"), "mod-${projectId}", mod.name)
                scanMods(identify = false)
                toast("已更新 ${mod.name} → ${v.versionNumber}")
            }.onFailure { toast("更新失败：${it.message}") }
        }
    }

    private suspend fun ensureFabricApi(instance: Instance) {
        val mods = withContext(Dispatchers.IO) { ModScanner.scan(instance.gameDir.resolve("mods")) }
        if (mods.any { it.modId.equals("fabric-api", true) || it.name.contains("Fabric API", true) }) return
        val result = modrinth.search("fabric api", "mod", "全部", StoreSort.RELEVANCE, limit = 6)
        val item = result.items.firstOrNull { it.slug == "fabric-api" || it.title.contains("Fabric API", true) }
            ?: return
        val v = modrinth.projectVersions(item.projectId, instance.versionId, "fabric").firstOrNull() ?: return
        val file = v.file ?: return
        installVersionFile(v, instance.gameDir.resolve("mods"), "fabric-api", "Fabric API")
        scanMods(identify = false)
        appendLog("INFO", ConsoleTab.STDOUT, "[launcher] 已附带 Fabric API ${v.versionNumber}")
    }

    private suspend fun installVersionFile(
        version: ModrinthClient.ModVersion,
        destDir: Path,
        taskId: String,
        title: String,
    ) {
        val file = version.file ?: error("没有可下载文件")
        Files.createDirectories(destDir)
        val dest = destDir.resolve(file.fileName)
        _state.update { s ->
            s.copy(tasks = s.tasks.filterNot { it.id == taskId } + UiTask(
                id = taskId,
                title = "$title ${version.versionNumber}",
                subtitle = "准备下载 ${file.fileName}",
                progress = 0f,
                kind = "content",
            ))
        }
        try {
            modrinth.download(file, dest) { received ->
                val pct = if (file.size > 0) (received.toFloat() / file.size).coerceIn(0f, 1f) else null
                _state.update { s ->
                    s.copy(tasks = s.tasks.map {
                        if (it.id == taskId) it.copy(progress = pct, subtitle = "${fmtBytes(received)} / ${fmtBytes(file.size)}") else it
                    })
                }
            }
            completeTask(taskId, "安装完成")
        } catch (e: Exception) {
            _state.update { s ->
                s.copy(tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it })
            }
            throw e
        }
    }

    // -----------------------------------------------------------------------
    // 内容商店
    // -----------------------------------------------------------------------

    fun setStoreTab(tab: ContentTab) {
        _state.update {
            it.copy(
                store = it.store.copy(
                    tab = tab,
                    query = "",
                    category = "全部",
                    items = emptyList(),
                    offset = 0,
                    error = null,
                    totalHits = 0,
                    hiddenIncompatible = 0,
                ),
            )
        }
        if (tab == ContentTab.GAME_VERSIONS) loadVersionMetas()
        refreshStore()
    }

    fun setStoreQuery(query: String) {
        _state.update { it.copy(store = it.store.copy(query = query)) }
        scheduleStoreSearch()
    }

    fun setStoreCategory(category: String) {
        _state.update { it.copy(store = it.store.copy(category = category, items = emptyList(), offset = 0)) }
        refreshStore()
    }

    fun setStoreSource(source: StoreSource) {
        _state.update { it.copy(store = it.store.copy(source = source)) }
        refreshStore()
    }

    fun setStoreSort(sort: StoreSort) {
        _state.update { it.copy(store = it.store.copy(sort = sort)) }
        refreshStore()
    }

    fun setShowIncompatible(value: Boolean) = _state.update { it.copy(store = it.store.copy(showIncompatible = value)) }

    fun setStoreTarget(instanceId: String) {
        _state.update { it.copy(store = it.store.copy(targetId = instanceId)) }
        recomputeStoreCompatibility()
    }

    fun selectStoreItem(item: StoreItem?) = _state.update { it.copy(store = it.store.copy(selectedItem = item)) }

    private fun scheduleStoreSearch(delayMs: Long = 300) {
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(delayMs)
            refreshStore()
        }
    }

    fun refreshStore(initial: Boolean = false) {
        val tab = _state.value.store.tab
        if (tab == ContentTab.GAME_VERSIONS) {
            loadVersionMetas()
            return
        }
        if (tab == ContentTab.WORLDS) {
            _state.update {
                it.copy(
                    store = it.store.copy(
                        loading = false,
                        items = emptyList(),
                        totalHits = 0,
                        error = "Modrinth 不提供世界下载。请在实例文件夹的 saves 目录中管理本地世界。",
                    ),
                )
            }
            return
        }
        if (_state.value.store.source == StoreSource.CURSEFORGE) {
            _state.update {
                it.copy(
                    store = it.store.copy(
                        loading = false,
                        items = emptyList(),
                        totalHits = 0,
                        error = "CurseForge 搜索需要 API Key；当前版本请使用 Modrinth 或双源（Modrinth 优先）。",
                    ),
                )
            }
            return
        }
        val seq = ++storeSeq
        _state.update { it.copy(store = it.store.copy(loading = true, error = null, offset = 0)) }
        scope.launch {
            try {
                val s = _state.value.store
                val result = modrinth.search(
                    query = s.query,
                    projectType = tab.projectType,
                    category = s.category,
                    sort = s.sort,
                    limit = 24,
                    offset = 0,
                )
                if (seq != storeSeq) return@launch
                val items = result.items.map { enrichStoreItem(it) }
                val hidden = items.count { !it.compatible }
                _state.update {
                    it.copy(
                        store = it.store.copy(
                            loading = false,
                            items = items,
                            totalHits = result.totalHits,
                            hiddenIncompatible = hidden,
                            offset = 0,
                            error = null,
                        ),
                    )
                }
                if (_state.value.store.featured == null || initial) {
                    runCatching { modrinth.featuredModpack() }.getOrNull()?.let { f ->
                        if (seq == storeSeq) _state.update { it.copy(store = it.store.copy(featured = enrichStoreItem(f))) }
                    }
                }
            } catch (e: Exception) {
                if (seq != storeSeq) return@launch
                _state.update { it.copy(store = it.store.copy(loading = false, error = "搜索失败：${e.message}")) }
            }
        }
    }

    fun loadMoreStore() {
        val s = _state.value.store
        if (s.loading || s.loadingMore || s.items.size >= s.totalHits) return
        if (s.tab == ContentTab.GAME_VERSIONS || s.tab == ContentTab.WORLDS) return
        val seq = ++storeSeq
        _state.update { it.copy(store = it.store.copy(loadingMore = true)) }
        scope.launch {
            try {
                val cur = _state.value.store
                val result = modrinth.search(
                    query = cur.query,
                    projectType = cur.tab.projectType,
                    category = cur.category,
                    sort = cur.sort,
                    limit = 24,
                    offset = cur.items.size,
                )
                if (seq != storeSeq) return@launch
                val more = result.items.map { enrichStoreItem(it) }
                _state.update {
                    it.copy(
                        store = it.store.copy(
                            loadingMore = false,
                            items = (it.store.items + more).distinctBy { i -> i.projectId },
                            totalHits = result.totalHits,
                            hiddenIncompatible = (it.store.items + more).count { i -> !i.compatible },
                            offset = cur.items.size,
                        ),
                    )
                }
            } catch (e: Exception) {
                if (seq != storeSeq) return@launch
                _state.update { it.copy(store = it.store.copy(loadingMore = false, error = "加载更多失败：${e.message}")) }
            }
        }
    }

    private fun enrichStoreItem(item: StoreItem): StoreItem {
        val target = _state.value.instances.firstOrNull { it.id == (_state.value.store.targetId ?: _state.value.selectedId) }
            ?: _state.value.selected
        val (compatible, reason) = compatibility(item, target)
        val slug = item.slug.lowercase()
        val installed = _state.value.mods.firstOrNull { it.projectId == item.projectId }
            ?: _state.value.mods.firstOrNull { m ->
                slug.length >= 3 && m.fileName.lowercase().let { it.startsWith("$slug-") || it.startsWith("${slug}_") }
            }
        return item.copy(
            compatible = compatible,
            incompatibleReason = reason,
            installedVersion = installed?.version,
            latestVersion = installed?.updateVersion,
        )
    }

    private fun recomputeStoreCompatibility() {
        _state.update { s ->
            s.copy(store = s.store.copy(items = s.store.items.map { enrichStoreItem(it) }))
        }
    }

    private fun compatibility(item: StoreItem, target: Instance?): Pair<Boolean, String?> {
        if (target == null) return true to null
        val type = item.projectType
        // 整合包会创建独立实例，但当前只实现了 Fabric/原版安装；Forge/NeoForge 包提前拦截。
        if (type == "modpack") {
            val cats = item.categories.map { it.lowercase() }
            val hasFabric = cats.any { it == "fabric" || it == "quilt" }
            val needsForge = cats.any { it == "forge" || it == "neoforge" }
            if (needsForge && !hasFabric) return false to "需要 Forge/NeoForge（暂不支持）"
            return true to null
        }
        // 资源包/光影通常跨版本可用，不做目标实例兼容性拦截。
        if (type == "resourcepack" || type == "shader") return true to null
        if (item.gameVersions.isNotEmpty() && target.versionId !in item.gameVersions) {
            return false to "需兼容 ${target.versionId}"
        }
        if (type == "mod" && target.loader == Loader.VANILLA) return false to "需要安装加载器"
        return true to null
    }

    fun installStoreItem(item: StoreItem) {
        val target = _state.value.instances.firstOrNull { it.id == (_state.value.store.targetId ?: _state.value.selectedId) }
            ?: _state.value.selected
        if (target == null) {
            toast("请先选择安装目标实例")
            return
        }
        if (item.projectType == "modpack") {
            // 整合包自带版本与加载器，安装时会创建独立实例，但仍需确认包内加载器受支持。
            val (ok, reason) = compatibility(item, target)
            if (!ok) {
                toast("无法安装该整合包：$reason")
                return
            }
            createInstanceFromModpack(item)
            return
        }
        val (ok, reason) = compatibility(item, target)
        if (!ok) {
            toast("与 ${target.name} 不兼容：$reason")
            return
        }
        if (opJob?.isActive == true) {
            toast("正在执行其他任务")
            return
        }
        opJob = scope.launch {
            try {
                val loader = if (item.projectType == "mod" && target.loader == Loader.FABRIC) "fabric" else null
                val versions = modrinth.projectVersions(item.projectId, target.versionId, loader)
                val v = versions.firstOrNull() ?: error("没有兼容 ${target.versionId} 的版本")
                val dir = when (item.projectType) {
                    "mod" -> target.gameDir.resolve("mods")
                    "shader" -> target.gameDir.resolve("shaderpacks")
                    "resourcepack" -> target.gameDir.resolve("resourcepacks")
                    "datapack" -> target.gameDir.resolve("datapacks")
                    else -> target.gameDir.resolve("mods")
                }
                installVersionFile(v, dir, "content-${item.projectId}", item.title)
                if (item.projectType == "mod") {
                    val fileName = v.file?.fileName
                    val scanned = withContext(Dispatchers.IO) { ModScanner.scan(dir) }
                    _state.update { s ->
                        s.copy(mods = scanned.map {
                            if (it.fileName == fileName) it.copy(projectId = item.projectId, version = v.versionNumber) else it
                        })
                    }
                }
                toast("已安装 ${item.title} ${v.versionNumber}")
                selectStoreItem(null)
                recomputeStoreCompatibility()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast("安装失败：${e.message}")
            }
        }
    }

    /**
     * 整合包安装：读取 .mrpack 的 modrinth.index.json，创建实例、展开 overrides、
     * 下载全部模组文件，再复用游戏文件安装链路。
     */
    private fun createInstanceFromModpack(item: StoreItem) {
        val taskId = "modpack-${item.projectId}"
        runMrpackInstall(taskId, item.title) {
            val versions = modrinth.projectVersions(item.projectId, null, null)
            val v = versions.firstOrNull() ?: error("没有可下载版本")
            val file = v.file ?: error("没有可下载文件")
            val pack = dataDir.resolve("cache").resolve("modpacks").resolve(file.fileName)
            Files.createDirectories(pack.parent)
            modrinth.download(file, pack) { received ->
                _state.update { s ->
                    s.copy(tasks = s.tasks.map {
                        if (it.id == taskId) it.copy(
                            progress = if (file.size > 0) (received.toFloat() / file.size).coerceIn(0f, 1f) else null,
                            subtitle = "下载整合包 ${fmtBytes(received)} / ${fmtBytes(file.size)}",
                        ) else it
                    })
                }
            }
            pack
        }
    }

    /** 从本地 .mrpack 导入整合包，与商店安装复用同一条解析/下载/校验流水线。 */
    fun importMrpack(path: Path) {
        val fileName = path.fileName?.toString().orEmpty()
        if (!fileName.endsWith(".mrpack", ignoreCase = true)) {
            toast("请选择 .mrpack 整合包文件")
            return
        }
        if (!Files.isRegularFile(path)) {
            toast("文件不存在：$path")
            return
        }
        val title = fileName.removeSuffix(".mrpack").ifBlank { "导入整合包" }
        runMrpackInstall("import-${UUID.randomUUID().toString().take(8)}", title) { path }
    }

    private fun runMrpackInstall(taskId: String, title: String, fetch: suspend () -> Path) {
        if (opJob?.isActive == true) {
            toast("正在执行其他任务")
            return
        }
        opJob = scope.launch {
            try {
                _state.update { s ->
                    s.copy(
                        busy = Busy(BusyKind.MODPACK, "安装整合包 $title…", null),
                        tasks = s.tasks + UiTask(taskId, title, "解析整合包…", null, kind = "modpack"),
                    )
                }
                val pack = fetch()
                installMrpack(pack, title, taskId)
            } catch (e: CancellationException) {
                _state.update { s ->
                    s.copy(busy = null, tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.CANCELED) else it })
                }
                throw e
            } catch (e: Exception) {
                _state.update { s ->
                    s.copy(
                        busy = null,
                        error = "整合包安装失败: ${e.message}",
                        tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it },
                    )
                }
                toast("整合包安装失败：${e.message}")
            }
        }
    }

    private suspend fun installMrpack(pack: Path, title: String, taskId: String) {
        val index = readMrpackIndex(pack)
        val mc = index.optJSONObject("dependencies")?.optString("minecraft").orEmpty()
        if (mc.isBlank()) error("整合包缺少 Minecraft 版本")
        val fabricLoader = index.optJSONObject("dependencies")?.optString("fabric-loader").orEmpty()
        val forge = index.optJSONObject("dependencies")?.optString("forge").orEmpty()
        val neo = index.optJSONObject("dependencies")?.optString("neoforge").orEmpty()
        if (forge.isNotBlank() || neo.isNotBlank()) error("该整合包需要 Forge/NeoForge，当前版本仅支持 Fabric 整合包")
        val newId = UUID.randomUUID().toString()
        val dir = dataDir.resolve("instances").resolve("${slugify(title, "modpack")}-${newId.take(6)}")
        Files.createDirectories(dir)
        val inst = Instance(
            id = newId,
            name = title,
            versionId = mc,
            loader = if (fabricLoader.isNotBlank()) Loader.FABRIC else Loader.VANILLA,
            loaderVersion = fabricLoader.takeIf { it.isNotBlank() },
            icon = "grass",
            memoryMb = _state.value.settings.defaultMemoryMb,
            dir = dir.toString(),
            fabricApi = false,
        )
        extractOverrides(pack, dir)
        val tasks = buildMrpackTasks(index, dir)
        _state.update { s ->
            s.copy(
                busy = Busy(BusyKind.MODPACK, "下载整合包内容 ${tasks.size} 个文件…", 0f),
                tasks = s.tasks.map {
                    if (it.id == taskId) it.copy(subtitle = "0/${tasks.size} 文件", progress = 0f) else it
                },
            )
        }
        val packDl = DownloadManager(maxConcurrent = 8)
        val progressJob = scope.launch {
            packDl.progress.collect { p ->
                val pct = if (p.total > 0) p.finished.toFloat() / p.total else 0f
                _state.update { s ->
                    s.copy(
                        busy = s.busy?.copy(percent = pct),
                        tasks = s.tasks.map {
                            if (it.id == taskId) it.copy(progress = pct, subtitle = "${p.finished}/${p.total} 文件 · ${fmtBytes(p.bytesDone)}") else it
                        },
                    )
                }
            }
        }
        val failed = try {
            packDl.downloadAll(tasks)
        } finally {
            progressJob.cancel()
        }
        if (failed.isNotEmpty()) error("${failed.size} 个文件失败：${failed.first().message}")
        _state.update { s ->
            s.copy(
                instances = s.instances + inst,
                selectedId = inst.id,
                page = Page.DETAIL,
                detailTab = DetailTab.MODS,
                busy = null,
            )
        }
        persist()
        completeTask(taskId, "整合包就绪")
        toast("已创建整合包实例：${inst.name}")
        scanMods(identify = false)
        try {
            ensureGameFiles(inst)
            loadInstance(inst)
        } catch (e: Exception) {
            toast("整合包内容已就绪，游戏文件稍后可在启动时下载：${e.message}")
        }
    }

    private fun readMrpackIndex(pack: Path): JSONObject = ZipFile(pack.toFile()).use { zf ->
        val entry = zf.getEntry("modrinth.index.json") ?: error("不是有效的 .mrpack：缺少 modrinth.index.json")
        JSONObject(zf.getInputStream(entry).bufferedReader().readText())
    }

    private fun extractOverrides(pack: Path, dir: Path) {
        ZipFile(pack.toFile()).use { zf ->
            zf.entries().asSequence().forEach { entry ->
                if (entry.isDirectory) return@forEach
                val name = entry.name
                val rel = when {
                    name.startsWith("overrides/") -> name.removePrefix("overrides/")
                    name.startsWith("client-overrides/") -> name.removePrefix("client-overrides/")
                    else -> return@forEach
                }
                if (rel.isBlank()) return@forEach
                val dest = dir.resolve(rel).normalize()
                require(dest.startsWith(dir)) { "非法整合包路径: $name" }
                Files.createDirectories(dest.parent)
                Files.copy(zf.getInputStream(entry), dest, StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    private fun buildMrpackTasks(index: JSONObject, dir: Path): List<DownloadManager.Task> {
        val arr = index.optJSONArray("files") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val env = o.optJSONObject("env")
            if (env?.optString("client") == "unsupported") return@mapNotNull null
            val path = o.optString("path")
            val url = o.optJSONArray("downloads")?.optString(0).orEmpty()
            if (path.isBlank() || url.isBlank()) return@mapNotNull null
            val dest = dir.resolve(path).normalize()
            if (!dest.startsWith(dir)) return@mapNotNull null
            DownloadManager.Task(
                label = path,
                url = url,
                dest = dest,
                sha1 = o.optJSONObject("hashes")?.optString("sha1").orEmpty().takeIf { it.isNotBlank() },
                size = o.optLong("fileSize", 0).takeIf { it > 0 },
            )
        }
    }

    // -----------------------------------------------------------------------
    // 账号
    // -----------------------------------------------------------------------

    fun toggleAccountMenu() = _state.update { it.copy(accountMenuOpen = !it.accountMenuOpen) }
    fun closeAccountMenu() = _state.update { it.copy(accountMenuOpen = false) }

    fun openAddAccount() = _state.update {
        it.copy(addAccountOpen = true, accountMenuOpen = false, editAccountName = "")
    }

    fun closeAddAccount() = _state.update { it.copy(addAccountOpen = false) }
    fun setNewAccountName(value: String) = _state.update { it.copy(editAccountName = value) }

    fun addOfflineAccount() {
        val name = _state.value.editAccountName.trim()
        if (name.length !in 1..16) {
            toast("用户名长度需为 1–16 个字符")
            return
        }
        if (_state.value.accounts.any { it.name.equals(name, true) }) {
            toast("已存在同名账号")
            return
        }
        val avatar = if (_state.value.accounts.size % 2 == 0) "steve" else "bob"
        val acc = Account(name = name, type = AccountType.OFFLINE, avatar = avatar)
        _state.update {
            it.copy(
                accounts = it.accounts + acc,
                activeAccountId = acc.id,
                addAccountOpen = false,
                editAccountName = "",
            )
        }
        persist()
        toast("已添加离线账号 $name")
    }

    fun switchAccount(id: String) {
        if (_state.value.accounts.none { it.id == id }) return
        _state.update { it.copy(activeAccountId = id, accountMenuOpen = false) }
        persist()
        toast("已切换到 ${_state.value.accounts.first { it.id == id }.name}")
    }

    fun removeAccount(id: String) {
        _state.update { s ->
            val rest = s.accounts.filterNot { it.id == id }
            s.copy(
                accounts = rest,
                activeAccountId = if (s.activeAccountId == id) rest.firstOrNull()?.id else s.activeAccountId,
            )
        }
        persist()
    }

    fun logout() {
        _state.update { it.copy(activeAccountId = null, accountMenuOpen = false) }
        persist()
        toast("已登出")
    }

    fun microsoftLoginUnavailable() {
        toast("微软 OAuth 需要注册应用，当前版本请使用离线账号")
        _state.update { it.copy(accountMenuOpen = false) }
    }

    // -----------------------------------------------------------------------
    // 创建向导
    // -----------------------------------------------------------------------

    fun openWizard() {
        val s = _state.value
        val baseVersion = s.selected?.versionId ?: s.manifest.firstOrNull { it.type == "release" }?.id.orEmpty()
        val loader = if (s.selected?.loader == Loader.FABRIC) Loader.FABRIC else Loader.VANILLA
        _state.update {
            it.copy(
                page = Page.WIZARD,
                wizard = WizardState(
                    step = 1,
                    selectedVersion = baseVersion,
                    loader = loader,
                    memoryMb = it.settings.defaultMemoryMb,
                    name = "",
                    dir = "",
                    javaMajor = null,
                ),
                consoleExpanded = false,
            )
        }
        loadVersionMetas(VersionFilter.RELEASE)
        if (loader == Loader.FABRIC) loadLoaderVersions(baseVersion)
    }

    fun openWizardForVersion(versionId: String) {
        openWizard()
        _state.update {
            it.copy(wizard = it.wizard.copy(selectedVersion = versionId, loaderVersion = null, step = 1))
        }
        if (_state.value.wizard.loader == Loader.FABRIC) loadLoaderVersions(versionId)
    }

    fun closeWizard() = _state.update { it.copy(page = Page.INSTANCES) }

    fun wizardSetSource(source: WizardSource) {
        _state.update { it.copy(wizard = it.wizard.copy(source = source)) }
    }

    fun wizardSetVersionType(filter: VersionFilter) {
        _state.update { it.copy(wizard = it.wizard.copy(versionType = filter)) }
        loadVersionMetas(filter)
    }

    fun wizardSetQuery(query: String) = _state.update { it.copy(wizard = it.wizard.copy(versionQuery = query)) }

    fun wizardSelectVersion(version: String) {
        _state.update { it.copy(wizard = it.wizard.copy(selectedVersion = version, loaderVersion = null)) }
        if (_state.value.wizard.loader == Loader.FABRIC) loadLoaderVersions(version)
    }

    fun wizardSetLoader(loader: Loader) {
        if (!loader.supported) {
            toast("${loader.label} 加载器将在后续版本支持")
            return
        }
        _state.update { it.copy(wizard = it.wizard.copy(loader = loader, loaderVersion = null)) }
        if (loader == Loader.FABRIC) loadLoaderVersions(_state.value.wizard.selectedVersion)
    }

    fun wizardSetLoaderVersion(version: String) = _state.update { it.copy(wizard = it.wizard.copy(loaderVersion = version)) }
    fun wizardSetName(name: String) = _state.update { it.copy(wizard = it.wizard.copy(name = name)) }
    fun wizardSetIcon(icon: String) = _state.update { it.copy(wizard = it.wizard.copy(icon = icon)) }
    fun wizardSetDir(dir: String) = _state.update { it.copy(wizard = it.wizard.copy(dir = dir)) }
    fun wizardSetMemory(mb: Int) = _state.update { it.copy(wizard = it.wizard.copy(memoryMb = mb)) }
    fun wizardSetJava(major: Int?) = _state.update { it.copy(wizard = it.wizard.copy(javaMajor = major)) }
    fun wizardSetJvm(args: String) = _state.update { it.copy(wizard = it.wizard.copy(jvmArgs = args)) }
    fun wizardSetFabricApi(value: Boolean) = _state.update { it.copy(wizard = it.wizard.copy(fabricApi = value)) }

    fun wizardNext() {
        val w = _state.value.wizard
        when (w.step) {
            1 -> {
                if (w.source != WizardSource.GAME_VERSION) {
                    toast("该来源将在后续版本开放；当前请选择游戏版本")
                    return
                }
                if (w.selectedVersion.isBlank()) {
                    toast("请选择游戏版本")
                    return
                }
                if (w.loader == Loader.FABRIC && w.loaderVersion.isNullOrBlank()) {
                    // 列表还没回来时不阻塞下一步；创建时仍会自动解析最新版本。
                    _state.value.loaderVersions.firstOrNull()?.let { lv ->
                        _state.update { it.copy(wizard = it.wizard.copy(loaderVersion = lv)) }
                    }
                }
                val defaultName = "新实例 ${w.selectedVersion}"
                val defaultDir = dataDir.resolve("instances").resolve("${slugify(defaultName, "instance")}-${UUID.randomUUID().toString().take(6)}")
                _state.update {
                    it.copy(
                        wizard = it.wizard.copy(
                            step = 2,
                            name = w.name.ifBlank { defaultName },
                            dir = w.dir.ifBlank { defaultDir.toString() },
                        ),
                    )
                }
            }
            2 -> {
                if (w.name.isBlank()) {
                    toast("实例名称不能为空")
                    return
                }
                _state.update { it.copy(wizard = it.wizard.copy(step = 3)) }
            }
            else -> finishWizard()
        }
    }

    fun wizardBack() {
        val step = _state.value.wizard.step
        if (step <= 1) closeWizard() else _state.update { it.copy(wizard = it.wizard.copy(step = step - 1)) }
    }

    fun finishWizard() {
        val w = _state.value.wizard
        if (w.creating) return
        if (w.selectedVersion.isBlank()) {
            toast("请选择游戏版本")
            return
        }
        val name = w.name.trim().ifBlank { "新实例" }
        val dir = w.dir.trim().ifBlank {
            dataDir.resolve("instances").resolve("${slugify(name, "instance")}-${UUID.randomUUID().toString().take(6)}").toString()
        }
        val inst = Instance(
            name = name,
            versionId = w.selectedVersion,
            loader = w.loader,
            loaderVersion = w.loaderVersion,
            icon = w.icon,
            memoryMb = w.memoryMb,
            javaMajor = w.javaMajor,
            jvmArgs = w.jvmArgs,
            dir = dir,
            fabricApi = w.fabricApi,
        )
        runCatching { Files.createDirectories(inst.gameDir) }
        _state.update {
            it.copy(
                instances = it.instances + inst,
                selectedId = inst.id,
                page = Page.DETAIL,
                detailTab = DetailTab.MODS,
                wizard = it.wizard.copy(creating = false),
            )
        }
        persist()
        loadInstance(inst)
        toast("已创建实例 ${inst.name}")
        opJob = scope.launch {
            try {
                if (inst.loader == Loader.FABRIC) {
                    val lv = inst.loaderVersion ?: fabricLoaderVersions(inst.versionId).firstOrNull()
                    if (lv == null) {
                        // 该版本无 Fabric 加载器（Fabric API 对老版本返回 400，列表为空）。
                        // 不修正会创建一个永远加载失败、启动按钮永远置灰的实例 → 回退原版。
                        toast("该版本没有 Fabric 加载器，已按原版创建")
                        updateInstance(inst.copy(loader = Loader.VANILLA, loaderVersion = null, fabricApi = false))
                    } else {
                        updateInstance(inst.copy(loaderVersion = lv))
                    }
                }
                val current = _state.value.instances.first { it.id == inst.id }
                ensureGameFiles(current)
                loadInstance(current)
            } catch (e: CancellationException) {
            } catch (e: Exception) {
                toast("实例已创建；文件下载失败：${e.message}")
            }
        }
    }

    // -----------------------------------------------------------------------
    // 设置
    // -----------------------------------------------------------------------

    fun loadJavaList() {
        scope.launch(Dispatchers.IO) {
            val pool = runCatching { jre.listPool() }.getOrDefault(emptyList())
            val system = runCatching { jre.detectSystem() }.getOrDefault(emptyList())
            val all = (pool + system).distinctBy { it.home.toString() }.sortedBy { it.major }
            withContext(Dispatchers.Main) { _state.update { it.copy(javaList = all) } }
        }
    }

    fun setDefaultMemory(mb: Int) {
        _state.update { it.copy(settings = it.settings.copy(defaultMemoryMb = mb)) }
        persist()
    }

    fun setDownloadConcurrency(n: Int) {
        _state.update { it.copy(settings = it.settings.copy(downloadConcurrency = n)) }
        dl = DownloadManager(maxConcurrent = n)
        persist()
    }

    fun setAutoScroll(value: Boolean) {
        _state.update { it.copy(settings = it.settings.copy(autoScrollConsole = value), consoleAutoScroll = value) }
        persist()
    }

    fun setShowSnapshots(value: Boolean) {
        _state.update { it.copy(settings = it.settings.copy(showSnapshotsInWizard = value)) }
        persist()
    }

    fun setFontScale(value: Float) {
        _state.update { it.copy(settings = it.settings.copy(fontScale = value.coerceIn(0.9f, 1.35f))) }
        persist()
    }

    fun setDefaultJava(major: Int?) {
        _state.update { it.copy(settings = it.settings.copy(defaultJavaMajor = major)) }
        persist()
    }

    fun openAbout() = _state.update { it.copy(aboutOpen = true) }
    fun closeAbout() = _state.update { it.copy(aboutOpen = false) }

    fun openUrl(url: String) {
        runCatching { Desktop.getDesktop().browse(java.net.URI(url)) }
            .onFailure { toast("无法打开链接：$url") }
    }

    fun openPath(path: Path) {
        runCatching {
            Files.createDirectories(path)
            Desktop.getDesktop().open(path.toFile())
        }.onFailure { toast("无法打开目录：${path}") }
    }

    // -----------------------------------------------------------------------
    // 启动栏菜单
    // -----------------------------------------------------------------------

    fun toggleInstanceMenu() = _state.update { it.copy(instanceMenuOpen = !it.instanceMenuOpen, playMenuOpen = false) }
    fun closeInstanceMenu() = _state.update { it.copy(instanceMenuOpen = false) }
    fun togglePlayMenu() = _state.update { it.copy(playMenuOpen = !it.playMenuOpen, instanceMenuOpen = false) }
    fun closePlayMenu() = _state.update { it.copy(playMenuOpen = false) }

    fun copyLaunchCommand() {
        val inst = _state.value.selected ?: return
        scope.launch {
            runCatching {
                val info = versionInfoFor(inst)
                // 刚切完版本时 javaInstall 可能正被重扫清空，这里按所需主版本就地解析，避免点击落空。
                val required = requiredJavaFor(inst, info)
                val java = _state.value.javaInstall?.takeIf { it.major == required }
                    ?: jre.findJava(required)
                    ?: error("Java $required 尚未安装")
                val idx = api.fetchAssetIndex(info)
                val plan = installer.buildPlan(info, idx, includeAssets = true)
                val launchPlan = plan.copy(versionDir = inst.gameDir, nativesDir = plan.nativesDir)
                val account = _state.value.activeAccount ?: error("未登录")
                val tokens = TokenContext(
                    classpath = "",
                    nativesDir = plan.nativesDir,
                    gameDir = inst.gameDir,
                    assetsRoot = LauncherLayout.assetsDir(dataDir),
                    assetsIndexName = info.assetsId,
                    versionName = info.id,
                    versionType = info.type,
                    username = account.name,
                    uuid = account.uuid,
                )
                val cmd = builder.build(launchPlan, java, tokens, maxMemoryMb = inst.memoryMb, extraJvmArgs = splitArgs(inst.jvmArgs))
                val text = (listOf(cmd.executable.toString()) + cmd.args).joinToString(" ") {
                    if (it.any { c -> c.isWhitespace() }) "\"$it\"" else it
                }
                withContext(Dispatchers.Main) {
                    clipboard(text)
                    toast("启动命令已复制到剪贴板")
                    _state.update { it.copy(playMenuOpen = false) }
                }
            }.onFailure { withContext(Dispatchers.Main) { toast("生成启动命令失败：${it.message}") } }
        }
    }

    fun launchOffline() {
        _state.update { it.copy(playMenuOpen = false) }
        launch()
    }

    fun openGameFolder() {
        _state.update { it.copy(playMenuOpen = false) }
        openInstanceFolder()
    }

    fun launchAnother() {
        _state.update { it.copy(playMenuOpen = false) }
        toast("多开：请先复制实例，再分别启动")
    }

    fun closeMenus() = _state.update {
        it.copy(accountMenuOpen = false, instanceMenuOpen = false, playMenuOpen = false)
    }

    // -----------------------------------------------------------------------
    // 工具
    // -----------------------------------------------------------------------

    private fun completeTask(taskId: String, subtitle: String) {
        _state.update { s ->
            s.copy(tasks = s.tasks.map {
                if (it.id == taskId) it.copy(status = TaskStatus.DONE, progress = 1f, subtitle = subtitle) else it
            })
        }
        scope.launch {
            delay(1600)
            _state.update { s -> s.copy(tasks = s.tasks.filterNot { it.id == taskId }) }
        }
    }

    private fun readLastVersion(): String? =
        runCatching { Files.readString(dataDir.resolve("launcher.last")).trim() }.getOrNull()?.ifBlank { null }

    private fun saveLastVersion(id: String) {
        runCatching { Files.writeString(dataDir.resolve("launcher.last"), id) }
    }

    private fun splitArgs(s: String): List<String> {
        if (s.isBlank()) return emptyList()
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var quote: Char? = null
        var escape = false
        for (ch in s) {
            when {
                escape -> {
                    sb.append(ch)
                    escape = false
                }
                ch == '\\' -> escape = true
                quote != null && ch == quote -> quote = null
                quote == null && (ch == '"' || ch == '\'') -> quote = ch
                quote == null && ch.isWhitespace() -> {
                    if (sb.isNotEmpty()) {
                        out += sb.toString()
                        sb.clear()
                    }
                }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) out += sb.toString()
        return out
    }

    private fun dirSize(path: Path): Long = runCatching {
        if (!Files.exists(path)) return 0L
        Files.walk(path).use { stream ->
            stream.filter { Files.isRegularFile(it) }
                .mapToLong { runCatching { Files.size(it) }.getOrDefault(0L) }
                .sum()
        }
    }.getOrDefault(0L)

    private fun countWorlds(saves: Path): Int = runCatching {
        if (!Files.isDirectory(saves)) return 0
        Files.list(saves).use { s -> s.filter { Files.isDirectory(it) }.count().toInt() }
    }.getOrDefault(0)

    private fun copyDir(src: Path, dst: Path) {
        if (!Files.exists(src)) {
            Files.createDirectories(dst)
            return
        }
        Files.walk(src).use { stream ->
            stream.forEach { path ->
                val rel = src.relativize(path)
                val target = dst.resolve(rel.toString())
                if (Files.isDirectory(path)) Files.createDirectories(target)
                else {
                    Files.createDirectories(target.parent)
                    Files.copy(path, target, StandardCopyOption.REPLACE_EXISTING)
                }
            }
        }
    }

    suspend fun close() {
        // 等待未完成的配置写盘：进程若在状态变更（创建/删除实例、改设置）后立即退出，
        // 最后一次变更会丢失——重启后实例"复活"（目录已删的幽灵条目）或设置回退。
        runCatching { withTimeoutOrNull(3_000) { persistJob?.join() } }
        scope.cancel()
        runCatching { game.kill() }
    }
}
