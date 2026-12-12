package launcher.ui.model

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import launcher.core.JavaVersions
import launcher.core.LauncherPaths
import launcher.core.Os
import launcher.core.TokenContext
import launcher.core.VersionInfo
import launcher.jre.JavaInstall
import launcher.launch.GameLauncher
import launcher.launch.LaunchBuilder
import launcher.launch.LauncherLayout
import launcher.ui.design.AppIcon

private fun bytesLabel(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes / 1073741824.0)
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> bytes.toString() + " B"
}

// ---------------------------------------------------------------------------
// 版本清单 / 实例加载
// ---------------------------------------------------------------------------

internal suspend fun LauncherModel.loadManifestInternal() {
    update { it.copy(manifestLoading = true) }
    val manifest = withContext(Dispatchers.IO) {
        kotlinx.coroutines.withTimeoutOrNull(30_000) {
            runCatching { gameFiles.fetchManifest() }.getOrDefault(emptyList())
        } ?: emptyList()
    }
    val meta = manifest.associate { it.id to VersionMeta(JavaVersions.fallbackMajorFor(it.id), 0, it.releaseTime) }
    update {
        it.copy(
            manifest = manifest,
            manifestLoading = false,
            versionMeta = it.versionMeta + meta,
        )
    }
    if (manifest.isEmpty()) {
        log("版本清单加载失败；可稍后在版本页重试")
    } else {
        log("版本清单加载完成：" + manifest.size + " 个版本")
    }
}

fun LauncherModel.loadVersionMetas(filter: VersionFilter? = null) {
    val chosen = filter ?: state.value.versionFilter
    scope.launch {
        update { it.copy(versionsLoading = true, versionFilter = chosen) }
        if (state.value.manifest.isEmpty()) loadManifestInternal()
        val meta = state.value.manifest
            .filter { it.type == chosen.manifestType }
            .associate { it.id to VersionMeta(JavaVersions.fallbackMajorFor(it.id), 0, it.releaseTime) }
        update { it.copy(versionsLoading = false, versionMeta = it.versionMeta + meta) }
    }
}

fun LauncherModel.loadLoaderVersions(gameVersion: String) {
    if (gameVersion.isBlank()) return
    scope.launch {
        val versions = withContext(Dispatchers.IO) {
            runCatching { FabricService.loaderVersions(gameVersion) }.getOrDefault(emptyList())
        }
        update { s ->
            s.copy(
                loaderVersions = versions,
                wizard = if (s.wizard.loader == Loader.FABRIC) {
                    s.wizard.copy(loaderVersion = s.wizard.loaderVersion ?: versions.firstOrNull())
                } else s.wizard,
            )
        }
    }
}

internal fun LauncherModel.loadInstance(instance: Instance) {
    val token = ++loadSeq
    loadJob?.cancel()
    update { it.copy(modsLoading = true, installed = false, requiredJava = null, javaInstall = null, assetCount = 0) }
    val modsToken = ++modsSeq
    loadJob = scope.launch {
        // 1) 本地事实先上屏：网络再慢，模组、磁盘、世界数也不该被阻塞。
        val mods = withContext(Dispatchers.IO) { ModInspector.scan(instance.gameDir.resolve("mods")) }
        val size = gameFiles.dirSize(instance.gameDir)
        val worlds = gameFiles.worldCount(instance.gameDir)
        val localJava = instance.javaMajor ?: JavaVersions.fallbackMajorFor(instance.versionId)
        val localInstalled = withContext(Dispatchers.IO) {
            state.value.installedVersions.contains(instance.versionId) ||
                runCatching { Files.exists(LauncherLayout.versionJar(dataDir, instance.versionId)) }.getOrDefault(false)
        }
        val localJavaInstall = withContext(Dispatchers.IO) {
            runCatching { jre.findJava(localJava) }.getOrNull()
        }
        if (token != loadSeq) return@launch
        update { s ->
            s.copy(
                requiredJava = localJava,
                javaInstall = localJavaInstall,
                installed = localInstalled,
                mods = if (modsToken == modsSeq) mods else s.mods,
                modsLoading = if (modsToken == modsSeq) false else s.modsLoading,
                instanceSizes = s.instanceSizes + (instance.id to size),
                worldCounts = s.worldCounts + (instance.id to worlds),
                versionMeta = s.versionMeta + (instance.versionId to VersionMeta(localJava, 0, "")),
            )
        }

        // 2) 版本元数据再补齐：拿到权威 javaVersion / assets 数后覆盖本地估算。
        var required = localJava
        var installed = localInstalled
        var assets = 0
        var info: VersionInfo? = null
        runCatching {
            info = gameFiles.versionInfo(instance, state.value.manifest)
            installed = gameFiles.isInstalled(info!!)
            required = instance.javaMajor ?: info!!.javaMajorVersion ?: localJava
            assets = gameFiles.assetCount(info!!)
        }.onFailure {
            log("实例 " + instance.name + " 的版本信息获取失败：" + (it.message ?: "未知错误"))
        }
        val java = withContext(Dispatchers.IO) {
            runCatching { jre.findJava(required) }.getOrNull()
        } ?: localJavaInstall
        if (token != loadSeq) return@launch
        update { s ->
            s.copy(
                requiredJava = required,
                javaInstall = java,
                installed = installed,
                assetCount = assets,
                versionMeta = s.versionMeta + (instance.versionId to VersionMeta(required, info?.client?.size ?: 0, "")),
                installedVersions = if (installed) s.installedVersions + instance.versionId + (info?.id ?: instance.versionId) else s.installedVersions,
            )
        }
        log("加载实例 " + instance.name + " · " + instance.versionId + " · Java " + required + " · 文件" + (if (installed) "就绪" else "未就绪"))
    }
}

