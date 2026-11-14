package launcher.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import launcher.ui.model.LaunchState
import launcher.ui.model.Page
import java.nio.file.Files

/**
 * 玩家完整使用流程模拟（最终测试 / final test）。
 *
 * 以真实玩家的第一次使用旅程为脚本，通过**与界面按钮相同的 Model API** 驱动：
 *
 *   1. 打开应用            → 初始化（清单 / 实例 / 账号）
 *   2. 浏览实例列表         → 首页 → 实例页
 *   3. 向导创建 1.8.9 实例   → 选版本 → 命名 → 完成（文件校验幂等复用本机已装版本）
 *   4. 等待文件就绪 + Java 解析 → 启动按钮 S5_READY
 *   5. 点击开始            → 真实游戏进程拉起（需 X 显示，推荐 Xvfb :99）
 *   6. 观察游戏控制台输出    → 证明游戏真正跑起来
 *   7. 停止游戏            → 优雅 SIGTERM，退出码回收，无崩溃报告
 *   8. 清理                → 删除本 E2E 自建实例（不碰共享游戏文件与其他用户实例）
 *
 * 前置条件：
 *   - DISPLAY 已设置（如 :99；:0 是用户真实桌面，禁止使用）
 *   - 数据目录已安装 1.8.9（本机 ~/.mc-launcher 满足；否则会自动走完整下载，耗时较长）
 *
 * 运行：./gradlew :launcher-ui:playerE2E
 * 退出码：0 = 全部通过；1 = 有断言失败；2 = 环境不满足。
 */
