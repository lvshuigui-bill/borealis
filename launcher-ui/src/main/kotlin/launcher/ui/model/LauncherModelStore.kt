package launcher.ui.model

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.zip.ZipFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import launcher.download.DownloadManager
import org.json.JSONObject

private val categoryFacets = mapOf(
    "优化" to "optimization",
    "科技" to "technology",
    "魔法" to "magic",
    "冒险" to "adventure",
    "农业" to "food",
    "装饰" to "decoration",
    "库" to "library",
    "世界生成" to "worldgen",
)

private fun bytesLabel(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes / 1073741824.0)
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> bytes.toString() + " B"
}

internal fun LauncherModel.storeTarget(): Instance? {
    val store = state.value.store
    return state.value.instances.firstOrNull { it.id == (store.targetId ?: state.value.selectedId) }
        ?: state.value.selected
}

fun LauncherModel.setStoreTab(tab: ContentTab) {
    update {
        it.copy(
            store = it.store.copy(
                tab = tab,
                query = "",
                category = "全部",
                items = emptyList(),
                offset = 0,
                totalHits = 0,
                hiddenIncompatible = 0,
                error = null,
                loading = false,
            ),
        )
    }
    if (tab == ContentTab.GAME_VERSIONS) {
        loadVersionMetas()
    } else {
        refreshStore()
    }
}

fun LauncherModel.setStoreQuery(query: String) {
    update { it.copy(store = it.store.copy(query = query)) }
    searchJob?.cancel()
    searchJob = scope.launch {
        delay(350)
        refreshStore()
    }
}

fun LauncherModel.setStoreCategory(category: String) {
    update { it.copy(store = it.store.copy(category = category, items = emptyList(), offset = 0)) }
    refreshStore()
}

fun LauncherModel.setStoreSource(source: StoreSource) {
    update { it.copy(store = it.store.copy(source = source, items = emptyList(), offset = 0)) }
    refreshStore()
}

fun LauncherModel.setStoreSort(sort: StoreSort) {
    update { it.copy(store = it.store.copy(sort = sort, items = emptyList(), offset = 0)) }
    refreshStore()
}

fun LauncherModel.setShowIncompatible(value: Boolean) = update { it.copy(store = it.store.copy(showIncompatible = value)) }

fun LauncherModel.setStoreTarget(instanceId: String) {
    update { it.copy(store = it.store.copy(targetId = instanceId)) }
    refreshStore()
}

fun LauncherModel.selectStoreItem(item: StoreItem?) = update { it.copy(store = it.store.copy(selectedItem = item)) }

fun LauncherModel.refreshStore(initial: Boolean = false) {
    val store = state.value.store
    if (store.tab == ContentTab.GAME_VERSIONS) {
        update { it.copy(store = it.store.copy(loading = false, error = null)) }
        return
    }
    if (store.tab == ContentTab.WORLDS) {
        update {
            it.copy(
                store = it.store.copy(
                    loading = false,
                    loadingMore = false,
                    items = emptyList(),
                    totalHits = 0,
                    error = "Modrinth 不提供世界下载；请在实例目录的 saves 中管理本地世界。",
                ),
            )
        }
        return
    }
    if (store.source == StoreSource.CURSEFORGE) {
        update {
            it.copy(
                store = it.store.copy(
                    loading = false,
                    loadingMore = false,
                    items = emptyList(),
                    totalHits = 0,
                    error = "CurseForge 需要 API Key；请在来源中切换为 Modrinth 或双源。",
                ),
            )
        }
        return
    }
    val sequence = ++storeSeq
    update { it.copy(store = it.store.copy(loading = true, loadingMore = false, error = null, offset = 0)) }
    scope.launch {
        val target = storeTarget()
        val gameVersion = target?.versionId
        val loader = if (target?.loader == Loader.FABRIC && (store.tab == ContentTab.MODS || store.tab == ContentTab.MODPACKS)) "fabric" else null
        val result = runCatching {
            modrinth.search(
                query = store.query,
                projectType = store.tab.projectType,
                category = categoryFacets[store.category] ?: "全部",
                sort = store.sort,
                gameVersion = gameVersion,
                loader = loader,
                limit = 24,
                offset = 0,
            )
        }
        if (sequence != storeSeq) return@launch
        result.onSuccess { page ->
            val items = page.items.map { enrichStoreItem(it, target) }
            update {
                it.copy(
                    store = it.store.copy(
                        loading = false,
                        items = items,
                        totalHits = page.totalHits,
                        hiddenIncompatible = items.count { i -> !i.compatible },
                        offset = 0,
                        error = null,
                    ),
                )
            }
        }.onFailure { error ->
            update {
                it.copy(
                    store = it.store.copy(
                        loading = false,
                        loadingMore = false,
                        error = "搜索失败：" + (error.message ?: "网络不可用"),
                    ),
                )
            }
        }
    }
}