internal fun LauncherModel.requiredJavaFor(instance: Instance, info: VersionInfo? = null): Int =
    instance.javaMajor ?: info?.javaMajorVersion ?: JavaVersions.fallbackMajorFor(instance.versionId)

// ---------------------------------------------------------------------------
// 下载 / Java
// ---------------------------------------------------------------------------

internal suspend fun LauncherModel.ensureFiles(
    instance: Instance,
    verifyOnly: Boolean = false,
    switchFrom: String? = null,
): PreparedGame {
    val info = withContext(Dispatchers.IO) {
        runCatching { gameFiles.versionInfo(instance, state.value.manifest) }.getOrElse { error(it.message ?: "版本信息解析失败") }
    }
    val taskId = "game-" + instance.id
    val kind = when {
        switchFrom != null -> BusyKind.VERSION_SWITCH
        verifyOnly -> BusyKind.GAME_VERIFY
        else -> BusyKind.GAME_DOWNLOAD
    }
    val label = when {
        switchFrom != null -> "切换版本 " + switchFrom + " → " + info.id
        verifyOnly -> "校验游戏文件 " + info.id
        else -> "下载游戏文件 " + info.id
    }
    update { s ->
        s.copy(
            busy = Busy(kind, label, 0f),
            error = null,
            tasks = s.tasks.filterNot { it.id == taskId } + UiTask(
                id = taskId,
                title = info.id + " · 游戏文件",
                subtitle = "准备安装计划…",
                progress = 0f,
            ),
        )
    }
    try {
        val prepared = gameFiles.prepare(
            instance = instance,
            manifest = state.value.manifest,
            concurrency = state.value.settings.downloadConcurrency,
            verifyOnly = verifyOnly,
        ) { p ->
            val pct = when {
                p.bytesTotal > 0 -> (p.bytesDone.toFloat() / p.bytesTotal).coerceIn(0f, 1f)
                p.total > 0 -> p.finished.toFloat() / p.total
                else -> 0f
            }
            update { s ->
                s.copy(
                    busy = s.busy?.copy(percent = pct),
                    tasks = s.tasks.map { t ->
                        if (t.id == taskId) t.copy(
                            progress = pct,
                            subtitle = p.finished.toString() + "/" + p.total + " 文件 · " +
                                bytesLabel(p.bytesDone) + " / " + bytesLabel(p.bytesTotal) +
                                if (p.failed > 0) " · 失败 " + p.failed else "",
                        ) else t
                    },
                )
            }
        }
        update { s ->
            s.copy(
                busy = Busy(BusyKind.GAME_VERIFY, "展开 natives 并收尾…", 1f),
                tasks = s.tasks.map {
                    if (it.id == taskId) it.copy(status = TaskStatus.VERIFYING, progress = 1f, subtitle = "SHA-1 校验通过 · 展开 natives…") else it
                },
            )
        }
        update { s ->
            s.copy(
                busy = null,
                installed = true,
                assetCount = prepared.assetCount,
                installedVersions = s.installedVersions + prepared.info.id + instance.versionId,
                tasks = s.tasks.map {
                    if (it.id == taskId) it.copy(status = TaskStatus.DONE, progress = 1f, subtitle = "文件就绪") else it
                },
                versionMeta = s.versionMeta + (instance.versionId to VersionMeta(
                    requiredJavaFor(instance, prepared.info),
                    prepared.info.client?.size ?: 0,
                    "",
                )),
            )
        }
        appendLine("INFO", ConsoleTab.STDOUT, "[launcher] " + prepared.info.id + " 文件下载与校验完成")
        if (instance.loader == Loader.FABRIC && instance.fabricApi) {
            runCatching { ensureFabricApi(instance) }
                .onFailure { log("Fabric API 安装失败（可稍后从内容工坊安装）：" + (it.message ?: "未知错误")) }
        }
        return prepared
    } catch (e: CancellationException) {
        update { s ->
            s.copy(
                busy = null,
                tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.CANCELED, subtitle = "已取消") else it },
            )
        }
        throw e
    } catch (e: Exception) {
        update { s ->
            s.copy(
                busy = null,
                error = "游戏文件准备失败：" + (e.message ?: "未知错误"),
                tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it },
            )
        }
        log("ensureFiles 失败：" + (e.message ?: "未知错误"))
        throw e
    }
}

