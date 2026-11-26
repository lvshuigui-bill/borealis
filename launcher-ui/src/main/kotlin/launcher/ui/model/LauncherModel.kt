package launcher.ui.model

import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import launcher.core.JavaVersions
import launcher.core.LauncherPaths
import launcher.core.PathUtils
import launcher.jre.JreManager
import launcher.launch.GameLauncher
import launcher.ui.FileDialogs

/**
 * 启动器编排器：所有界面动作都从这里进入，所有状态都从这里单向流出。
 *
 * 设计原则：
 * - 状态只通过 [StateFlow] 暴露，界面从不直接改状态；
 * - 网络、下载、进程全部在 IO 调度器执行，UI 线程只做渲染；
 * - 持久化采用防抖写盘，close() 同步落盘，退出不丢最后一次变更。
 */
class LauncherModel(
    val dataDir: Path = LauncherPaths.dataDir(),
    internal val autoPrepareOnCreate: Boolean = true,
) {
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    internal val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    internal val config = ConfigRepository(dataDir)
    internal val gameFiles = GameFilesService(dataDir)
    internal val jre = JreManager(dataDir)
    internal val modrinth = ModrinthService()
    internal val game = GameLauncher()

    internal var opJob: Job? = null
    internal var loadJob: Job? = null
    internal var searchJob: Job? = null
    private var saveJob: Job? = null
    internal var pendingLaunch = false
    @Volatile
    internal var stopRequested = false
    internal var storeSeq = 0
    internal var loadSeq = 0
    internal var modsSeq = 0
    internal var lastCommand: List<String>? = null

    init {
        val snapshot = config.load()
        val selected = snapshot.selectedId?.takeIf { id -> snapshot.instances.any { it.id == id } }
            ?: snapshot.instances.firstOrNull()?.id
        val active = snapshot.activeAccountId?.takeIf { id -> snapshot.accounts.any { it.id == id } }
            ?: snapshot.accounts.firstOrNull()?.id
        _state.value = State(
            instances = snapshot.instances,
            selectedId = selected,
            accounts = snapshot.accounts,
            activeAccountId = active,
            settings = snapshot.settings,
            consoleAutoScroll = snapshot.settings.autoScrollConsole,
        )
        scope.launch {
            LauncherPaths.ensureAll(dataDir)
            loadJavaListInternal()
            refreshLibraryFacts()
            loadManifestInternal()
            _state.value.selected?.let { loadInstance(it) }
        }
    }

    // -----------------------------------------------------------------------
    // 状态辅助
    // -----------------------------------------------------------------------

    internal fun update(block: (State) -> State) = _state.update(block)

    internal fun persist() {
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(120)
            withContext(Dispatchers.IO) { config.save(_state.value) }
        }
    }

    fun toast(message: String) {
        _state.update { it.copy(toast = message) }
        val token = message
        scope.launch {
            delay(2600)
            _state.update { if (it.toast == token) it.copy(toast = null) else it }
        }
    }

    fun dismissToast() = _state.update { it.copy(toast = null) }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun dismissCrash() = _state.update { it.copy(crash = null) }

    fun viewConsoleFromCrash() = _state.update { it.copy(consoleExpanded = true) }

    internal fun timeNow(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))

    internal fun appendLine(level: String, stream: ConsoleTab, text: String) {
        val line = ConsoleLine(timeNow(), level, stream, text)
        _state.update { it.copy(lines = (it.lines + line).takeLast(3000)) }
    }

    internal fun log(message: String) = appendLine("INFO", ConsoleTab.STDOUT, "[launcher] " + message)

    internal fun refreshLibraryFactsAsync() {
        scope.launch { refreshLibraryFacts() }
    }

    internal suspend fun refreshLibraryFacts() {
        val installed = withContext(Dispatchers.IO) { gameFiles.installedVersionIds() }
        val sizes = LinkedHashMap<String, Long>()
        val worlds = LinkedHashMap<String, Int>()
        _state.value.instances.forEach { inst ->
            sizes[inst.id] = gameFiles.dirSize(inst.gameDir)
            worlds[inst.id] = gameFiles.worldCount(inst.gameDir)
        }
        _state.update {
            it.copy(
                installedVersions = installed,
                instanceSizes = it.instanceSizes + sizes,
                worldCounts = it.worldCounts + worlds,
            )
        }
    }

    internal suspend fun loadJavaListInternal() {
        val list = withContext(Dispatchers.IO) {
            runCatching {
                (jre.listPool() + jre.detectSystem())
                    .distinctBy { it.home.toString() }
                    .sortedBy { it.major }
            }.getOrDefault(emptyList())
        }
        _state.update { it.copy(javaList = list) }
    }

    fun loadJavaList() {
        scope.launch {
            loadJavaListInternal()
            toast("已重新检测 Java 运行时")
        }
    }

    // -----------------------------------------------------------------------
    // 页面 / 选择
    // -----------------------------------------------------------------------

    fun openPage(page: Page) {
        _state.update { s ->
            val selected = when {
                page == Page.DETAIL && s.selectedId == null -> s.instances.firstOrNull()?.id
                else -> s.selectedId
            }
            s.copy(page = page, selectedId = selected, accountMenuOpen = false, instanceMenuOpen = false, playMenuOpen = false)
        }
        persist()
        if (page == Page.HOME || page == Page.DETAIL) {
            _state.value.selected?.let { loadInstance(it) }
        }
        if (page == Page.STORE && _state.value.store.items.isEmpty() && !_state.value.store.loading) {
            refreshStore()
        }
    }

    fun selectInstance(id: String) {
        if (_state.value.instances.none { it.id == id }) return
        _state.update { it.copy(selectedId = id) }
        persist()
        _state.value.instances.firstOrNull { it.id == id }?.let { loadInstance(it) }
    }

    fun openInstance(id: String, tab: DetailTab = DetailTab.MODS) {
        if (_state.value.instances.none { it.id == id }) return
        _state.update { it.copy(selectedId = id, page = Page.DETAIL, detailTab = tab) }
        persist()
        _state.value.instances.firstOrNull { it.id == id }?.let { loadInstance(it) }
    }

    fun backToInstances() {
        _state.update { it.copy(page = Page.INSTANCES) }
        persist()
    }

    fun selectDetailTab(tab: DetailTab) {
        _state.update { it.copy(detailTab = tab) }
        if (tab == DetailTab.VERSIONS) loadVersionMetas()
    }

    fun refreshInstance() {
        _state.value.selected?.let { loadInstance(it) }
    }

    // -----------------------------------------------------------------------
    // 账号
    // -----------------------------------------------------------------------

    fun toggleAccountMenu() = _state.update {
        it.copy(accountMenuOpen = !it.accountMenuOpen, instanceMenuOpen = false, playMenuOpen = false)
    }

    fun closeAccountMenu() = _state.update { it.copy(accountMenuOpen = false) }

    fun openAddAccount() = _state.update { it.copy(addAccountOpen = true, editAccountName = "", accountMenuOpen = false) }

    fun closeAddAccount() = _state.update { it.copy(addAccountOpen = false) }

    fun setNewAccountName(value: String) = _state.update { it.copy(editAccountName = value) }

    fun addOfflineAccount() {
        val name = _state.value.editAccountName.trim()
        if (!name.matches(Regex("^[A-Za-z0-9_]{3,16}$"))) {
            toast("玩家名需为 3–16 位字母、数字或下划线")
            return
        }
        if (_state.value.accounts.any { it.name.equals(name, true) }) {
            toast("已存在同名账号")
            return
        }
        val account = Account(
            name = name,
            avatar = if (_state.value.accounts.size % 2 == 0) "steve" else "alex",
            type = AccountType.OFFLINE,
        )
        _state.update { it.copy(accounts = it.accounts + account, activeAccountId = account.id, addAccountOpen = false, editAccountName = "") }
        persist()
        toast("已添加离线账号 " + name)
    }

    fun switchAccount(id: String) {
        if (_state.value.accounts.none { it.id == id }) return
        _state.update { it.copy(activeAccountId = id, accountMenuOpen = false) }
        persist()
        toast("已切换到 " + (_state.value.accounts.firstOrNull { it.id == id }?.name ?: "账号"))
    }

    fun removeAccount(id: String) {
        val target = _state.value.accounts.firstOrNull { it.id == id } ?: return
        _state.update { s ->
            val accounts = s.accounts.filterNot { it.id == id }
            val active = if (s.activeAccountId == id) accounts.firstOrNull()?.id else s.activeAccountId
            s.copy(accounts = accounts, activeAccountId = active)
        }
        persist()
        toast("已移除账号 " + target.name)
    }

    fun logout() {
        _state.update { it.copy(activeAccountId = null, accountMenuOpen = false) }
        persist()
        toast("已登出，添加账号后可继续游玩")
    }

    fun microsoftLoginUnavailable() {
        toast("微软账号登录将在后续版本提供；当前可使用离线账号")
    }

    // -----------------------------------------------------------------------
    // 实例编辑 / 删除 / 复制
    // -----------------------------------------------------------------------

    fun toggleInstanceMenu() = _state.update {
        it.copy(instanceMenuOpen = !it.instanceMenuOpen, accountMenuOpen = false, playMenuOpen = false)
    }

    fun closeInstanceMenu() = _state.update { it.copy(instanceMenuOpen = false) }

    fun togglePlayMenu() = _state.update {
        it.copy(playMenuOpen = !it.playMenuOpen, instanceMenuOpen = false, accountMenuOpen = false)
    }

    fun closePlayMenu() = _state.update { it.copy(playMenuOpen = false) }

    fun closeMenus() = _state.update { it.copy(accountMenuOpen = false, instanceMenuOpen = false, playMenuOpen = false) }

    fun requestRename(instance: Instance) = _state.update { it.copy(renameInstance = instance, editName = instance.name) }

    fun setEditName(value: String) = _state.update { it.copy(editName = value) }

    fun closeRename() = _state.update { it.copy(renameInstance = null) }

    fun confirmRename() {
        val target = _state.value.renameInstance ?: return
        val name = _state.value.editName.trim()
        if (name.isBlank()) {
            toast("实例名称不能为空")
            return
        }
        _state.update { s ->
            s.copy(
                instances = s.instances.map { if (it.id == target.id) it.copy(name = name) else it },
                renameInstance = null,
            )
        }
        persist()
        toast("实例已重命名为 " + name)
    }

    fun requestDelete(instance: Instance) = _state.update { it.copy(confirmDeleteInstance = instance) }

    fun closeDelete() = _state.update { it.copy(confirmDeleteInstance = null) }

    fun confirmDelete() {
        val target = _state.value.confirmDeleteInstance ?: return
        _state.update { s ->
            val instances = s.instances.filterNot { it.id == target.id }
            val selected = if (s.selectedId == target.id) instances.firstOrNull()?.id else s.selectedId
            s.copy(instances = instances, selectedId = selected, confirmDeleteInstance = null, page = Page.INSTANCES)
        }
        persist()
        scope.launch {
            withContext(Dispatchers.IO) {
                val dir = target.gameDir.toAbsolutePath().normalize()
                if (isSafeToDelete(dir)) runCatching { PathUtils.deleteDirRecursive(dir) }
            }
            refreshLibraryFacts()
            toast("已删除实例 " + target.name)
        }
    }

    private fun isSafeToDelete(dir: Path): Boolean {
        val home = Path.of(System.getProperty("user.home")).toAbsolutePath().normalize()
        val base = dataDir.toAbsolutePath().normalize()
        return dir != home && dir != home.root && dir != base && dir != base.root && dir.nameCount >= 2
    }

    fun duplicateInstance(instance: Instance) {
        val suffix = UUID.randomUUID().toString().take(6)
        val copyDir = dataDir.resolve("instances").resolve(slugify(instance.name, "instance") + "-copy-" + suffix)
        val copy = instance.copy(
            id = UUID.randomUUID().toString(),
            name = instance.name + " 副本",
            dir = copyDir.toString(),
            created = System.currentTimeMillis(),
            lastPlayed = null,
            playSeconds = 0,
        )
        toast("正在复制实例…")
        scope.launch {
            withContext(Dispatchers.IO) {
                runCatching {
                    Files.createDirectories(copyDir)
                    copyDirectory(instance.gameDir, copyDir)
                }
            }
            _state.update { it.copy(instances = it.instances + copy, selectedId = copy.id, page = Page.DETAIL, detailTab = DetailTab.MODS) }
            persist()
            refreshLibraryFacts()
            loadInstance(copy)
            toast("已创建副本 " + copy.name)
        }
    }

    private fun copyDirectory(source: Path, target: Path) {
        if (!Files.isDirectory(source)) return
        Files.walk(source).use { walk ->
            walk.forEach { path ->
                val rel = source.relativize(path)
                val dest = target.resolve(rel.toString())
                if (Files.isDirectory(path)) Files.createDirectories(dest)
                else {
                    dest.parent?.let { Files.createDirectories(it) }
                    runCatching { Files.copy(path, dest, StandardCopyOption.REPLACE_EXISTING) }
                }
            }
        }
    }

    fun updateInstanceSettings(memoryMb: Int, jvmArgs: String, javaMajor: Int?) {
        val target = _state.value.selected ?: return
        _state.update { s ->
            s.copy(instances = s.instances.map {
                if (it.id == target.id) it.copy(memoryMb = memoryMb, jvmArgs = jvmArgs, javaMajor = javaMajor) else it
            })
        }
        persist()
        toast("实例设置已保存")
        loadInstance(_state.value.instances.first { it.id == target.id })
    }

    fun setNotes(notes: String) {
        val target = _state.value.selected ?: return
        _state.update { s -> s.copy(instances = s.instances.map { if (it.id == target.id) it.copy(notes = notes) else it }) }
        persist()
        toast("备注已保存")
    }

    // -----------------------------------------------------------------------
    // 设置
    // -----------------------------------------------------------------------

    fun setDefaultMemory(mb: Int) {
        _state.update { it.copy(settings = it.settings.copy(defaultMemoryMb = mb.coerceIn(512, 65536))) }
        persist()
    }

    fun setDownloadConcurrency(n: Int) {
        _state.update { it.copy(settings = it.settings.copy(downloadConcurrency = n.coerceIn(1, 32))) }
        persist()
    }

    fun setAutoScroll(value: Boolean) {
        _state.update {
            it.copy(
                settings = it.settings.copy(autoScrollConsole = value),
                consoleAutoScroll = value,
            )
        }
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
        toast(if (major == null) "默认 Java 已设为自动" else "默认 Java 已设为 Java " + major)
    }

    fun openAbout() = _state.update { it.copy(aboutOpen = true) }

    fun closeAbout() = _state.update { it.copy(aboutOpen = false) }

    // -----------------------------------------------------------------------
    // 系统打开 / 剪贴板
    // -----------------------------------------------------------------------

    fun openDataFolder() = openPath(dataDir)

    fun openInstanceFolder(instance: Instance? = null) {
        val target = instance ?: _state.value.selected ?: return
        openPath(target.gameDir)
    }

    fun openGameFolder() = openPath(_state.value.selected?.gameDir ?: dataDir)

    fun openLogFolder() = openPath(dataDir.resolve("logs"))

    fun openPath(path: Path) {
        scope.launch {
            val error = withContext(Dispatchers.IO) { openExternal(path) }
            if (error != null) toast(error)
        }
    }

    private fun openExternal(path: Path): String? = runCatching {
        if (!Files.exists(path)) return "路径不存在：" + path
        val ok = if (Desktop.isDesktopSupported()) {
            runCatching { Desktop.getDesktop().open(path.toFile()); true }.getOrDefault(false)
        } else false
        if (!ok) {
            val os = System.getProperty("os.name").lowercase()
            val cmd = when {
                os.contains("win") -> listOf("explorer", path.toString())
                os.contains("mac") -> listOf("open", path.toString())
                else -> listOf("xdg-open", path.toString())
            }
            val p = ProcessBuilder(cmd).start()
            p.waitFor(8, java.util.concurrent.TimeUnit.SECONDS)
        }
        null
    }.getOrElse { "无法打开：" + it.message }

    fun openUrl(url: String) {
        scope.launch {
            val error = withContext(Dispatchers.IO) {
                runCatching {
                    val ok = if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        Desktop.getDesktop().browse(java.net.URI.create(url)); true
                    } else false
                    if (!ok) {
                        val os = System.getProperty("os.name").lowercase()
                        val cmd = when {
                            os.contains("win") -> listOf("cmd", "/c", "start", "", url)
                            os.contains("mac") -> listOf("open", url)
                            else -> listOf("xdg-open", url)
                        }
                        ProcessBuilder(cmd).start()
                    }
                    null
                }.getOrElse { "无法打开链接：" + it.message }
            }
            if (error != null) toast(error)
        }
    }

    fun copyText(text: String) {
        val error = runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        }.exceptionOrNull()
        if (error != null) toast("复制失败：" + error.message) else toast("已复制到剪贴板")
    }

    // -----------------------------------------------------------------------
    // 控制台 / 下载托盘
    // -----------------------------------------------------------------------

    fun toggleConsole() = _state.update { it.copy(consoleExpanded = !it.consoleExpanded) }

    fun setConsoleExpanded(expanded: Boolean) = _state.update { it.copy(consoleExpanded = expanded) }

    fun setConsoleTab(tab: ConsoleTab) = _state.update { it.copy(consoleTab = tab) }

    fun setConsoleLevel(level: LogLevel) = _state.update { it.copy(consoleLevel = level) }

    fun setConsoleAutoScroll(value: Boolean) = _state.update { it.copy(consoleAutoScroll = value) }

    fun clearConsole() {
        _state.update { it.copy(lines = emptyList()) }
        toast("控制台已清空")
    }

    fun copyConsole() {
        val text = _state.value.lines.joinToString("\n") { it.time + " " + it.level + " " + it.text }
        if (text.isBlank()) {
            toast("控制台还没有内容")
            return
        }
        copyText(text)
    }

    fun exportConsole() {
        val text = _state.value.lines.joinToString("\n") { it.time + " " + it.level + " " + it.text }
        if (text.isBlank()) {
            toast("控制台还没有内容")
            return
        }
        scope.launch {
            val path = FileDialogs.saveText("导出控制台日志", "aurora-console.log", text)
            if (path != null) toast("已导出到 " + path)
        }
    }

    fun setTrayOpen(open: Boolean) = _state.update { it.copy(trayOpen = open) }

    fun toggleTray() = _state.update { it.copy(trayOpen = !it.trayOpen) }

    fun clearTasks() = _state.update { it.copy(tasks = it.tasks.filter { t -> t.status == TaskStatus.RUNNING || t.status == TaskStatus.VERIFYING }) }

    // -----------------------------------------------------------------------
    // 生命周期
    // -----------------------------------------------------------------------

    suspend fun close() {
        saveJob?.cancel()
        withContext(Dispatchers.IO) { config.save(_state.value) }
        scope.cancel()
    }
}

internal fun slugify(name: String, fallback: String): String {
    val ascii = name.lowercase().replace(Regex("[^a-z0-9\\u4e00-\\u9fa5]+"), "-").trim('-')
    return ascii.ifBlank { fallback }.take(40)
}

internal fun splitArguments(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    val out = mutableListOf<String>()
    val current = StringBuilder()
    var quote = '\u0000'
    for (ch in raw) {
        when {
            quote != '\u0000' && ch == quote -> quote = '\u0000'
            quote == '\u0000' && (ch == '"' || ch == '\'') -> quote = ch
            quote == '\u0000' && ch.isWhitespace() -> if (current.isNotEmpty()) { out += current.toString(); current.clear() }
            else -> current.append(ch)
        }
    }
    if (current.isNotEmpty()) out += current.toString()
    return out
}
