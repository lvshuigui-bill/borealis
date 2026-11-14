package launcher.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import launcher.ui.model.DetailTab
import launcher.ui.model.LaunchState
import launcher.ui.model.Page

/**
 * 无头 UI 冒烟测试：驱动与界面按钮相同的 Model API，不启动游戏。
 *
 * 覆盖：初始化 → 实例载入 → 页面切换 → 控制台/托盘开关 → 实例详情各 Tab →
 * 商店/设置 → 终态断言。运行：./gradlew :launcher-ui:uiFlowTest
 *
 * 与旧版的区别：每个关键状态都有断言，任一失败 → 退出码 1（可作 CI 门禁）。
 */
fun main() = runBlocking {
    val failures = mutableListOf<String>()
    var checks = 0
    fun check(name: String, cond: Boolean, detail: () -> String = { "" }) {
        checks++
        if (cond) println("[check] PASS  $name")
        else {
            val d = detail()
            println("[check] FAIL  $name${if (d.isNotEmpty()) "  ← $d" else ""}")
            failures += name
        }
    }

    val model = LauncherModel()
    val stateJob = launch(Dispatchers.Default) {
        var last = ""
        model.state.collect { s ->
            val line = "[state] page=${s.page} instances=${s.instances.size} selected=${s.selected?.name ?: "-"} " +
                "manifest=${s.manifest.size} java=${s.javaInstall?.major ?: "-"} installed=${s.installed} " +
                "busy=${s.busy?.kind ?: "-"} err=${s.error ?: "-"}"
            if (line != last) {
                println(line)
                last = line
            }
        }
    }

    println("[flow] 等待初始化（清单 + 实例 + Java 扫描）…")
    delay(10_000)
    run {
        val s = model.state.value
        check("初始化: 清单已加载", s.manifestLoading == false && s.manifest.size > 100) { "manifest=${s.manifest.size}" }
        check("初始化: 至少 1 个实例", s.instances.isNotEmpty()) { "instances=${s.instances.size}" }
        check("初始化: 有选中实例", s.selected != null)
        check("初始化: 有活动账号", s.activeAccount != null)
        check("初始化: 无错误", s.error == null) { "error=${s.error}" }
    }

    val inst = model.state.value.selected
    if (inst == null) {
        println("[flow] 没有实例，打开向导")
        model.openWizard()
        delay(1_500)
        check("向导已打开", model.state.value.wizard.step >= 1) { "page=${model.state.value.page}" }
        model.closeWizard()
        delay(500)
        check("关闭向导回到实例页", model.state.value.page == Page.INSTANCES)
    } else {
        println("[flow] 打开实例 ${inst.name}")
        model.openInstance(inst.id, DetailTab.MODS)
        delay(3_000)
        check("进入详情页", model.state.value.page == Page.DETAIL) { "page=${model.state.value.page}" }
        DetailTab.entries.forEach { tab ->
            model.selectDetailTab(tab)
            delay(500)
            check("切换 Tab: ${tab.label}", model.state.value.detailTab == tab) { "detailTab=${model.state.value.detailTab}" }
        }
        model.backToInstances()
        delay(300)
        check("返回实例页", model.state.value.page == Page.INSTANCES)
    }

    model.openPage(Page.STORE)
    delay(3_000)
    run {
        val st = model.state.value.store
        check("商店: 加载结束", st.loading == false) { "loading=${st.loading} items=${st.items.size} err=${st.error}" }
        check("商店: 有结果或有明确错误", st.items.isNotEmpty() || st.error != null) { "items=${st.items.size} err=${st.error}" }
    }
    model.openPage(Page.SETTINGS)
    delay(800)
    check("设置页已打开", model.state.value.page == Page.SETTINGS)
    model.setConsoleExpanded(true)
    model.setTrayOpen(true)
    delay(300)
    check("控制台展开", model.state.value.consoleExpanded)
    check("托盘展开", model.state.value.trayOpen)
    model.setConsoleExpanded(false)
    model.setTrayOpen(false)
    model.openPage(Page.HOME)
    delay(800)
    run {
        val s = model.state.value
        check("回到首页", s.page == Page.HOME) { "page=${s.page}" }
        check("控制台/托盘已收起", !s.consoleExpanded && !s.trayOpen)
        check("无残留 busy", s.busy == null) { "busy=${s.busy?.kind}" }
        check("游戏未运行", s.running == null)
        check("无崩溃报告", s.crash == null)
        check(
            "启动按钮处于稳定态",
            s.launchState in setOf(
                LaunchState.S0_NO_ACCOUNT, LaunchState.S1_NO_INSTANCE,
                LaunchState.S4_MISSING_JAVA, LaunchState.S5_READY, LaunchState.S7_CRASHED,
            ),
        ) { "launchState=${s.launchState}" }
    }

    println("[flow] 最终: page=${model.state.value.page} running=${model.state.value.running != null} crash=${model.state.value.crash != null}")
    stateJob.cancel()
    model.close()

    println()
    if (failures.isNotEmpty()) {
        println("[flow] FAIL ${failures.size}/$checks: $failures")
        System.exit(1)
    }
    println("[flow] ALL PASS ($checks/$checks)")
}