internal suspend fun LauncherModel.ensureJava(required: Int): JavaInstall {
    val taskId = "java-" + required
    update { s ->
        s.copy(
            busy = Busy(BusyKind.JAVA, "准备 Java " + required + "（Temurin）…", null),
            tasks = s.tasks.filterNot { it.id == taskId } + UiTask(
                id = taskId,
                title = "Java " + required + " · Temurin JRE",
                subtitle = "检测本地 JRE 池与系统 Java…",
                progress = null,
            ),
        )
    }
    try {
        val java = jre.ensureJava(required) { line -> appendLine("INFO", ConsoleTab.STDOUT, line) }
        update { s ->
            s.copy(
                busy = null,
                javaInstall = java,
                javaList = (s.javaList + java).distinctBy { it.home.toString() }.sortedBy { it.major },
                tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.DONE, subtitle = "已就绪") else it },
            )
        }
        appendLine("INFO", ConsoleTab.STDOUT, "[launcher] Java " + required + " 就绪：" + java.home)
        return java
    } catch (e: Exception) {
        update { s ->
            s.copy(
                busy = null,
                error = "Java " + required + " 准备失败：" + (e.message ?: "未知错误"),
                tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it },
            )
        }
        throw e
    }
}

internal suspend fun LauncherModel.ensureFabricApi(instance: Instance) {
    val modsDir = instance.gameDir.resolve("mods")
    val existing = withContext(Dispatchers.IO) { ModInspector.scan(modsDir) }
    if (existing.any { it.modId.equals("fabric-api", true) || it.name.contains("Fabric API", true) }) return
    val page = modrinth.search("fabric api", "mod", "全部", StoreSort.RELEVANCE, instance.versionId, "fabric", 10, 0)
    val item = page.items.firstOrNull { it.slug == "fabric-api" || it.title.contains("Fabric API", true) } ?: return
    val versions = modrinth.projectVersions(item.projectId, instance.versionId, "fabric")
    val version = versions.firstOrNull() ?: return
    val file = version.file ?: return
    val dest = modsDir.resolve(file.fileName)
    modrinth.download(file, dest)
    ContentIndex.record(instance, item.projectId, version.versionNumber)
    appendLine("INFO", ConsoleTab.STDOUT, "[launcher] 已附带 Fabric API " + version.versionNumber)
}

// ---------------------------------------------------------------------------
// 启动 / 停止
// ---------------------------------------------------------------------------

fun LauncherModel.install() {
    val instance = state.value.selected ?: return toast("请先选择实例")
    if (opJob?.isActive == true) return toast("已有任务在进行")
    opJob = scope.launch {
        runCatching { ensureFiles(instance, verifyOnly = false) }
            .onFailure { if (it !is CancellationException) toast("下载失败：" + (it.message ?: "未知错误")) }
        refreshLibraryFacts()
    }
}

fun LauncherModel.reverify() = install()

