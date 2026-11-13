package launcher.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import launcher.ui.model.DetailTab
import launcher.ui.model.Page

/**
 * 无头 UI 冒烟测试：只驱动与界面按钮相同的 Model API，不启动游戏。
 *
 * 覆盖：初始化 → 实例载入 → 页面切换 → 控制台/托盘开关 → 实例详情各 Tab →
 * 向导打开/关闭 → 设置。运行：./gradlew :launcher-ui:uiFlowTest
 */
fun main() = runBlocking {
    val model = LauncherModel()
    val stateJob = launch(Dispatchers.Default) {
        var last = ""
        model.state.collect { s ->
            val line = "[state] page=${s.page} instances=${s.instances.size} selected=${s.selected?.name ?: "-"} " +
                "manifest=${s.manifest.size} java=${s.javaInstall?.major ?: "-"} installed=${s.installed} " +
                "mods=${s.mods.size} busy=${s.busy?.kind ?: "-"} err=${s.error ?: "-"}"
            if (line != last) {
                println(line)
                last = line
            }
        }
    }

    println("[flow] 等待初始化（清单 + 实例 + Java 扫描）…")
    delay(8_000)
    println("[flow] 初始化后: ${model.state.value.instances.size} 个实例, ${model.state.value.manifest.size} 个版本")

    val inst = model.state.value.selected
    if (inst == null) {
        println("[flow] 没有实例，打开向导")
        model.openWizard()
        delay(1_500)
        println("[flow] wizard step=${model.state.value.wizard.step} version=${model.state.value.wizard.selectedVersion}")
        model.closeWizard()
    } else {
        println("[flow] 打开实例 ${inst.name}")
        model.openInstance(inst.id, DetailTab.MODS)
        delay(2_000)
        DetailTab.entries.forEach { tab ->
            model.selectDetailTab(tab)
            delay(500)
            println("[flow] tab=${tab.label} ok")
        }
    }

    model.openPage(Page.STORE)
    delay(2_500)
    println("[flow] store tab=${model.state.value.store.tab} items=${model.state.value.store.items.size} err=${model.state.value.store.error ?: "-"}")
    model.openPage(Page.SETTINGS)
    delay(800)
    model.setConsoleExpanded(true)
    model.setTrayOpen(true)
    delay(500)
    model.setConsoleExpanded(false)
    model.setTrayOpen(false)
    model.openPage(Page.HOME)
    delay(800)

    println("[flow] 最终: page=${model.state.value.page} running=${model.state.value.running != null} crash=${model.state.value.crash != null}")
    stateJob.cancel()
    model.close()
}
