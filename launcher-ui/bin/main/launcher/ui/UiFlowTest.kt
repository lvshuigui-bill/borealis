package launcher.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * 无头 UI 流程测试：驱动 [LauncherModel] 走完整的
 * 初始化 → 自动选中 → selectVersion → install → launch → killGame 链路。
 *
 * 用途：Wayland 会话中无法对 Xwayland 窗口做输入注入（XTEST 不桥接、
 * /dev/uinput 无权限），因此用与界面按钮完全相同的 Model API 做端到端验证，
 * 配合 portal 截图验证渲染。
 *
 * 运行：./gradlew :launcher-ui:uiFlowTest  （-PuiFlowArgs=1.21.11 可选）
 */
fun main(args: Array<String>) {
    runBlocking {
        val model = LauncherModel()
        val target = args.firstOrNull() ?: "1.21.11"

        val stateJob = launch(Dispatchers.Default) {
            var last = ""
            model.state.collect { s ->
                val line = "[state] selected=${s.selected} info=${s.info?.id ?: "-"} " +
                    "java=${s.javaInstall?.major ?: "-"} installed=${s.installed} " +
                    "busy=${s.busy ?: "-"} progress=${s.progress?.let { "${it.finished}/${it.total}" } ?: "-"} " +
                    "exit=${s.exitCode ?: "-"} err=${s.error ?: "-"}"
                if (line != last) {
                    println(line)
                    last = line
                }
            }
        }

        println("[flow] 等待初始化（清单拉取 + 自动选中最新正式版）...")
        delay(10_000)

        println("[flow] selectVersion($target)")
        model.selectVersion(target)
        delay(10_000)

        println("[flow] install()")
        model.install()
        repeat(150) {
            val s = model.state.value
            if ((s.installed || s.error != null) && s.busy == null) return@repeat
            delay(2_000)
        }
        println("[flow] install 阶段结束, installed=${model.state.value.installed}, status=${model.state.value.status}")

        println("[flow] launch()")
        model.launch()
        delay(20_000)
        println("[flow] 游戏运行中，20s 后 killGame()")

        model.killGame()
        repeat(60) {
            if (model.state.value.exitCode != null) return@repeat
            delay(2_000)
        }
        println("[flow] 最终: exit=${model.state.value.exitCode}, status=${model.state.value.status}")

        stateJob.cancel()
        model.close()
    }
}
