package launcher.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import launcher.ui.model.ContentTab
import launcher.ui.model.LaunchState
import launcher.ui.model.Loader
import launcher.ui.model.Page
import launcher.ui.model.TaskStatus
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.Comparator
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONObject

/**
 * 玩家完整流程 E2E —— 全功能版（最终测试 / final test）。
 *
 * 以**与界面按钮相同的 Model API** 模拟玩家旅程，覆盖全部可在无头/Xvfb 环境测试的功能：
 *
 *  1.  打开应用 → 初始化（清单/实例/账号）+ 自愈式预清理上次残留的 e2e 实例
 *  2.  浏览实例列表
 *  3.  向导创建原版 1.8.9 实例（无 Fabric 加载器的版本 → 自动回退原版断言）
 *  4.  配置持久化验证：创建结果落盘 ui-state.json（防 close 竞态丢最后一次变更）
 *  5.  文件就绪 + 启动按钮 S5_READY
 *  6.  点击开始 → 真实游戏进程 + 控制台真实输出
 *  7.  停止游戏 → 退出码回收 + 无崩溃报告
 *  8.  实例设置（内存/jvmArgs/备注）：状态 + 切换实例往返 + 磁盘
 *  9.  版本切换 1.8.9 → 1.21.11 → 1.8.9（本机已装，双向幂等）
 * 10.  复制启动命令 → 剪贴板含 -Xmx 与主类
 * 11.  控制台：复制 / 导出文件 / 清空
 * 12.  账号：添加离线账号 / 切换 / 删除
 * 13.  模组：导入 / 禁用(.disabled) / 启用 / 删除（真实磁盘文件）
 * 14.  向导创建 Fabric 1.21.11 实例（加载器版本解析 + Fabric API 安装）
 * 15.  商店：搜索 JEI + 安装模组到 Fabric 实例（网络依赖，Modrinth）
 * 16.  启动 Fabric 游戏 + 控制台输出
 * 17.  停止 Fabric 游戏 + 退出码
 * 18.  实例复制（副本）+ 删除副本
 * 19.  全局设置：默认内存/并发/字号/快照开关（结束前恢复原值）
 * 20.  托盘与任务列表：展开 / 清除
 * 21.  清理：删除本次创建的全部实例（模型层 + 磁盘层双保险）
 * 22.  不变式：配置磁盘无 e2e- 条目、无残留实例目录、数量与基线一致、无残留状态
 *
 * 不在覆盖范围（本环境无法/不宜测试，属设计边界而非遗漏）：
 *   微软 OAuth 登录、.mrpack 整合包安装（大流量下载）、Temurin JRE 自动下载（大流量下载）、
 *   原生文件选择对话框（导入整合包）、崩溃报告对话框与启动失败对话框路径。
 *
 * 外部服务降级模式（meta.fabricmc.net / Modrinth 临时不可用）：
 *   用独立 HTTP 探测（不复用产品客户端）区分环境因素与产品缺陷——
 *   服务健康但模型链路失败 = 硬 FAIL；服务不可用 = 记 SKIP（exit 仍 0）并改走等效覆盖
 *   （Fabric 回退原版启动 + 商店改装资源包），禁止用 SKIP 掩盖产品缺陷。
 *
 * 前置条件：
 *   - DISPLAY 已设置（:99 推荐；:0 是用户真实桌面，禁止使用）
 *   - ~/.mc-launcher 已安装 1.8.9 与 1.21.11，JRE 池有 java8 与 java17（本机满足）
 *
 * 运行：./gradlew :launcher-ui:playerE2E
 * 退出码：0 = 全部通过；1 = 有断言失败；2 = 环境不满足；3 = 看门狗超时（整体卡死，stderr 附状态转储）。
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

    val ts = System.currentTimeMillis()
    val vanillaName = "e2e-v2-$ts"
    val fabricName = "e2e-v2-fabric-$ts"
    val e2eAccName = "e2e-acc-${ts % 1_000_000}" // 账号名限 16 字符

    val failures = mutableListOf<String>()
    val skips = mutableListOf<String>()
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

    /** 外部服务降级专用：该断言因服务端不可用（独立探测证实）而本轮不判定。
     *  服务健康时的失败一律走 check() 硬 FAIL——禁止用 SKIP 掩盖产品缺陷。 */
    fun skip(name: String, reason: String) {
        println("[e2e] SKIP  $name  ← $reason")
        skips += name
    }

    /** 独立于产品客户端的健康探测（新建连接池，避免复用被拖慢的连接）：2xx = 健康。 */
    fun httpProbe(url: String, timeoutSec: Long = 15): Boolean = runCatching {
        val c = java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build()
        val req = java.net.http.HttpRequest.newBuilder(java.net.URI(url))
            .timeout(java.time.Duration.ofSeconds(timeoutSec)).GET().build()
        val code = c.send(req, java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode()
        code in 200..299
    }.getOrDefault(false)

    /** 服务抖动（部分请求超时）时，单次探测会把“网络抖动”误判成“服务健康”；取三次多数。 */
    fun httpProbeStable(url: String): Boolean {
        val hits = (1..3).count { httpProbe(url, timeoutSec = 8) }
        return hits >= 2
    }

    suspend fun waitUntil(timeoutMs: Long, cond: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (cond()) return true
            delay(250)
        }
        return cond()
    }

    // ---- 数据目录直读（配置持久化的地面真值，模型状态之外的独立证据） ----
    val dataDir = Paths.get(System.getProperty("user.home"), ".mc-launcher")
    val configFile = dataDir.resolve("ui-state.json")
    fun configInstanceNames(): List<String> = runCatching {
        val arr = JSONObject(Files.readString(configFile)).optJSONArray("instances") ?: return@runCatching emptyList()
        (0 until arr.length()).map { arr.getJSONObject(it).optString("name") }
    }.getOrDefault(emptyList())
    fun configJson(): JSONObject? = runCatching { JSONObject(Files.readString(configFile)) }.getOrNull()
    fun clipboardText(): String? = runCatching {
        Toolkit.getDefaultToolkit().systemClipboard?.getData(DataFlavor.stringFlavor) as? String
    }.getOrNull()

    var createdDirs = mutableListOf<Path>() // 本次运行创建/复制的实例目录（finally 磁盘兜底用）
    val model = LauncherModel()
    var baselineSettings: launcher.ui.model.AppSettings? = null

    // 看门狗：任何静默卡死（主线程阻塞/协程悬挂）都在 10 分钟到点时转储状态并强杀（exit 3 = 超时），
    // 把"无限挂起"变成可诊断的失败。正常结束路径必须 interrupt 它（睡眠可被中断）。
    val watchdog = Thread {
        try {
            Thread.sleep(10 * 60 * 1000)
        } catch (e: InterruptedException) {
            return@Thread // 正常收尾，不干预
        }
        System.err.println("[e2e] WATCHDOG: 运行超过 10 分钟——转储状态并强制退出")
        runCatching {
            val s = model.state.value
            System.err.println("[e2e] page=${s.page} busy=${s.busy?.kind} running=${s.running?.pid} selected=${s.selected?.name}")
            System.err.println("[e2e] lastLines=" + s.lines.takeLast(5).joinToString(" / ") { it.text })
        }
        Runtime.getRuntime().halt(3)
    }
    watchdog.name = "e2e-watchdog"
    watchdog.start()

    println("[e2e] ===== 玩家完整流程 E2E（全功能版）开始 DISPLAY=$display =====")

    try {
        println("[e2e] 1/22 打开应用 + 预清理残留")
        val okInit = waitUntil(60_000) {
            val s = model.state.value
            s.manifest.size > 100 && s.instances.isNotEmpty() && s.activeAccount != null && s.error == null
        }
        check(
            "初始化完成（清单+实例+账号）",
            okInit,
            { "manifest=${model.state.value.manifest.size} instances=${model.state.value.instances.size} err=${model.state.value.error}" },
        )
        baselineSettings = model.state.value.settings
        // 自愈：删除上次被杀进程遗留的 e2e-* 实例（配置条目 + 磁盘目录，模型层删除）
        model.state.value.instances.filter { it.name.startsWith("e2e-") }.forEach { inst ->
            println("[e2e]     预清理残留实例: ${inst.name}")
            createdDirs.add(inst.gameDir)
            model.requestDelete(inst)
            model.confirmDelete()
            waitUntil(30_000) { model.state.value.instances.none { i -> i.id == inst.id } }
            waitUntil(30_000) { !Files.exists(inst.gameDir) } // 磁盘删除是异步的，等地面真值
        }
        check("无上次残留 e2e 实例", model.state.value.instances.none { it.name.startsWith("e2e-") }) {
            model.state.value.instances.map { it.name }.toString()
        }
        val baselineInstances = model.state.value.instances.size
        val baselineAccounts = model.state.value.accounts.size
        val origAccount = model.state.value.activeAccount!!

        println("[e2e] 2/22 浏览实例列表")
        model.openPage(Page.INSTANCES)
        delay(300)
        check("进入实例页", model.state.value.page == Page.INSTANCES) { "page=${model.state.value.page}" }

        println("[e2e] 3/22 向导创建原版 1.8.9 实例")
        model.openWizard()
        delay(300)
        model.wizardSelectVersion("1.8.9")
        check("向导选中版本 1.8.9", model.state.value.wizard.selectedVersion == "1.8.9")
        model.wizardNext()
        model.wizardSetName(vanillaName)
        model.wizardNext()
        model.wizardNext()
        delay(500)
        val okCreated = waitUntil(10_000) { model.state.value.selected?.name == vanillaName }
        check("实例已创建并选中", okCreated && model.state.value.selected?.versionId == "1.8.9") {
            "selected=${model.state.value.selected?.name}/${model.state.value.selected?.versionId}"
        }
        // 1.8.9 无 Fabric 加载器：即使从 Fabric 实例继承默认值，模型也必须回退原版
        val okLoader = waitUntil(60_000) { model.state.value.selected?.loader != Loader.FABRIC }
        check("无 Fabric 加载器的版本已回退原版", okLoader) {
            "loader=${model.state.value.selected?.loader} loaderVersion=${model.state.value.selected?.loaderVersion}"
        }
        val vanilla = model.state.value.selected ?: error("vanilla 实例缺失")
        createdDirs.add(vanilla.gameDir)

        println("[e2e] 4/22 配置持久化验证（创建落盘）")
        val okPersist = waitUntil(15_000) { configInstanceNames().contains(vanillaName) }
        check("创建结果已写入 ui-state.json", okPersist) { configInstanceNames().toString() }

        println("[e2e] 5/22 等待文件就绪 + Java 解析")
        val okInstalled = waitUntil(180_000) {
            val s = model.state.value
            s.selected?.name == vanillaName && s.installed && s.busy == null && s.error == null
        }
        check("游戏文件就绪（幂等校验）", okInstalled) {
            "installed=${model.state.value.installed} busy=${model.state.value.busy?.kind} status=${model.state.value.status} error=${model.state.value.error}"
        }
        val okReady = waitUntil(60_000) { model.state.value.launchState == LaunchState.S5_READY }
        check("启动按钮 S5_READY", okReady) {
            "launchState=${model.state.value.launchState} requiredJava=${model.state.value.requiredJava} matched=${model.state.value.javaInstall?.major}"
        }

        println("[e2e] 6/22 点击开始（真实游戏进程）")
        model.launch()
        val okRunning = waitUntil(120_000) { model.state.value.running?.pid != null && model.state.value.error == null }
        check("游戏进程已拉起（pid 已知）", okRunning) {
            "running=${model.state.value.running?.pid} status=${model.state.value.status} error=${model.state.value.error}"
        }
        val logFile = model.state.value.running?.logFile
        if (logFile != null) println("[e2e]     日志: $logFile")
        val okLines = waitUntil(90_000) {
            model.state.value.lines.any {
                it.text.contains("Minecraft", true) || it.text.contains("LWJGL", true) ||
                    it.text.contains("Setting user") || it.text.contains("Preparing start") ||
                    it.text.contains("Backend library: glfw")
            }
        }
        check("游戏控制台出现启动输出", okLines) { "lines=${model.state.value.lines.size}" }
        model.state.value.lines.takeLast(4).forEach { println("[e2e]     | ${it.text}") }

        println("[e2e] 7/22 停止游戏（优雅停止）")
        model.stopGame()
        val okStopped = waitUntil(90_000) { model.state.value.running == null && model.state.value.exitCode != null }
        check("游戏已停止且退出码回收", okStopped) {
            "running=${model.state.value.running?.pid} exit=${model.state.value.exitCode}"
        }
        check("无崩溃报告（正常停止路径）", model.state.value.crash == null) { "crash=${model.state.value.crash?.exitCode}" }
        check("状态显示已停止", model.state.value.status?.contains("已停止") == true) { "status=${model.state.value.status}" }

        println("[e2e] 8/22 实例设置：内存/jvmArgs/备注（状态+往返+磁盘）")
        model.selectInstance(vanilla.id)
        delay(300)
        model.updateInstanceSettings(memoryMb = 2048, jvmArgs = "-De2e.arg=1")
        model.setNotes("e2e 备注")
        val okSettings = waitUntil(10_000) {
            val i = model.state.value.selected
            i != null && i.memoryMb == 2048 && i.jvmArgs == "-De2e.arg=1" && i.notes == "e2e 备注"
        }
        check("设置写入（状态）", okSettings) { "mem=${model.state.value.selected?.memoryMb} jvm=${model.state.value.selected?.jvmArgs} notes=${model.state.value.selected?.notes}" }
        // 切换实例再切回：reload 往返
        val other = model.state.value.instances.first { it.id != vanilla.id }
        model.selectInstance(other.id)
        delay(500)
        model.selectInstance(vanilla.id)
        val okRoundTrip = waitUntil(15_000) {
            val i = model.state.value.selected
            i?.id == vanilla.id && i.memoryMb == 2048 && i.notes == "e2e 备注"
        }
        check("设置持久（切换实例往返后仍在）", okRoundTrip) { "mem=${model.state.value.selected?.memoryMb} notes=${model.state.value.selected?.notes}" }
        val okSettingsDisk = waitUntil(15_000) {
            configJson()?.optJSONArray("instances")?.let { arr ->
                (0 until arr.length()).any {
                    val o = arr.getJSONObject(it)
                    o.optString("name") == vanillaName && o.optInt("memoryMb", -1) == 2048
                }
            } ?: false
        }
        check("设置持久（磁盘）", okSettingsDisk)

        println("[e2e] 9/22 版本切换（双向，本机已装）")
        model.switchVersion("1.21.11")
        val okSwitch1 = waitUntil(30_000) {
            val s = model.state.value
            s.selected?.versionId == "1.21.11" && s.installed && s.busy == null && s.error == null
        }
        check("切换到 1.21.11", okSwitch1) { "ver=${model.state.value.selected?.versionId} installed=${model.state.value.installed} error=${model.state.value.error}" }
        model.switchVersion("1.8.9")
        val okSwitch2 = waitUntil(30_000) {
            val s = model.state.value
            s.selected?.versionId == "1.8.9" && s.installed && s.busy == null && s.error == null
        }
        check("切回 1.8.9", okSwitch2) { "ver=${model.state.value.selected?.versionId} installed=${model.state.value.installed} error=${model.state.value.error}" }

        println("[e2e] 10/22 复制启动命令（剪贴板）")
        model.copyLaunchCommand() // 异步构建：含 assetIndex 网络拉取（冷缓存时较慢）
        val okClip = waitUntil(60_000) {
            val c = clipboardText()
            c != null && c.contains("-Xmx2048M") && c.contains("net.minecraft.client.main.Main")
        }
        check("剪贴板含 -Xmx2048M 与 1.8.9 主类", okClip) {
            (clipboardText() ?: "null").take(200)
        }

        println("[e2e] 11/22 控制台：复制/导出/清空")
        model.copyConsole()
        val okCopyConsole = waitUntil(5_000) { !clipboardText().isNullOrBlank() }
        check("控制台复制到剪贴板", okCopyConsole)
        val beforeExport = Files.list(dataDir.resolve("logs")).use { s ->
            s.filter { it.fileName.toString().startsWith("ui-console-") }.toList()
        }
        model.exportConsole()
        val okExport = waitUntil(10_000) {
            Files.list(dataDir.resolve("logs")).use { s ->
                s.filter { it.fileName.toString().startsWith("ui-console-") }.count() > beforeExport.size
            }
        }
        check("控制台导出为文件", okExport) { "before=${beforeExport.size}" }
        model.clearConsole()
        check("控制台清空", model.state.value.lines.isEmpty()) { "lines=${model.state.value.lines.size}" }

        println("[e2e] 12/22 账号：添加/切换/删除")
        model.openAddAccount()
        model.setNewAccountName(e2eAccName)
        model.addOfflineAccount()
        val okAccAdd = waitUntil(5_000) { model.state.value.activeAccount?.name == e2eAccName }
        check("添加离线账号并自动激活", okAccAdd) { "active=${model.state.value.activeAccount?.name} count=${model.state.value.accounts.size}" }
        val e2eAccId = model.state.value.activeAccount?.id
        model.switchAccount(origAccount.id)
        check("切换回原账号", model.state.value.activeAccount?.id == origAccount.id)
        if (e2eAccId != null) model.removeAccount(e2eAccId)
        check("删除账号后数量还原", model.state.value.accounts.size == baselineAccounts) {
            "now=${model.state.value.accounts.size} baseline=$baselineAccounts"
        }

        println("[e2e] 13/22 模组：导入/禁用/启用/删除（真实磁盘文件）")
        model.selectInstance(vanilla.id)
        delay(300)
        val fakeModName = "E2EFakeMod-1.0.0.jar"
        val fakeModDir = Files.createTempDirectory("e2e-mod")
        val fakeMod = fakeModDir.resolve(fakeModName)
        ZipOutputStream(Files.newOutputStream(fakeMod)).use { z ->
            z.putNextEntry(ZipEntry("fabric.mod.json"))
            z.write("""{"id":"e2efake","name":"E2E Fake Mod","version":"1.0.0","depends":{"minecraft":"*"}}""".toByteArray())
            z.closeEntry()
        }
        val modsDir = vanilla.gameDir.resolve("mods")
        model.importMods(listOf(fakeMod))
        val okModImport = waitUntil(30_000) {
            model.state.value.modsLoading == false && model.state.value.mods.any { it.fileName == fakeModName }
        }
        check("模组导入并扫描出元数据", okModImport && model.state.value.mods.any { it.name == "E2E Fake Mod" && it.version == "1.0.0" }) {
            "mods=${model.state.value.mods.map { it.fileName }} loading=${model.state.value.modsLoading}"
        }
        model.setModsSelection(setOf(fakeModName))
        model.setSelectedModsEnabled(false)
        val okModDisable = waitUntil(10_000) { Files.exists(modsDir.resolve(fakeModName + ".disabled")) }
        check("禁用模组（磁盘 .disabled）", okModDisable) {
            val dirList = runCatching { Files.list(modsDir).use { s -> s.map { p -> p.fileName.toString() }.toList() } }.getOrDefault(emptyList())
            "modsDir=$dirList"
        }
        model.setModsSelection(setOf(fakeModName + ".disabled"))
        model.setSelectedModsEnabled(true)
        val okModEnable = waitUntil(10_000) { Files.exists(modsDir.resolve(fakeModName)) && !Files.exists(modsDir.resolve(fakeModName + ".disabled")) }
        check("启用模组（磁盘还原）", okModEnable)
        model.setModsSelection(setOf(fakeModName))
        model.deleteSelectedMods()
        val okModDelete = waitUntil(10_000) {
            !Files.exists(modsDir.resolve(fakeModName)) && model.state.value.mods.none { it.fileName == fakeModName }
        }
        check("删除模组（磁盘+列表）", okModDelete)
        runCatching { Files.deleteIfExists(fakeMod) }

        println("[e2e] 14/22 向导创建 Fabric 1.21.11 实例")
        model.backToInstances()
        model.openWizard()
        delay(300)
        // 顺序即防竞态：loadLoaderVersions 带 token 失效（旧结果不覆盖新结果）+ 20s 超时；
        // 先选版本再把加载器切到 FABRIC，最后一次加载必然对应 1.21.11。
        model.wizardSelectVersion("1.21.11")
        model.wizardSetLoader(Loader.FABRIC)
        // 模型侧已带一次重试；E2E 再兜一层：仍为空则重新触发一次加载（token 会作废旧结果）
        var okLoaderList = waitUntil(60_000) { model.state.value.loaderVersions.isNotEmpty() }
        if (!okLoaderList) {
            println("[e2e]     加载器版本列表为空，重新触发一次加载（瞬时接口失败兜底）")
            model.wizardSelectVersion("1.21.11")
            okLoaderList = waitUntil(60_000) { model.state.value.loaderVersions.isNotEmpty() }
        }
        // 列表仍为空：用独立探测区分"服务降级"（SKIP）与"模型重试链路缺陷"（硬 FAIL）
        val fabricMetaDown = !okLoaderList && !httpProbeStable("https://meta.fabricmc.net/v2/versions/loader/1.21.11")
        if (okLoaderList) {
            check("Fabric 加载器版本列表加载（1.21.11）", true)
        } else if (fabricMetaDown) {
            skip("Fabric 加载器版本列表加载（1.21.11）", "meta.fabricmc.net 当前不可用（独立探测亦失败），本轮跳过 Fabric 专项路径")
        } else {
            check("Fabric 加载器版本列表加载（1.21.11）", false) {
                "loaderVersions=[] 但服务独立探测健康 → 模型重试链路有缺陷"
            }
        }
        model.state.value.loaderVersions.firstOrNull()?.let { model.wizardSetLoaderVersion(it) }
        model.wizardNext()
        model.wizardSetName(fabricName)
        model.wizardNext()
        model.wizardNext()
        delay(500)
        val fabricCreated = waitUntil(10_000) { model.state.value.selected?.name == fabricName }
        check("第二实例已创建（1.21.11）", fabricCreated) {
            "selected=${model.state.value.selected?.name}"
        }
        val fabric = model.state.value.selected ?: error("第二实例缺失")
        createdDirs.add(fabric.gameDir)
        // 列表为空时产品仍会在创建后自行解析：解析出加载器版本（服务恢复）或回退原版（服务仍不可用）
        // 都是合法结果；只有“既没版本、也没回退”才是真卡死。等待窗口覆盖 3 × 20s 重试预算。
        val okLoaderSettled = waitUntil(120_000) {
            val sel = model.state.value.selected
            sel != null && (sel.loader != Loader.FABRIC || !sel.loaderVersion.isNullOrBlank())
        }
        val settled = model.state.value.selected
        check("Fabric 实例加载器已确定（解析版本或回退原版）", okLoaderSettled) {
            "loader=${settled?.loader} loaderVersion=${settled?.loaderVersion}"
        }
        // 后续商店/启动路径按“实际是否为 Fabric 实例”选择，而不是按最初的列表请求是否成功。
        okLoaderList = settled?.loader == Loader.FABRIC

        println("[e2e] 15/22 等待第二实例文件就绪（Fabric 含 API / 回退原版）")
        val okFabricInstalled = waitUntil(300_000) {
            val s = model.state.value
            s.selected?.name == fabricName && s.installed && s.busy == null && s.error == null
        }
        check("第二实例游戏文件就绪", okFabricInstalled) {
            "installed=${model.state.value.installed} busy=${model.state.value.busy?.kind} status=${model.state.value.status} error=${model.state.value.error}"
        }
        val okFabricReady = waitUntil(60_000) { model.state.value.launchState == LaunchState.S5_READY }
        check("第二实例启动按钮 S5_READY（java17 池内命中）", okFabricReady) {
            "launchState=${model.state.value.launchState} requiredJava=${model.state.value.requiredJava} matched=${model.state.value.javaInstall?.major}"
        }

        // 商店双路径：Fabric 健康 → 装 JEI 模组到 Fabric 实例（mods/）；
        // Fabric 降级 → 第二实例已回退原版（模组被模型判不兼容）→ 改装资源包到原版 1.8.9 实例（resourcepacks/），
        // 商店流水线（搜索→兼容性→下载→落盘）覆盖不变。
        println("[e2e] 16/22 商店：搜索 + 安装（${if (okLoaderList) "JEI 模组 → Fabric 实例" else "资源包 → 原版实例（Fabric 降级路径）"}）")
        model.openPage(Page.STORE)
        if (!okLoaderList) model.setStoreTab(ContentTab.RESOURCEPACKS)
        model.setStoreQuery(if (okLoaderList) "jei" else "faithful")
        model.setStoreTarget(if (okLoaderList) fabric.id else vanilla.id)
        model.refreshStore()
        val okStoreTerminal = waitUntil(45_000) {
            val st = model.state.value.store
            !st.loading && (st.items.isNotEmpty() || st.error != null)
        }
        check("商店搜索到达终态（有结果或明确错误）", okStoreTerminal) {
            "loading=${model.state.value.store.loading} items=${model.state.value.store.items.size} error=${model.state.value.store.error}"
        }
        if (model.state.value.store.error != null) {
            if (httpProbe("https://api.modrinth.com/v2/search?query=jei&limit=1")) {
                check("商店搜索成功", false) { "Modrinth 独立探测健康但模型搜索失败：${model.state.value.store.error}" }
            } else {
                skip("商店安装（网络依赖）", "Modrinth 当前不可用（独立探测亦失败），本轮跳过安装路径（终态错误处理已断言）")
            }
        } else {
            val targetInst = if (okLoaderList) fabric else vanilla
            val destDir = targetInst.gameDir.resolve(if (okLoaderList) "mods" else "resourcepacks")
            val wantType = if (okLoaderList) "mod" else "resourcepack"
            val countFiles = { d: Path -> if (Files.isDirectory(d)) Files.list(d).use { s -> s.count() } else 0L }
            val before = countFiles(destDir)
            // 以模型自己的兼容性判定为准（gameVersions 为空 = 接口未给样本，模型放行，安装时服务端再校验）
            val pick = model.state.value.store.items.firstOrNull {
                it.projectType == wantType && it.compatible &&
                    (it.gameVersions.isEmpty() || it.gameVersions.contains(targetInst.versionId))
            }
            if (pick == null) {
                check("商店存在可安装的兼容${if (okLoaderList) " JEI 模组" else "资源包"}", false) {
                    "items=${model.state.value.store.items.map { it.title }.take(6)}"
                }
            } else {
                println("[e2e]     安装: ${pick.title} (${pick.projectId}) → ${targetInst.name}/${destDir.fileName}")
                val taskId = "content-${pick.projectId}"
                model.installStoreItem(pick)
                // 磁盘文件出现，或模型把 projectId 写回 mods 列表（模组安装协程的收尾信号，同一步完成）
                val okInstall = waitUntil(180_000) {
                    countFiles(destDir) > before || (okLoaderList && model.state.value.mods.any { it.projectId == pick.projectId })
                }
                check("商店${if (okLoaderList) "模组" else "资源包"}已安装到${if (okLoaderList) " Fabric" else "原版"}实例（磁盘文件）", okInstall) {
                    val t = model.state.value.tasks.firstOrNull { it.id == taskId }
                    "before=$before now=${countFiles(destDir)} task=${t?.status}/${t?.subtitle} error=${model.state.value.error}"
                }
                // 等安装 opJob 收尾结束——否则下一步 launch() 会被"正在执行其他任务"守卫挡住
                val okOpJobDone = waitUntil(30_000) {
                    countFiles(destDir) > before ||
                        model.state.value.tasks.firstOrNull { it.id == taskId }?.status != TaskStatus.RUNNING ||
                        (okLoaderList && model.state.value.mods.any { it.projectId == pick.projectId })
                }
                if (!okOpJobDone) delay(3_000) // 收尾全是本地 IO，余量足够
            }
        }

        // 第二实例无论 Fabric 还是回退原版，都要真实拉起+停止（回退路径的可玩性同样是产品承诺）
        println("[e2e] 17/22 启动第二实例游戏（${if (okLoaderList) "Fabric" else "回退原版 1.21.11"}）+ 停止")
        model.backToInstances()
        model.selectInstance(fabric.id)
        delay(300)
        model.launch()
        val okFabricRunning = waitUntil(120_000) { model.state.value.running?.pid != null && model.state.value.error == null }
        check("第二实例游戏进程已拉起", okFabricRunning) {
            "running=${model.state.value.running?.pid} status=${model.state.value.status} error=${model.state.value.error}"
        }
        val okFabricLines = waitUntil(90_000) {
            model.state.value.lines.any {
                it.text.contains("Setting user") || it.text.contains("LWJGL", true) ||
                    it.text.contains("Backend library: glfw") || it.text.contains("Minecraft", true)
            }
        }
        check("第二实例游戏控制台出现启动输出", okFabricLines) { "lines=${model.state.value.lines.size}" }
        model.stopGame()
        val okFabricStopped = waitUntil(90_000) { model.state.value.running == null && model.state.value.exitCode != null }
        check("第二实例游戏已停止且退出码回收", okFabricStopped) {
            "running=${model.state.value.running?.pid} exit=${model.state.value.exitCode}"
        }
        check("第二实例无崩溃报告", model.state.value.crash == null) { "crash=${model.state.value.crash?.exitCode}" }
        check("第二实例状态显示已停止", model.state.value.status?.contains("已停止") == true) { "status=${model.state.value.status}" }

        println("[e2e] 18/22 实例复制（副本）+ 删除副本")
        model.selectInstance(vanilla.id)
        delay(300)
        val dupName = "$vanillaName 副本"
        model.duplicateInstance(model.state.value.selected!!)
        val okDup = waitUntil(30_000) { model.state.value.instances.any { it.name == dupName } }
        check("实例副本已创建", okDup) { "names=${model.state.value.instances.map { it.name }}" }
        val dup = model.state.value.instances.firstOrNull { it.name == dupName }
        if (dup != null) {
            createdDirs.add(dup.gameDir)
            check("副本目录已在磁盘", Files.isDirectory(dup.gameDir)) { dup.dir }
            model.requestDelete(dup)
            model.confirmDelete()
            val okDupGone = waitUntil(20_000) {
                model.state.value.instances.none { it.name == dupName } && !Files.exists(dup.gameDir)
            }
            check("副本已删除（列表+磁盘）", okDupGone)
        } else {
            check("副本已删除（列表+磁盘）", false) { "副本缺失，无法删除" }
        }

        println("[e2e] 19/22 全局设置（结束前恢复原值）")
        model.setDefaultMemory(3072)
        model.setDownloadConcurrency(4)
        model.setFontScale(1.1f)
        model.setShowSnapshots(true)
        val okGlobal = waitUntil(5_000) {
            val st = model.state.value.settings
            st.defaultMemoryMb == 3072 && st.downloadConcurrency == 4 &&
                kotlin.math.abs(st.fontScale - 1.1f) < 0.001f && st.showSnapshotsInWizard
        }
        check("全局设置写入", okGlobal) { "settings=${model.state.value.settings}" }
        val okGlobalDisk = waitUntil(15_000) {
            configJson()?.optJSONObject("settings")?.let { it.optInt("defaultMemoryMb", -1) == 3072 } ?: false
        }
        check("全局设置持久（磁盘）", okGlobalDisk)

        println("[e2e] 20/22 托盘与任务列表")
        model.toggleTray()
        check("托盘展开", model.state.value.trayOpen)
        model.clearTasks()
        check("任务列表已清除", model.state.value.tasks.isEmpty()) { "tasks=${model.state.value.tasks.size}" }
        model.setTrayOpen(false)

        println("[e2e] 21/22 恢复全局设置 + 清理全部 e2e 实例")
        baselineSettings?.let { b ->
            model.setDefaultMemory(b.defaultMemoryMb)
            model.setDownloadConcurrency(b.downloadConcurrency)
            model.setFontScale(b.fontScale)
            model.setShowSnapshots(b.showSnapshotsInWizard)
            if (b.defaultJavaMajor != null) model.setDefaultJava(b.defaultJavaMajor)
        }
        model.backToInstances()
        val e2eInstances = model.state.value.instances.filter { it.name.startsWith("e2e-") }
        e2eInstances.forEach { inst ->
            model.requestDelete(inst)
            model.confirmDelete() // 自动改选剩余第一个实例，loadInstance 不空转
            waitUntil(30_000) { model.state.value.instances.none { i -> i.id == inst.id } }
        }
        val okCleanList = model.state.value.instances.none { it.name.startsWith("e2e-") } && model.state.value.instances.size == baselineInstances
        check("实例列表回到基线", okCleanList) {
            "names=${model.state.value.instances.map { it.name }} baseline=$baselineInstances"
        }
        // confirmDelete 的磁盘删除与配置写盘都是异步的——必须等地面真值（磁盘目录消失、配置条目消失），
        // 而不是只等状态列表；否则会把正常的异步窗口误判为产品 bug（close() flush 前配置仍可能含旧条目）。
        val okCleanDisk = waitUntil(60_000) { createdDirs.none { Files.exists(it) } }
        check("e2e 实例目录已全部从磁盘删除", okCleanDisk) {
            createdDirs.filter { Files.exists(it) }.toString()
        }
        val okCleanCfg = waitUntil(30_000) { configInstanceNames().none { it.startsWith("e2e-") } }
        check("磁盘配置已无 e2e- 条目（删除持久化完成）", okCleanCfg) {
            configInstanceNames().toString()
        }
        check("无残留运行/忙碌/崩溃状态",
            model.state.value.running == null && model.state.value.busy == null && model.state.value.crash == null && model.state.value.error == null) {
            "running=${model.state.value.running} busy=${model.state.value.busy?.kind} crash=${model.state.value.crash != null} error=${model.state.value.error}"
        }

        println("[e2e] 22/22 不变式：配置磁盘无 e2e 残留")
        check("磁盘配置无 e2e- 实例条目", configInstanceNames().none { it.startsWith("e2e-") }) {
            configInstanceNames().toString()
        }
        val cfg = configJson()
        val cfgIds = cfg?.optJSONArray("instances")?.let { arr ->
            (0 until arr.length()).map { arr.getJSONObject(it).optString("id") }
        } ?: emptyList()
        val selId = cfg?.optString("selectedId", "") ?: ""
        check("磁盘配置 selectedId 有效（指向现存实例）", selId.isBlank() || selId in cfgIds) {
            "selectedId=$selId ids=${cfgIds.size}"
        }
    } catch (e: Throwable) {
        check("全程无未预期异常", false) { "$e" }
        e.printStackTrace()
    } finally {
        // 兜底清理：无论断言成败/是否抛异常，都要清掉本次创建的实例与目录，并恢复设置
        runCatching {
            baselineSettings?.let { b ->
                model.setDefaultMemory(b.defaultMemoryMb)
                model.setDownloadConcurrency(b.downloadConcurrency)
                model.setFontScale(b.fontScale)
                model.setShowSnapshots(b.showSnapshotsInWizard)
            }
            model.state.value.instances.filter { it.name.startsWith("e2e-") }.forEach { inst ->
                model.requestDelete(inst)
                model.confirmDelete()
            }
            waitUntil(30_000) { model.state.value.instances.none { it.name.startsWith("e2e-") } }
        }
        createdDirs.forEach { dir ->
            if (Files.exists(dir)) {
                Files.walk(dir).sorted(Comparator.reverseOrder()).forEach { f -> runCatching { Files.delete(f) } }
            }
        }
        model.close() // close() 内部同步 flush 待写配置
        // close 之后独立于模型状态做地面真值断言：删除必须已持久化（bug 回归检测点）
        val okNoLeftover = configInstanceNames().none { it.startsWith("e2e-") } && createdDirs.none { Files.exists(it) }
        check("关闭后配置磁盘与实例目录均无 e2e 残留", okNoLeftover) {
            "config=${configInstanceNames()} dirs=${createdDirs.filter { Files.exists(it) }}"
        }
    }

    println()
    if (skips.isNotEmpty()) println("[e2e] SKIP ${skips.size} → $skips（外部服务降级，独立探测证实，非产品失败）")
    if (failures.isNotEmpty()) {
        println("[e2e] FAIL ${failures.size}/$checks → $failures")
        watchdog.interrupt()
        System.exit(1)
    }
    val skipNote = if (skips.isNotEmpty()) " + ${skips.size} SKIP（服务降级）" else ""
    println("[e2e] ALL PASS ($checks/$checks$skipNote) — 玩家完整流程（全功能）健康")
    watchdog.interrupt()
    // 显式退出：剪贴板初始化会拉起 AWT 非守护线程，不 exit 则 JVM 挂到看门狗到点（第 5 轮实测）
    System.exit(0)
}
