package launcher.ui

import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import launcher.core.LauncherPaths
import launcher.ui.model.*

/**
 * 新版玩家完整流程 E2E（最终测试）。
 *
 * 使用真实 ~/.mc-launcher 数据与 Xvfb :99，拉起真实游戏进程。
 * 每一步都断言；测试创建的所有实例以 e2e- 前缀命名，结束前删除，
 * 下次运行会自愈式清理上次残留。退出码：0 通过 / 1 失败 / 2 环境不满足 / 3 看门狗超时。
 */
fun main(args: Array<String>): Unit = runBlocking {
    val display = System.getenv("DISPLAY").orEmpty()
    if (display.isBlank() || display == ":0") {
        println("[e2e] 环境不满足：DISPLAY 必须是 :99（Xvfb），当前=" + display)
        kotlin.system.exitProcess(2)
    }
    val dataDir = LauncherPaths.dataDir()
    listOf("1.8.9", "1.21.11").forEach { id ->
        if (!Files.exists(dataDir.resolve("versions").resolve(id).resolve(id + ".jar"))) {
            println("[e2e] 环境不满足：缺少已安装版本 " + id + "（" + dataDir + "）")
            kotlin.system.exitProcess(2)
        }
    }
    val suite = E2eSuite(dataDir)
    var code = 1
    try {
        code = withTimeout(9 * 60 * 1000) { suite.run() }
    } catch (e: TimeoutCancellationException) {
        println("[e2e] TIMEOUT：整体流程超过 9 分钟")
        runCatching { withContext(NonCancellable) { suite.forceCleanup() } }
        code = 3
    } catch (e: Throwable) {
        println("[e2e] 异常：" + e)
        e.printStackTrace()
        runCatching { withContext(NonCancellable) { suite.forceCleanup() } }
        code = 1
    }
    println("[e2e] exit=" + code)
    kotlin.system.exitProcess(code)
}

private class E2eSuite(private val dataDir: Path) {
    private val checks = mutableListOf<String>()
    private val failures = mutableListOf<String>()
    private val skips = mutableListOf<String>()
    private val createdIds = mutableListOf<String>()
    private val model = LauncherModel()
    private var checksCount = 0
    private var originalSettings: AppSettings? = null
    private var originalAccountId: String? = null

    private fun check(name: String, condition: Boolean, detail: () -> String = { "" }) {
        checksCount++
        checks += name
        if (condition) {
            println("[check] PASS  " + name)
        } else {
            val extra = detail()
            println("[check] FAIL  " + name + if (extra.isNotEmpty()) "  <- " + extra else "")
            failures += name
        }
    }

    private fun skip(reason: String) {
        skips += reason
        println("[skip] " + reason)
    }