fun LauncherModel.launch() {
    val s = state.value
    if (s.running != null) return toast("游戏已经在运行")
    if (s.activeAccount == null) {
        update { it.copy(accountMenuOpen = true) }
        return toast("请先添加或选择一个账号")
    }
    val instance = s.selected
    if (instance == null) {
        if (s.instances.isEmpty()) {
            openWizard()
            return toast("请先创建一个实例")
        }
        selectInstance(s.instances.first().id)
    }
    val target = state.value.selected ?: return
    if (opJob?.isActive == true) {
        if (pendingLaunch) return
        pendingLaunch = true
        toast("当前任务收尾后自动启动")
        scope.launch {
            runCatching { opJob?.join() }
            pendingLaunch = false
            launch()
        }
        return
    }
    update { it.copy(crash = null, error = null, playMenuOpen = false) }
    opJob = scope.launch {
        try {
            launchFlow(target)
        } catch (e: CancellationException) {
            update { it.copy(busy = null) }
        } catch (e: Exception) {
            update { it.copy(busy = null, error = "启动失败：" + (e.message ?: "未知错误")) }
            toast("启动失败：" + (e.message ?: "未知错误"))
        }
    }
}

private suspend fun LauncherModel.launchFlow(instance: Instance) {
    stopRequested = false
    update { it.copy(crash = null, error = null) }
    appendLine("INFO", ConsoleTab.STDOUT, "[launcher] 准备启动 " + instance.name + " · " + instance.versionId + " · " + instance.loaderLabel)
    val prepared = ensureFiles(instance, verifyOnly = state.value.installed)
    val required = requiredJavaFor(instance, prepared.info)
    val java = withContext(Dispatchers.IO) { runCatching { jre.findJava(required) }.getOrNull() }
        ?: ensureJava(required)
    val plan = prepared.plan.copy(versionDir = instance.gameDir)
    val account = state.value.activeAccount ?: error("未登录")
    val tokens = TokenContext(
        classpath = "",
        nativesDir = plan.nativesDir,
        gameDir = instance.gameDir,
        assetsRoot = LauncherLayout.assetsDir(dataDir),
        assetsIndexName = prepared.info.assetsId,
        versionName = prepared.info.id,
        versionType = prepared.info.type,
        username = account.name,
        uuid = account.uuid,
    )
    val command = LaunchBuilder().build(
        plan = plan,
        java = java,
        tokens = tokens,
        useJavaw = true,
        maxMemoryMb = instance.memoryMb,
        extraJvmArgs = splitArguments(instance.jvmArgs),
    )
    lastCommand = listOf(command.executable.toString()) + command.args
    withContext(Dispatchers.IO) {
        runCatching {
            Files.createDirectories(dataDir)
            Files.writeString(dataDir.resolve("launcher.last"), instance.versionId)
        }
        installGameDesktopEntry()
    }
    val logFile = GameLauncher.newLogFile(dataDir.resolve("logs"))
    val started = System.currentTimeMillis()
    update {
        it.copy(
            busy = Busy(BusyKind.LAUNCH, "启动游戏…", null, cancelable = false),
            running = RunningInfo(instance.id, null, started, logFile),
        )
    }
    appendLine("INFO", ConsoleTab.STDOUT, "[launcher] Java " + java.major + " · -Xmx" + instance.memoryMb + "M · 日志 " + logFile)
    appendLine("INFO", ConsoleTab.STDOUT, "[launcher] 主类 " + prepared.info.mainClass)
    updateInstances { list -> list.map { if (it.id == instance.id) it.copy(lastPlayed = started) else it } }
    val pidJob = scope.launch {
        repeat(30) {
            delay(300)
            val pid = game.currentPid
            if (pid != null) {
                update { s -> s.running?.let { r -> s.copy(running = r.copy(pid = pid)) } ?: s }
                return@launch
            }
        }
    }
    var code: Int? = null
    var failure: Exception? = null
    try {
        code = game.launch(command, logFile) { appendGameLine(it) }
    } catch (e: Exception) {
        failure = e
        log("游戏进程启动异常：" + e.message)
    } finally {
        pidJob.cancelAndJoin()
    }
    val stopped = stopRequested
    val failed = !stopped && (failure != null || (code != null && code != 0))
    val elapsed = ((System.currentTimeMillis() - started) / 1000).coerceAtLeast(0)
    val crashLines = state.value.lines.filter { it.level == "ERROR" || it.stream == ConsoleTab.STDERR }.takeLast(14)
        .ifEmpty { state.value.lines.takeLast(10) }
    update { s ->
        s.copy(
            busy = null,
            running = null,
            crash = if (failed) CrashInfo(
                instanceId = instance.id,
                exitCode = code ?: -1,
                logFile = logFile,
                lines = crashLines,
            ) else null,
        )
    }
    updateInstances { list ->
        list.map {
            if (it.id == instance.id) it.copy(
                playSeconds = it.playSeconds + elapsed,
                lastPlayed = System.currentTimeMillis(),
            ) else it
        }
    }
    persist()
    val message = when {
        stopped -> "已停止游戏（用时 " + elapsed + " 秒）"
        failure != null -> "启动异常：" + failure.message
        else -> "进程结束，退出码 " + code
    }
    appendLine(if (failed) "ERROR" else "INFO", if (failed) ConsoleTab.STDERR else ConsoleTab.STDOUT, "[launcher] " + message)
    refreshLibraryFacts()
    toast(message)
}