fun LauncherModel.loadMoreStore() {
    val store = state.value.store
    if (store.loading || store.loadingMore || store.items.size >= store.totalHits) return
    if (store.tab == ContentTab.GAME_VERSIONS || store.tab == ContentTab.WORLDS) return
    val sequence = ++storeSeq
    update { it.copy(store = it.store.copy(loadingMore = true)) }
    scope.launch {
        val target = storeTarget()
        val loader = if (target?.loader == Loader.FABRIC && (store.tab == ContentTab.MODS || store.tab == ContentTab.MODPACKS)) "fabric" else null
        val result = runCatching {
            modrinth.search(
                query = store.query,
                projectType = store.tab.projectType,
                category = categoryFacets[store.category] ?: "全部",
                sort = store.sort,
                gameVersion = target?.versionId,
                loader = loader,
                limit = 24,
                offset = store.items.size,
            )
        }
        if (sequence != storeSeq) return@launch
        result.onSuccess { page ->
            val more = page.items.map { enrichStoreItem(it, target) }
            update {
                it.copy(
                    store = it.store.copy(
                        loadingMore = false,
                        items = (it.store.items + more).distinctBy { item -> item.projectId },
                        totalHits = page.totalHits,
                        hiddenIncompatible = (it.store.items + more).count { item -> !item.compatible },
                    ),
                )
            }
        }.onFailure {
            update { it.copy(store = it.store.copy(loadingMore = false)) }
            toast("加载更多失败：" + (it.message ?: "网络不可用"))
        }
    }
}

private fun LauncherModel.enrichStoreItem(item: StoreItem, target: Instance?): StoreItem {
    val installed = target?.let { ContentIndex.read(it)[item.projectId] }
    return item.copy(installedVersion = installed)
}

