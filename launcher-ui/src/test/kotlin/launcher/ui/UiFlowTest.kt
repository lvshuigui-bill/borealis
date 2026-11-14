package launcher.ui

import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import launcher.ui.model.*

/**
 * 新版无头 UI 流程测试：只驱动 LauncherModel，不拉起游戏窗口。
 *
 * 覆盖：初始化 → 账号 → 向导创建实例 → 落盘 → 详情页签 → 备注 → 设置 →
 * 控制台 → 内容工坊加载 → 复制/重命名/删除 → 关闭后重读配置。
 *
 * 使用临时数据目录，不触碰 ~/.mc-launcher。
 */
fun main() = runBlocking {
    val failures = mutableListOf<String>()
    var checks = 0
    fun check(name: String, condition: Boolean, detail: () -> String = { "" }) {
        checks++
        if (condition) {
            println("[check] PASS  " + name)
        } else {
            val d = detail()
            println("[check] FAIL  " + name + if (d.isNotEmpty()) "  <- " + d else "")
            failures += name
        }
    }

    fun readConfig(dir: Path): String =
        runCatching { Files.readString(dir.resolve("ui-state.json")) }.getOrDefault("")

    val tempDir = Files.createTempDirectory("aurora-ui-flow-")
    println("[flow] temp=" + tempDir)
    val model = LauncherModel(tempDir, autoPrepareOnCreate = false)
    var finished = false
    try {
        suspend fun waitUntil(timeoutMs: Long, label: String, condition: () -> Boolean): Boolean {
            val start = System.currentTimeMillis()
            while (System.currentTimeMillis() - start < timeoutMs) {
                if (condition()) return true
                delay(100)
            }
            println("[wait] timeout: " + label)
            return false
        }

        check("初始化完成", waitUntil(30_000, "manifest") { !model.state.value.manifestLoading })
        check("页面初始为工作台", model.state.value.page == Page.HOME)

        model.openAddAccount()
        check("打开添加账号弹层", model.state.value.addAccountOpen)
        model.setNewAccountName("FlowTester")
        model.addOfflineAccount()
        val account = model.state.value.activeAccount
        check("离线账号已添加", account?.name == "FlowTester")
        check("添加账号后关闭弹层", !model.state.value.addAccountOpen)

        model.openWizard()
        check("向导已打开", model.state.value.page == Page.WIZARD)
        model.wizardSelectVersion("1.21.11")
        model.wizardSetLoader(Loader.VANILLA)
        check("向导版本已选择", model.state.value.wizard.selectedVersion == "1.21.11")
        model.wizardNext()
        check("向导进入第 2 步", model.state.value.wizard.step == 2)
        model.wizardSetName("Flow Instance")
        model.wizardNext()
        check("向导进入第 3 步", model.state.value.wizard.step == 3)
        model.finishWizard()
        check("实例创建完成", waitUntil(30_000, "instance") {
            model.state.value.instances.any { it.name == "Flow Instance" }
        })
        check("创建后进入详情页", model.state.value.page == Page.DETAIL) { model.state.value.page.name }
        check("配置已落盘", waitUntil(5_000, "config") { readConfig(tempDir).contains("Flow Instance") })

        DetailTab.entries.forEach { tab ->
            model.selectDetailTab(tab)
            check("详情页签: " + tab.label, model.state.value.detailTab == tab)
        }
        model.setNotes("flow notes")
        check("实例备注已保存", model.state.value.selected?.notes == "flow notes")

        val instance = model.state.value.selected!!
        val fakeJar = createFakeMod()
        model.importMods(listOf(fakeJar))
        check("导入模组", waitUntil(10_000, "mod-import") {
            model.state.value.mods.any { it.fileName == "flow-test-mod.jar" }
        })
        model.toggleMod("flow-test-mod.jar")
        check("停用模组", waitUntil(10_000, "mod-disable") {
            Files.exists(instance.gameDir.resolve("mods").resolve("flow-test-mod.jar.disabled"))
        })
        model.toggleMod("flow-test-mod.jar.disabled")
        check("重新启用模组", waitUntil(10_000, "mod-enable") {
            Files.exists(instance.gameDir.resolve("mods").resolve("flow-test-mod.jar")) &&
                model.state.value.mods.any { it.fileName == "flow-test-mod.jar" && it.enabled }
        })
        model.setModsSelection(setOf("flow-test-mod.jar"))
        model.deleteSelectedMods()
        check("删除模组", waitUntil(10_000, "mod-delete") { model.state.value.mods.isEmpty() })
        runCatching { Files.deleteIfExists(fakeJar) }

        model.setDefaultMemory(6144)
        model.setDownloadConcurrency(8)
        model.setAutoScroll(false)
        model.setShowSnapshots(true)
        model.setFontScale(1.1f)
        val settings = model.state.value.settings
        check("默认内存设置", settings.defaultMemoryMb == 6144)
        check("并发下载设置", settings.downloadConcurrency == 8)
        check("自动滚动设置", !settings.autoScrollConsole && !model.state.value.consoleAutoScroll)
        check("快照开关设置", settings.showSnapshotsInWizard)
        check("字号设置", kotlin.math.abs(settings.fontScale - 1.1f) < 0.001f)

        model.setConsoleExpanded(true)
        model.setConsoleTab(ConsoleTab.STDERR)
        model.setConsoleLevel(LogLevel.WARN)
        check("控制台展开", model.state.value.consoleExpanded)
        check("控制台流切换", model.state.value.consoleTab == ConsoleTab.STDERR)
        check("控制台级别切换", model.state.value.consoleLevel == LogLevel.WARN)
        model.clearConsole()
        check("控制台可清空", model.state.value.lines.isEmpty())

        model.setStoreTab(ContentTab.MODS)
        check("内容工坊加载结束", waitUntil(30_000, "store") { !model.state.value.store.loading })
        check("内容工坊有结果或明确错误", model.state.value.store.items.isNotEmpty() || model.state.value.store.error != null)
        model.setStoreSource(StoreSource.MODRINTH)
        model.setStoreQuery("sodium")
        check("内容工坊搜索结束", waitUntil(30_000, "store-search") { !model.state.value.store.loading })

        val original = model.state.value.selected!!
        model.duplicateInstance(original)
        check("实例复制完成", waitUntil(30_000, "duplicate") { model.state.value.instances.size == 2 })
        val copy = model.state.value.instances.first { it.id != original.id }
        model.requestRename(copy)
        model.setEditName("Renamed Copy")
        model.confirmRename()
        check("实例重命名", waitUntil(5_000, "rename") { model.state.value.instances.any { it.id == copy.id && it.name == "Renamed Copy" } })
        model.requestDelete(model.state.value.instances.first { it.id == copy.id })
        model.confirmDelete()
        check("实例删除完成", waitUntil(30_000, "delete") { model.state.value.instances.size == 1 })

        model.setDefaultMemory(4096)
        model.setDownloadConcurrency(12)
        model.setAutoScroll(true)
        model.setShowSnapshots(false)
        model.setFontScale(1.0f)

        model.close()
        finished = true
        val persisted = readConfig(tempDir)
        check("关闭后配置保留实例", persisted.contains("Flow Instance"))
        check("关闭后配置保留账号", persisted.contains("FlowTester"))
    } catch (e: Throwable) {
        println("[flow] exception: " + e)
        e.printStackTrace()
        failures += "exception: " + e.message
    } finally {
        if (!finished) {
            runCatching { model.close() }
        }
        runCatching {
            Files.walk(tempDir).use { walk ->
                walk.sorted(Comparator.reverseOrder()).forEach { runCatching { Files.deleteIfExists(it) } }
            }
        }
    }

    println()
    if (failures.isNotEmpty()) {
        println("[flow] FAIL " + failures.size + "/" + checks + ": " + failures)
        kotlin.system.exitProcess(1)
    }
    println("[flow] ALL PASS (" + checks + "/" + checks + ")")
}

private fun createFakeMod(): Path {
    val dir = Files.createTempDirectory("aurora-flow-mod-")
    val jar = dir.resolve("flow-test-mod.jar")
    ZipOutputStream(FileOutputStream(jar.toFile())).use { zip ->
        zip.putNextEntry(ZipEntry("fabric.mod.json"))
        zip.write("""{"schemaVersion":1,"id":"flow-test","version":"1.0.0","name":"Flow Test Mod","description":"flow","depends":{}}""".toByteArray())
        zip.closeEntry()
    }
    return jar
}