internal fun LauncherModel.appendGameLine(tagged: String) {
    val stream = if (tagged.startsWith("[ERR]")) ConsoleTab.STDERR else ConsoleTab.STDOUT
    val text = tagged.removePrefix("[OUT] ").removePrefix("[ERR] ").trim()
    val upper = text.uppercase()
    var level = when {
        "ERROR" in upper || "FATAL" in upper || "EXCEPTION" in upper -> "ERROR"
        "WARN" in upper -> "WARN"
        "DEBUG" in upper -> "DEBUG"
        else -> "INFO"
    }
    if (stream == ConsoleTab.STDERR && level == "INFO") level = "ERROR"
    appendLine(level, stream, text)
}

fun LauncherModel.stopGame() {
    if (state.value.running == null) return
    stopRequested = true
    game.kill()
    appendLine("INFO", ConsoleTab.STDOUT, "[launcher] 正在停止游戏…")
    toast("正在停止游戏")
}

fun LauncherModel.retryLaunch() {
    update { it.copy(crash = null) }
    launch()
}

fun LauncherModel.cancelOperation() {
    opJob?.cancel()
    update { s ->
        s.copy(
            busy = null,
            tasks = s.tasks.map { if (it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING) it.copy(status = TaskStatus.CANCELED, subtitle = "已取消") else it },
        )
    }
    toast("已取消当前任务")
}

fun LauncherModel.launchOffline() {
    update { it.copy(playMenuOpen = false) }
    launch()
}

fun LauncherModel.copyLaunchCommand() {
    val cached = lastCommand
    if (cached != null) {
        copyText(cached.joinToString(" ") { if (' ' in it) "\"" + it + "\"" else it })
        return
    }
    val instance = state.value.selected ?: return toast("请先选择实例")
    scope.launch {
        val result = runCatching {
            val prepared = gameFiles.plan(instance, state.value.manifest)
            val required = requiredJavaFor(instance, prepared.info)
            val java = withContext(Dispatchers.IO) { runCatching { jre.findJava(required) }.getOrNull() }
                ?: error("Java " + required + " 未就绪")
            val plan = prepared.plan.copy(versionDir = instance.gameDir)
            val account = state.value.activeAccount ?: Account(name = "Player")
            val tokens = TokenContext(
                classpath = "",
                nativesDir = plan.nativesDir,
                gameDir = instance.gameDir,
                assetsRoot = LauncherLayout.assetsDir(dataDir),
                assetsIndexName = prepared.info.assetsId,
                versionName = prepared.info.id,
                versionType = prepared.info.type,
                username = account.name,
                uuid = account.uuid,
            )
            val command = LaunchBuilder().build(plan, java, tokens, maxMemoryMb = instance.memoryMb, extraJvmArgs = splitArguments(instance.jvmArgs))
            listOf(command.executable.toString()) + command.args
        }
        result.onSuccess { args ->
            lastCommand = args
            copyText(args.joinToString(" ") { if (' ' in it) "\"" + it + "\"" else it })
        }.onFailure { toast("生成启动命令失败：" + (it.message ?: "未知错误")) }
    }
}

// ---------------------------------------------------------------------------
// 版本 / 加载器切换
// ---------------------------------------------------------------------------