fun LauncherModel.installStoreItem(item: StoreItem) {
    val target = storeTarget()
    if (target == null) return toast("请先选择一个安装目标实例")
    if (item.projectType == "modpack") return installModpack(item)
    val destDir = when (item.projectType) {
        "shader" -> target.gameDir.resolve("shaderpacks")
        "resourcepack" -> target.gameDir.resolve("resourcepacks")
        else -> target.gameDir.resolve("mods")
    }
    val existing = ContentIndex.read(target)[item.projectId]
    if (existing != null) {
        toast(item.title + " 已安装 " + existing)
        openPath(destDir)
        return
    }
    val loader = if (item.projectType == "mod" && target.loader == Loader.FABRIC) "fabric" else null
    val taskId = "store-" + item.projectId
    update { it.copy(store = it.store.copy(selectedItem = null)) }
    scope.launch {
        update { s ->
            s.copy(
                tasks = s.tasks.filterNot { it.id == taskId } + UiTask(
                    id = taskId,
                    title = item.title,
                    subtitle = "解析 Modrinth 版本…",
                    progress = null,
                    kind = "content",
                ),
            )
        }
        try {
            val versions = modrinth.projectVersions(item.projectId, target.versionId, loader)
            val version = versions.firstOrNull() ?: error("没有兼容 " + target.versionId + " 的版本")
            val file = version.file ?: error("该版本没有可下载文件")
            withContext(Dispatchers.IO) { Files.createDirectories(destDir) }
            val dest = destDir.resolve(file.fileName)
            modrinth.download(file, dest) { received ->
                val pct = if (file.size > 0) (received.toFloat() / file.size).coerceIn(0f, 1f) else null
                update { s ->
                    s.copy(tasks = s.tasks.map {
                        if (it.id == taskId) it.copy(progress = pct, subtitle = bytesLabel(received) + " / " + bytesLabel(file.size)) else it
                    })
                }
            }
            ContentIndex.record(target, item.projectId, version.versionNumber)
            update { s ->
                s.copy(
                    tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.DONE, progress = 1f, subtitle = "安装完成") else it },
                    installed = s.installed,
                )
            }
            refreshMods(target)
            refreshLibraryFacts()
            toast("已安装 " + item.title + " " + version.versionNumber)
        } catch (e: CancellationException) {
            update { s -> s.copy(tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.CANCELED) else it }) }
            throw e
        } catch (e: Exception) {
            update { s ->
                s.copy(
                    tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it },
                    error = "安装失败：" + (e.message ?: "未知错误"),
                )
            }
            toast("安装失败：" + (e.message ?: "未知错误"))
        }
    }
}

// ---------------------------------------------------------------------------
// 整合包
// ---------------------------------------------------------------------------

private fun LauncherModel.installModpack(item: StoreItem) {
    if (opJob?.isActive == true) return toast("已有任务在进行")
    opJob = scope.launch {
        val taskId = "modpack-" + item.projectId
        update { s ->
            s.copy(
                busy = Busy(BusyKind.MODPACK, "安装整合包 " + item.title + "…", null),
                tasks = s.tasks.filterNot { it.id == taskId } + UiTask(taskId, item.title, "下载整合包…", null, kind = "modpack"),
            )
        }
        try {
            val versions = modrinth.projectVersions(item.projectId, null, null)
            val version = versions.firstOrNull() ?: error("没有可下载的整合包版本")
            val file = version.file ?: error("整合包版本没有文件")
            val cache = dataDir.resolve("cache").resolve("modpacks").resolve(file.fileName)
            withContext(Dispatchers.IO) { Files.createDirectories(cache.parent) }
            modrinth.download(file, cache) { received ->
                val pct = if (file.size > 0) (received.toFloat() / file.size).coerceIn(0f, 1f) else null
                update { s -> s.copy(tasks = s.tasks.map { if (it.id == taskId) it.copy(progress = pct, subtitle = "下载 " + bytesLabel(received)) else it }) }
            }
            val instance = unpackModpack(cache, item, taskId)
            update { s ->
                s.copy(
                    busy = null,
                    instances = s.instances + instance,
                    selectedId = instance.id,
                    page = Page.DETAIL,
                    detailTab = DetailTab.MODS,
                    tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.DONE, progress = 1f, subtitle = "已创建实例") else it },
                )
            }
            persist()
            loadInstance(instance)
            runCatching { ensureFiles(instance) }
            refreshLibraryFacts()
            toast("已创建整合包实例 " + instance.name)
        } catch (e: CancellationException) {
            update { s -> s.copy(busy = null, tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.CANCELED) else it }) }
            throw e
        } catch (e: Exception) {
            update { s ->
                s.copy(
                    busy = null,
                    error = "整合包安装失败：" + (e.message ?: "未知错误"),
                    tasks = s.tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.FAILED, subtitle = e.message ?: "失败") else it },
                )
            }
            toast("整合包安装失败：" + (e.message ?: "未知错误"))
        }
    }
}