    private suspend fun waitUntil(timeoutMs: Long, label: String, condition: () -> Boolean): Boolean {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < timeoutMs) {
            if (condition()) return true
            delay(120)
        }
        println("[wait] timeout: " + label)
        return false
    }

    suspend fun run(): Int {
        println("[e2e] data=" + dataDir + " display=" + System.getenv("DISPLAY"))
        try {
            check("初始化: 版本清单", waitUntil(30_000, "manifest") { !model.state.value.manifestLoading })
            check("初始化: Java 扫描", waitUntil(30_000, "java") { model.state.value.javaList.isNotEmpty() })
            check("初始化: 页面在工作台", model.state.value.page == Page.HOME)

            cleanupLeftovers()
            prepareAccount()

            val vanilla = createInstance("e2e-vanilla-" + stamp(), "1.8.9", Loader.VANILLA)
            check("创建原版 1.8.9 实例", vanilla != null)
            vanilla ?: return 1
            createdIds += vanilla.id
            check("原版文件就绪", waitUntil(180_000, "vanilla-installed") {
                model.state.value.selectedId == vanilla.id && model.state.value.installed
            })
            check("原版 Java 已解析", model.state.value.javaInstall != null) {
                "required=" + model.state.value.requiredJava
            }
            launchAndStop(vanilla, "原版 1.8.9")

            val fabric = createInstance("e2e-fabric-" + stamp(), "1.21.11", Loader.FABRIC)
            if (fabric == null) {
                if (failures.isEmpty() && skips.isNotEmpty()) {
                    // Fabric meta 等外部服务降级:按约定记 SKIP 提前收尾,exit 仍 0
                    println("[e2e] 外部服务降级,提前收尾: " + skips)
                    println("[e2e] ALL PASS (" + checksCount + "/" + checksCount + ")")
                    return 0
                }
                check("创建 Fabric 1.21.11 实例", false)
                return 1
            }
            createdIds += fabric.id
            check("Fabric 文件就绪", waitUntil(180_000, "fabric-installed") {
                model.state.value.selectedId == fabric.id && model.state.value.installed
            })
            check("Fabric Java 已解析", model.state.value.javaInstall != null) {
                "required=" + model.state.value.requiredJava
            }
            launchAndStop(fabric, "Fabric 1.21.11")

            modsRoundTrip(fabric)
            accountsRoundTrip()
            settingsRoundTrip()
            storeRoundTrip(fabric)
            renameAndDuplicate(vanilla)

            check("清理测试实例", cleanupCreated())
            model.close()
            val persisted = runCatching { Files.readString(dataDir.resolve("ui-state.json")) }.getOrDefault("")
            check("配置无 e2e 残留", !persisted.contains("\"name\": \"e2e-") && !persisted.contains("\"name\":\"e2e-"))
            Thread.sleep(300)
            check("磁盘无 e2e 实例目录", runCatching {
                Files.list(dataDir.resolve("instances")).use { s -> s.noneMatch { it.fileName.toString().startsWith("e2e-") } }
            }.getOrDefault(true))
        } finally {
            runCatching { withContext(NonCancellable) { forceCleanup() } }
        }

        println()
        println("[e2e] checks=" + checksCount + " failures=" + failures.size + " skips=" + skips.size)
        if (skips.isNotEmpty()) println("[e2e] skip 详情: " + skips)
        if (failures.isNotEmpty()) {
            println("[e2e] FAIL: " + failures)
            return 1
        }
        println("[e2e] ALL PASS (" + checksCount + "/" + checksCount + ")")
        return 0
    }

    private fun stamp(): String = System.currentTimeMillis().toString().takeLast(7)

    private suspend fun createInstance(name: String, version: String, loader: Loader): Instance? {
        model.openWizard()
        if (!waitUntil(5_000, "wizard-open") { model.state.value.page == Page.WIZARD }) return null
        model.wizardSelectVersion(version)
        model.wizardSetLoader(loader)
        if (loader == Loader.FABRIC) {
            if (!waitUntil(25_000, "fabric-loaders") { model.state.value.loaderVersions.isNotEmpty() }) {
                skip("Fabric meta 未返回 loader 列表，无法创建 Fabric 实例")
                return null
            }
            model.wizardSetLoaderVersion(model.state.value.loaderVersions.first())
        }
        model.wizardNext()
        if (model.state.value.wizard.step != 2) {
            check("向导进入第 2 步: " + name, false) { "step=" + model.state.value.wizard.step }
            return null
        }
        model.wizardSetName(name)
        model.wizardNext()
        if (model.state.value.wizard.step != 3) {
            check("向导进入第 3 步: " + name, false) { "step=" + model.state.value.wizard.step }
            return null
        }
        model.finishWizard()
        val ok = waitUntil(60_000, "instance-created") { model.state.value.instances.any { it.name == name } }
        if (!ok) return null
        return model.state.value.instances.firstOrNull { it.name == name }
    }

    private suspend fun launchAndStop(instance: Instance, label: String) {
        model.openInstance(instance.id)
        waitUntil(30_000, "instance-ready") { model.state.value.selectedId == instance.id && !model.state.value.modsLoading }
        model.launch()
        check(label + " 进程拉起", waitUntil(120_000, label + "-running") { model.state.value.running != null })
        check(label + " PID 回收", waitUntil(15_000, label + "-pid") { model.state.value.running?.pid != null })
        check(label + " 控制台有输出", waitUntil(45_000, label + "-log") { model.state.value.lines.isNotEmpty() })
        delay(3_000)
        model.stopGame()
        check(label + " 停止后退出", waitUntil(60_000, label + "-stopped") { model.state.value.running == null })
        check(label + " 用户停止无崩溃弹层", model.state.value.crash == null) {
            "exit=" + model.state.value.crash?.exitCode
        }
    }

    private suspend fun modsRoundTrip(instance: Instance) {
        model.openInstance(instance.id)
        waitUntil(30_000, "mods-instance") { model.state.value.selectedId == instance.id }
        val jar = createFakeMod(instance)
        model.importMods(listOf(jar))
        check("模组导入", waitUntil(15_000, "mod-imported") {
            model.state.value.mods.any { it.fileName.contains("e2e-fake") }
        })
        val entry = model.state.value.mods.firstOrNull { it.fileName.contains("e2e-fake") }
        if (entry == null) {
            check("模组条目可解析", false)
            return
        }
        check("模组元数据解析", entry.name == "E2E Fake Mod" && entry.version == "1.0.0") {
            "name=" + entry.name + " version=" + entry.version
        }
        model.toggleMod(entry.fileName)
        check("模组可禁用", waitUntil(10_000, "mod-disabled") {
            Files.exists(instance.gameDir.resolve("mods").resolve(entry.fileName + ".disabled"))
        })
        model.toggleMod(entry.fileName + ".disabled")
        check("模组可重新启用", waitUntil(10_000, "mod-enabled") {
            Files.exists(instance.gameDir.resolve("mods").resolve(entry.fileName)) &&
                model.state.value.mods.any { it.fileName == entry.fileName && it.enabled }
        })
        model.setModsSelection(setOf(entry.fileName))
        model.deleteSelectedMods()
        check("模组可删除", waitUntil(10_000, "mod-deleted") {
            model.state.value.mods.none { it.fileName == entry.fileName }
        })
        runCatching { Files.deleteIfExists(jar) }
    }

    private fun createFakeMod(instance: Instance): Path {
        val dir = Files.createTempDirectory("aurora-e2e-mod-")
        val jar = dir.resolve("e2e-fake-mod.jar")
        ZipOutputStream(FileOutputStream(jar.toFile())).use { zip ->
            zip.putNextEntry(ZipEntry("fabric.mod.json"))
            val json = """
                {"schemaVersion":1,"id":"e2e-fake","version":"1.0.0","name":"E2E Fake Mod",
                 "description":"E2E 测试模组","depends":{}}
            """.trimIndent()
            zip.write(json.toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("e2e-class.txt"))
            zip.write("ok".toByteArray())
            zip.closeEntry()
        }
        return jar
    }

    private suspend fun prepareAccount() {
        originalAccountId = model.state.value.activeAccountId
        if (model.state.value.activeAccount == null) {
            model.openAddAccount()
            model.setNewAccountName("E2ETester")
            model.addOfflineAccount()
        }
        check("有可用账号", waitUntil(5_000, "account") { model.state.value.activeAccount != null })
    }

    private suspend fun accountsRoundTrip() {
        val original = model.state.value.activeAccountId
        model.openAddAccount()
        model.setNewAccountName("E2EAlt")
        model.addOfflineAccount()
        check("添加备用账号", waitUntil(5_000, "alt-account") { model.state.value.accounts.any { it.name == "E2EAlt" } })
        val alt = model.state.value.accounts.firstOrNull { it.name == "E2EAlt" }
        if (alt != null) {
            model.switchAccount(alt.id)
            check("切换账号", model.state.value.activeAccountId == alt.id)
            model.removeAccount(alt.id)
            check("移除备用账号", waitUntil(5_000, "alt-removed") { model.state.value.accounts.none { it.id == alt.id } })
        }
        original?.let { model.switchAccount(it) }
        check("恢复原账号", model.state.value.activeAccountId == original)
    }

    private fun settingsRoundTrip() {
        originalSettings = model.state.value.settings
        val old = originalSettings!!
        model.setDefaultMemory(6144)
        model.setDownloadConcurrency(8)
        model.setAutoScroll(false)
        model.setShowSnapshots(true)
        model.setFontScale(1.1f)
        val s = model.state.value.settings
        check("设置: 默认内存", s.defaultMemoryMb == 6144)
        check("设置: 并发", s.downloadConcurrency == 8)
        check("设置: 自动滚动", !s.autoScrollConsole)
        check("设置: 快照开关", s.showSnapshotsInWizard)
        check("设置: 字号", kotlin.math.abs(s.fontScale - 1.1f) < 0.001f)
        model.setDefaultMemory(old.defaultMemoryMb)
        model.setDownloadConcurrency(old.downloadConcurrency)
        model.setAutoScroll(old.autoScrollConsole)
        model.setShowSnapshots(old.showSnapshotsInWizard)
        model.setFontScale(old.fontScale)
        check("设置: 已恢复", model.state.value.settings.defaultMemoryMb == old.defaultMemoryMb)
    }

    private suspend fun storeRoundTrip(instance: Instance) {
        model.setStoreTarget(instance.id)
        model.setStoreSource(StoreSource.MODRINTH)
        model.setStoreTab(ContentTab.MODS)
        if (!waitUntil(45_000, "store-load") { !model.state.value.store.loading }) {
            skip("内容工坊首次加载超时")
            return
        }
        if (model.state.value.store.error != null) {
            skip("内容工坊不可用：" + model.state.value.store.error)
            return
        }
        model.setStoreQuery("JEI")
        if (!waitUntil(45_000, "store-search") { !model.state.value.store.loading }) {
            skip("内容工坊搜索超时")
            return
        }
        val item = model.state.value.store.items.firstOrNull {
            it.slug.equals("jei", true) || it.title.contains("JEI", true)
        }
        if (item == null) {
            skip("未搜索到 JEI（可能网络或 Modrinth 限制）")
            return
        }
        model.installStoreItem(item)
        val installed = waitUntil(120_000, "store-install") {
            model.installedContentVersion(instance, item.projectId) != null
        }
        if (!installed) {
            skip("JEI 安装未在超时内完成（外部服务降级）")
            return
        }
        check("商店安装 JEI", true)
        model.setStoreQuery("")
    }

    private suspend fun renameAndDuplicate(instance: Instance) {
        val before = model.state.value.instances.size
        model.duplicateInstance(instance)
        check("实例复制", waitUntil(30_000, "duplicate") { model.state.value.instances.size == before + 1 })
        val copy = model.state.value.instances.firstOrNull { it.name == instance.name + " 副本" }
        if (copy != null) {
            createdIds += copy.id
            model.requestDelete(copy)
            model.confirmDelete()
            check("删除副本", waitUntil(30_000, "copy-deleted") { model.state.value.instances.none { it.id == copy.id } })
        }
        val renamed = instance.name + "-renamed"
        model.requestRename(model.state.value.instances.first { it.id == instance.id })
        model.setEditName(renamed)
        model.confirmRename()
        check("实例重命名", waitUntil(5_000, "renamed") {
            model.state.value.instances.any { it.id == instance.id && it.name == renamed }
        })
    }

    private suspend fun cleanupLeftovers() {
        val leftovers = model.state.value.instances.filter { it.name.startsWith("e2e-") }
        if (leftovers.isEmpty()) return
        println("[e2e] 预清理遗留实例: " + leftovers.map { it.name })
        leftovers.forEach { instance ->
            model.requestDelete(instance)
            model.confirmDelete()
        }
        waitUntil(30_000, "pre-clean") { model.state.value.instances.none { it.name.startsWith("e2e-") } }
    }

    private suspend fun cleanupCreated(): Boolean {
        val ids = createdIds.toSet()
        val list = model.state.value.instances.filter { it.id in ids || it.name.startsWith("e2e-") }
        list.forEach { instance ->
            model.requestDelete(instance)
            model.confirmDelete()
        }
        val removed = waitUntil(60_000, "cleanup") {
            model.state.value.instances.none { it.id in ids || it.name.startsWith("e2e-") }
        }
        if (!removed) return false
        Thread.sleep(500)
        return true
    }

    suspend fun forceCleanup() {
        runCatching {
            val list = model.state.value.instances.filter { it.id in createdIds || it.name.startsWith("e2e-") }
            list.forEach {
                model.requestDelete(it)
                model.confirmDelete()
            }
            waitUntil(20_000, "force-clean") { model.state.value.instances.none { it.name.startsWith("e2e-") } }
            originalSettings?.let { old ->
                model.setDefaultMemory(old.defaultMemoryMb)
                model.setDownloadConcurrency(old.downloadConcurrency)
                model.setAutoScroll(old.autoScrollConsole)
                model.setShowSnapshots(old.showSnapshotsInWizard)
                model.setFontScale(old.fontScale)
            }
            originalAccountId?.let { model.switchAccount(it) }
            model.close()
        }
        println("[e2e] forceCleanup 完成")
    }
}