fun LauncherModel.switchVersion(versionId: String) {
    val instance = state.value.selected ?: return
    if (instance.versionId == versionId) return
    val old = instance.versionId
    val updated = instance.copy(versionId = versionId, loaderVersion = null)
    updateInstances { list -> list.map { if (it.id == instance.id) updated else it } }
    persist()
    loadInstance(updated)
    opJob = scope.launch {
        runCatching { ensureFiles(updated, switchFrom = old) }
            .onFailure { toast("切换版本失败：" + (it.message ?: "未知错误")) }
        loadInstance(updated)
        refreshLibraryFacts()
    }
}

fun LauncherModel.downloadAndSwitch(versionId: String) = switchVersion(versionId)

fun LauncherModel.setLoader(loader: Loader) {
    if (!loader.supported) return toast(loader.label + " 加载器将在后续版本支持")
    val instance = state.value.selected ?: return
    val updated = instance.copy(loader = loader, loaderVersion = null)
    updateInstances { list -> list.map { if (it.id == instance.id) updated else it } }
    persist()
    if (loader == Loader.FABRIC) {
        scope.launch {
            val versions = withContext(Dispatchers.IO) { runCatching { FabricService.loaderVersions(updated.versionId) }.getOrDefault(emptyList()) }
            update { it.copy(loaderVersions = versions) }
            if (versions.isNotEmpty()) {
                val withLoader = updated.copy(loaderVersion = versions.first())
                updateInstances { list -> list.map { if (it.id == instance.id) withLoader else it } }
                persist()
                loadInstance(withLoader)
            }
        }
    } else {
        loadInstance(updated)
    }
}

fun LauncherModel.setLoaderVersion(version: String) {
    val instance = state.value.selected ?: return
    val updated = instance.copy(loaderVersion = version)
    updateInstances { list -> list.map { if (it.id == instance.id) updated else it } }
    persist()
    loadInstance(updated)
}

fun LauncherModel.setFabricApi(enabled: Boolean) {
    val instance = state.value.selected ?: return
    val updated = instance.copy(fabricApi = enabled)
    updateInstances { list -> list.map { if (it.id == instance.id) updated else it } }
    persist()
    if (enabled && instance.loader == Loader.FABRIC) {
        scope.launch { runCatching { ensureFabricApi(updated) } }
    }
}

internal fun LauncherModel.updateInstances(block: (List<Instance>) -> List<Instance>) {
    _state.update { it.copy(instances = block(it.instances)) }
}

/**
 * 为游戏窗口写入 .desktop 条目(仅 Linux)。
 *
 * GNOME/Wayland 的 Dock 图标不读窗口内部设置的 icon,而是按窗口 WM_CLASS 匹配
 * desktop 文件的 StartupWMClass;不写则游戏与启动器一样落成通用齿轮图标。
 * 新版 MC(GLFW)窗口的 WM_CLASS 实测为固定的 "com.mojang.minecraft"(Dock 提示),
 * 因此只写一个固定条目,避免按版本生成多个应用列表条目。注意条目不能加
 * NoDisplay——Shell 的应用数据库会跳过 NoDisplay 条目,窗口匹配随之失效。
 * 写入失败只记日志,不影响启动。旧版(LWJGL2)窗口的 WM_CLASS 随版本号变化,
 * 不做覆盖。
 */
internal fun LauncherModel.installGameDesktopEntry() {
    if (Os.current() != Os.LINUX) return
    runCatching {
        val home = Paths.get(System.getProperty("user.home"))
        val iconTarget = home.resolve(".local/share/icons/hicolor/256x256/apps/borealis-game.png")
        Files.createDirectories(iconTarget.parent)
        AppIcon::class.java.getResourceAsStream("/icons/blocks/grass.png")?.use { input ->
            Files.copy(input, iconTarget, StandardCopyOption.REPLACE_EXISTING)
        } ?: error("缺少游戏图标资源 icons/blocks/grass.png")
        val desktop = home.resolve(".local/share/applications/com.mojang.minecraft.desktop")
        Files.createDirectories(desktop.parent)
        Files.writeString(
            desktop,
            listOf(
                "[Desktop Entry]",
                "Type=Application",
                "Name=Minecraft (Borealis)",
                "Icon=borealis-game",
                "Exec=true",
                "StartupWMClass=com.mojang.minecraft",
                "",
            ).joinToString("\n"),
        )
    }.onFailure { log("写入游戏桌面条目失败：" + (it.message ?: "未知错误")) }
}