fun main() = runBlocking {
    val display = System.getenv("DISPLAY")
    if (display.isNullOrBlank()) {
        System.err.println("[e2e] 缺少 DISPLAY：游戏需要 X 显示（请设置 DISPLAY=:99 等虚拟显示）")
        System.exit(2)
    }
    if (display.trimEnd(':') == "0") {
        System.err.println("[e2e] 禁止在 :0（用户真实桌面）上运行 E2E")
        System.exit(2)
    }

    val failures = mutableListOf<String>()
    var checks = 0
    fun check(name: String, cond: Boolean, detail: () -> String = { "" }) {
        checks++
        if (cond) println("[e2e] PASS  $name")
        else {
            val d = detail()
            println("[e2e] FAIL  $name${if (d.isNotEmpty()) "  ← $d" else ""}")
            failures += name
        }
    }

    suspend fun waitUntil(timeoutMs: Long, cond: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (cond()) return true
            delay(250)
        }
        return cond()
    }

    println("[e2e] ===== 玩家完整流程 E2E 开始（DISPLAY=$display） =====")

    println("[e2e] 1/8 打开应用")
    val model = LauncherModel()
    val okInit = waitUntil(60_000) {
        val s = model.state.value
        s.manifest.size > 100 && s.instances.isNotEmpty() && s.activeAccount != null && s.error == null
    }
    check(
        "初始化完成（清单+实例+账号）",
        okInit,
        { "manifest=${model.state.value.manifest.size} instances=${model.state.value.instances.size} err=${model.state.value.error}" },
    )

    println("[e2e] 2/8 浏览实例列表")
    model.openPage(Page.INSTANCES)
    delay(300)
    check("进入实例页", model.state.value.page == Page.INSTANCES) { "page=${model.state.value.page}" }

    println("[e2e] 3/8 向导创建 1.8.9 实例")
    val e2eName = "e2e-final-${System.currentTimeMillis() % 1_000_000}"
    model.openWizard()
    delay(300)
    model.wizardSelectVersion("1.8.9")
    check("向导选中版本 1.8.9", model.state.value.wizard.selectedVersion == "1.8.9")
    model.wizardNext()          // step1 → step2（默认名/默认目录）
    model.wizardSetName(e2eName)
    model.wizardNext()          // step2 → step3
    model.wizardNext()          // step3 → finishWizard（创建 + 后台文件校验）
    delay(500)
    val s1 = model.state.value
    val e2eInst = s1.selected
    check(
        "实例已创建并选中",
        e2eInst != null && e2eInst.name == e2eName && e2eInst.versionId == "1.8.9",
        { "selected=${e2eInst?.name}/${e2eInst?.versionId} page=${s1.page}" },
    )

    // 1.8.9 无 Fabric 加载器：即使从 Fabric 实例继承默认值，模型也必须回退原版
    // （否则该实例永远加载失败、启动按钮永久置灰——finishWizard 的修复点）。
    // 回退发生在后台 opJob 的 Fabric API 调用之后，需要等待。
    val okLoader = waitUntil(60_000) {
        model.state.value.selected?.loader != launcher.ui.model.Loader.FABRIC
    }
    check(
        "无 Fabric 加载器的版本已回退原版",
        okLoader,
        { "loader=${model.state.value.selected?.loader} loaderVersion=${model.state.value.selected?.loaderVersion}" },
    )

    println("[e2e] 4/8 等待文件就绪 + Java 解析")
    val okInstalled = waitUntil(180_000) {
        val s = model.state.value
        s.selected?.name == e2eName && s.installed && s.busy == null && s.error == null
    }
    check("游戏文件就绪（幂等校验）", okInstalled) {
        "installed=${model.state.value.installed} busy=${model.state.value.busy?.kind} status=${model.state.value.status} error=${model.state.value.error}"
    }
    val okReady = waitUntil(60_000) { model.state.value.launchState == LaunchState.S5_READY }
    check("启动按钮 S5_READY", okReady) {
        "launchState=${model.state.value.launchState} requiredJava=${model.state.value.requiredJava} matched=${model.state.value.javaInstall?.major}"
    }

    println("[e2e] 5/8 点击开始（真实游戏进程）")
    model.launch()
    val okRunning = waitUntil(120_000) {
        model.state.value.running?.pid != null && model.state.value.error == null
    }
    check("游戏进程已拉起（pid 已知）", okRunning) {
        "running=${model.state.value.running} status=${model.state.value.status} busy=${model.state.value.busy?.kind} error=${model.state.value.error}"
    }
    val logFile = model.state.value.running?.logFile
    if (logFile != null) println("[e2e]     日志: $logFile")

    println("[e2e] 6/8 等待游戏真实输出")
    val okLines = waitUntil(90_000) {
        model.state.value.lines.any {
            it.text.contains("Minecraft", ignoreCase = true) || it.text.contains("LWJGL", ignoreCase = true) ||
                it.text.contains("Setting user") || it.text.contains("Preparing start") ||
                it.text.contains("Backend library: glfw")
        }
    }
    check("游戏控制台出现启动输出", okLines) { "lines=${model.state.value.lines.size}" }
    model.state.value.lines.takeLast(6).forEach { println("[e2e]     | ${it.text}") }

    println("[e2e] 7/8 停止游戏（优雅停止）")
    model.stopGame()
    val okStopped = waitUntil(90_000) {
        model.state.value.running == null && model.state.value.exitCode != null
    }
    check("游戏已停止且退出码回收", okStopped) {
        "running=${model.state.value.running} exit=${model.state.value.exitCode}"
    }
    check("无崩溃报告（正常停止路径）", model.state.value.crash == null) { "crash=${model.state.value.crash}" }
    check("状态显示已停止", model.state.value.status?.contains("已停止") == true) { "status=${model.state.value.status}" }
    if (logFile != null && Files.exists(logFile)) {
        val logTail = Files.readAllLines(logFile).takeLast(5)
        logTail.forEach { println("[e2e]     | $it") }
        check("日志文件已写盘", logTail.isNotEmpty())
    }

    println("[e2e] 8/8 清理 E2E 实例")
    e2eInst?.let { inst ->
        model.requestDelete(inst)
        model.confirmDelete()
        val okDeleted = waitUntil(20_000) { model.state.value.instances.none { i -> i.id == inst.id } }
        check("实例从列表移除", okDeleted)
        var disk = true
        val diskDeadline = System.currentTimeMillis() + 10_000
        while (Files.exists(inst.gameDir) && System.currentTimeMillis() < diskDeadline) delay(250)
        disk = !Files.exists(inst.gameDir)
        check("实例目录已从磁盘删除", disk) { inst.dir }
    }

    model.close()
    println()
    if (failures.isNotEmpty()) {
        println("[e2e] FAIL ${failures.size}/$checks → $failures")
        System.exit(1)
    }
    println("[e2e] ALL PASS ($checks/$checks) — 玩家完整流程健康")
}