private suspend fun LauncherModel.unpackModpack(pack: Path, item: StoreItem, taskId: String): Instance {
    val index = withContext(Dispatchers.IO) {
        ZipFile(pack.toFile()).use { zip ->
            val entry = zip.getEntry("modrinth.index.json") ?: error("整合包缺少 modrinth.index.json")
            val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
            JSONObject(text)
        }
    }
    val deps = index.optJSONObject("dependencies") ?: JSONObject()
    val gameVersion = deps.optString("minecraft").takeIf { it.isNotBlank() } ?: error("整合包没有 Minecraft 版本")
    if (deps.optString("forge").isNotBlank() || deps.optString("neoforge").isNotBlank()) {
        error("该整合包需要 Forge/NeoForge，当前仅支持原版与 Fabric 整合包")
    }
    val fabricLoader = deps.optString("fabric-loader").takeIf { it.isNotBlank() }
    val suffix = UUID.randomUUID().toString().take(6)
    val dir = dataDir.resolve("instances").resolve(slugify(item.title, "modpack") + "-" + suffix)
    withContext(Dispatchers.IO) {
        Files.createDirectories(dir)
        ZipFile(pack.toFile()).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                val name = entry.name
                val relative = when {
                    name.startsWith("overrides/") -> name.removePrefix("overrides/")
                    name.startsWith("client-overrides/") -> name.removePrefix("client-overrides/")
                    else -> null
                } ?: continue
                val target = dir.resolve(relative).normalize()
                require(target.startsWith(dir)) { "整合包包含非法路径: " + name }
                target.parent?.let { Files.createDirectories(it) }
                zip.getInputStream(entry).use { input ->
                    Files.newOutputStream(target).use { output -> input.copyTo(output) }
                }
            }
        }
    }
    val files = index.optJSONArray("files")
    if (files != null) {
        val tasks = mutableListOf<DownloadManager.Task>()
        for (i in 0 until files.length()) {
            val o = files.optJSONObject(i) ?: continue
            val path = o.optString("path").takeIf { it.isNotBlank() } ?: continue
            val url = o.optJSONArray("downloads")?.optString(0)?.takeIf { it.isNotBlank() } ?: continue
            val target = dir.resolve(path).normalize()
            require(target.startsWith(dir)) { "整合包文件路径非法: " + path }
            val sha1 = o.optJSONObject("hashes")?.optString("sha1")?.takeIf { it.isNotBlank() }
            tasks += DownloadManager.Task(path, url, target, sha1, o.optLong("fileSize", 0))
        }
        if (tasks.isNotEmpty()) {
            val dl = DownloadManager(maxConcurrent = state.value.settings.downloadConcurrency)
            val progressJob = scope.launch(Dispatchers.IO) {
                dl.progress.collect { p ->
                    val pct = when {
                        p.bytesTotal > 0 -> (p.bytesDone.toFloat() / p.bytesTotal).coerceIn(0f, 1f)
                        p.total > 0 -> p.finished.toFloat() / p.total
                        else -> 0f
                    }
                    update { s ->
                        s.copy(
                            busy = s.busy?.copy(percent = pct),
                            tasks = s.tasks.map { if (it.id == taskId) it.copy(progress = pct, subtitle = p.finished.toString() + "/" + p.total + " 个文件") else it },
                        )
                    }
                }
            }
            try {
                val failed = dl.downloadAll(tasks)
                if (failed.isNotEmpty()) error(failed.size.toString() + " 个整合包文件下载失败：" + failed.first().message)
            } finally {
                progressJob.cancel()
            }
        }
    }
    return Instance(
        name = item.title,
        versionId = gameVersion,
        loader = if (fabricLoader != null) Loader.FABRIC else Loader.VANILLA,
        loaderVersion = fabricLoader,
        icon = "grass",
        memoryMb = state.value.settings.defaultMemoryMb,
        dir = dir.toString(),
        fabricApi = false,
    )
}
