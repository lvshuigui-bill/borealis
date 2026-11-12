package launcher.cli

import java.nio.file.Path
import java.nio.file.Paths
import kotlin.system.exitProcess
import kotlinx.coroutines.runBlocking
import launcher.core.ArgumentEngine
import launcher.core.JavaVersions
import launcher.core.LauncherPaths
import launcher.core.MojangApiClient
import launcher.core.Os
import launcher.core.TokenContext
import launcher.download.DownloadManager
import launcher.jre.JreManager
import launcher.launch.GameFilesInstaller
import launcher.launch.GameLauncher
import launcher.launch.LaunchBuilder
import launcher.launch.LauncherLayout
import java.util.UUID

/**
 * 无头 CLI：用于验证/演示 下载 + SHA-1 校验 + JRE 匹配 + 启动 完整链路
 * （开发文档 M1~M3 的验收工具，不依赖图形环境）。
 *
 * 用法：
 *   versions [--type release|snapshot|old_release] [--limit N]
 *   info <versionId>
 *   install <versionId> [--skip-assets]
 *   launch <versionId> [--dry-run] [--username NAME]
 *   java <major>            查找系统/池中的指定 major 版本 Java（不下载）
 *   ensure-java <major>     确保拥有该版本（缺失时按需下载 Temurin）
 *
 * 公共选项：--data-dir <dir>（默认 ~/.mc-launcher，或环境变量 MC_LAUNCHER_DATA_DIR）
 */
fun main(args: Array<String>) {
    val pos = mutableListOf<String>()
    val flags = mutableMapOf<String, String>()
    var i = 0
    while (i < args.size) {
        val a = args[i]
        when {
            a == "--type" -> { flags["type"] = args[++i] }
            a == "--limit" -> { flags["limit"] = args[++i] }
            a == "--skip-assets" -> { flags["skip-assets"] = "1" }
            a == "--dry-run" -> { flags["dry-run"] = "1" }
            a == "--username" -> { flags["username"] = args[++i] }
            a == "--data-dir" -> { flags["data-dir"] = args[++i] }
            a.startsWith("--") -> { println("未知选项: $a"); exitProcess(2) }
            else -> pos += a
        }
        i++
    }
    val dataDir: Path = (flags["data-dir"]?.let { Paths.get(it) } ?: LauncherPaths.dataDir())
    LauncherPaths.ensureAll(dataDir)

    val cmd = pos.firstOrNull() ?: usage()
    try {
        runBlocking {
            when (cmd) {
                "versions" -> cmdVersions(flags)
                "info" -> cmdInfo(pos.getOrNull(1) ?: usage(), dataDir)
                "install" -> cmdInstall(pos.getOrNull(1) ?: usage(), dataDir, flags["skip-assets"] != null)
                "launch" -> cmdLaunch(pos.getOrNull(1) ?: usage(), dataDir, flags)
                "java" -> cmdJava((pos.getOrNull(1) ?: usage()).toInt(), dataDir)
                "ensure-java" -> cmdEnsureJava((pos.getOrNull(1) ?: usage()).toInt(), dataDir)
                else -> { println("未知命令: $cmd"); usage() }
            }
        }
    } catch (e: Exception) {
        System.err.println("错误: ${e.message}")
        e.stackTraceFirstLine()?.let { System.err.println("  at $it") }
        exitProcess(1)
    }
}

private fun Exception.stackTraceFirstLine(): String? =
    stackTrace.firstOrNull { !it.className.startsWith("kotlinx.") && !it.className.startsWith("java.base") }
        ?.let { "${it.className}.${it.methodName}" }

private fun usage(): Nothing {
    System.err.println(
        """
        |mc-launcher CLI
        |  versions [--type release] [--limit 20]
        |  info <versionId>
        |  install <versionId> [--skip-assets]
        |  launch <versionId> [--dry-run] [--username NAME]
        |  java <major> | ensure-java <major>
        |  公共: --data-dir <dir>
        """.trimMargin(),
    )
    exitProcess(2)
}

private suspend fun cmdVersions(flags: Map<String, String>) {
    val api = MojangApiClient()
    val all = api.fetchManifest()
    val type = flags["type"] ?: "release"
    val limit = flags["limit"]?.toIntOrNull() ?: 20
    val list = all.filter { it.type == type }.take(limit)
    println("共 ${all.count { it.type == type }} 个 $type 版本（显示前 ${list.size} 个）:")
    list.forEach { println("  ${it.id.padEnd(24)} ${it.releaseTime}") }
}

private suspend fun cmdInfo(id: String, dataDir: Path) {
    val api = MojangApiClient()
    val v = api.fetchManifest().firstOrNull { it.id == id } ?: error("清单中找不到版本 $id")
    val info = api.fetchVersionInfo(v)
    val idx = api.fetchAssetIndex(info)
    println("版本: ${info.id} (${info.type})")
    println("所需 Java: ${info.javaMajorVersion ?: JavaVersions.fallbackMajorFor(info.id)}（权威值来自 javaVersion 字段）")
    println("mainClass: ${info.mainClass}")
    println("客户端 jar: ${info.client?.size?.let { "%.0f KB".format((it / 1024).toDouble()) } ?: "?"}  sha1=${info.client?.sha1?.take(12)}...")
    println("libraries: ${info.libraries.size} 条")
    println("assets: index=${info.assetsId}, ${idx?.objects?.size ?: "?"} 个对象, ${idx?.objects?.values?.sumOf { it.size }?.let { "%.0f MB".format((it / 1048576).toDouble()) } ?: "?"}")
    println("数据目录: $dataDir")
}

private suspend fun cmdInstall(id: String, dataDir: Path, skipAssets: Boolean) {
    val api = MojangApiClient()
    val v = api.fetchManifest().firstOrNull { it.id == id } ?: error("清单中找不到版本 $id")
    println("拉取版本清单: $id")
    val info = api.fetchVersionInfo(v)
    val idx = api.fetchAssetIndex(info)
    val installer = GameFilesInstaller(dataDir)
    val plan = installer.buildPlan(info, idx, includeAssets = !skipAssets)
    println("安装计划: ${plan.files.size} 个文件（含 ${plan.assetsCount} 个 assets），共 ${"%.0f MB".format((plan.files.sumOf { it.size ?: 0L } / 1048576).toDouble())}")

    val dl = DownloadManager(maxConcurrent = 12)
    val failed = dl.downloadAll(plan.files)

    // 展开 natives
    val extracted = installer.extractNatives(plan)
    println("natives 展开: $extracted 个文件 → ${plan.nativesDir}")

    if (failed.isEmpty()) {
        println("✔ 安装完成: $id")
    } else {
        println("✘ ${failed.size} 个文件失败:")
        failed.take(10).forEach { println("  - ${it.task.label}: ${it.message}") }
        exitProcess(1)
    }
}

private suspend fun cmdLaunch(id: String, dataDir: Path, flags: Map<String, String>) {
    val api = MojangApiClient()
    val v = api.fetchManifest().firstOrNull { it.id == id } ?: error("清单中找不到版本 $id")
    val info = api.fetchVersionInfo(v)
    val idx = api.fetchAssetIndex(info)
    val installer = GameFilesInstaller(dataDir)
    val plan = installer.buildPlan(info, idx, includeAssets = true)

    // 幂等安装：缺失文件才下载
    val missing = plan.files.filter { !java.nio.file.Files.exists(it.dest) }
    if (missing.isNotEmpty()) {
        println("检测到 ${missing.size} 个缺失文件，先安装 ...")
        val dl = DownloadManager(maxConcurrent = 12)
        val failed = dl.downloadAll(missing)
        if (failed.isNotEmpty()) {
            failed.take(10).forEach { System.err.println("  - ${it.task.label}: ${it.message}") }
            error("文件不完整，启动中止（${failed.size} 个失败）")
        }
    }
    installer.extractNatives(plan)

    // JRE 匹配
    val jre = JreManager(dataDir)
    val required = info.javaMajorVersion ?: JavaVersions.fallbackMajorFor(info.id)
    val java = jre.findJava(required) ?: run {
        System.err.println("未找到 Java $required，尝试按需下载 Temurin ...")
        jre.ensureJava(required) { println(it) }
    }
    println("使用 Java: ${java.major} @ ${java.home} (${java.source})")

    // 参数构造
    val username = flags["username"] ?: "Player"
    val tokens = TokenContext(
        classpath = "", nativesDir = plan.nativesDir, gameDir = plan.versionDir,
        assetsRoot = LauncherLayout.assetsDir(dataDir), assetsIndexName = info.assetsId,
        versionName = info.id, versionType = info.type,
        username = username, uuid = UUID.randomUUID().toString(),
    )
    val builder = LaunchBuilder(ArgumentEngine())
    val cmd = builder.build(plan, java, tokens)
    if (cmd.warnings.isNotEmpty()) cmd.warnings.forEach { println("WARNING: $it") }

    if (flags["dry-run"] != null) {
        println("--- dry-run: 将执行以下命令（工作目录 ${cmd.workingDir}）---")
        println(cmd.executable.toAbsolutePath())
        cmd.args.forEach { println("  $it") }
        return
    }

    println("--- 启动游戏（离线模式，用户 $username）---")
    println("提示: 本环境若无图形界面，游戏进程会在初始化窗口时失败——这恰好验证了 stderr/退出码捕获。")
    val launcher = GameLauncher()
    val logFile = GameLauncher.newLogFile(dataDir.resolve("logs"))
    val t0 = System.currentTimeMillis()
    val code = launcher.launch(cmd, logFile) { line -> println(line) }
    println("--- 进程退出: code=$code, 耗时 ${System.currentTimeMillis() - t0} ms ---")
    println("日志: $logFile")
    if (code != 0) {
        System.err.println("--- stderr 尾部 ---")
        launcher.tail(15).forEach { System.err.println(it) }
    }
}

private suspend fun cmdJava(major: Int, dataDir: Path) {
    val jre = JreManager(dataDir)
    println("JRE 池:")
    jre.listPool().forEach { println("  [pool]   Java ${it.major}  ${it.home}") }
    println("系统检测:")
    jre.detectSystem().forEach { println("  [system] Java ${it.major}  ${it.home}") }
    val found = jre.findJava(major)
    println("Java $major: " + (found?.let { "找到 @ " + it.home + " (" + it.source + ")" } ?: "未找到"))
}

private suspend fun cmdEnsureJava(major: Int, dataDir: Path) {
    val jre = JreManager(dataDir)
    val found = jre.ensureJava(major) { println(it) }
    println("✔ Java ${found.major} 就绪: ${found.home} (${found.source})")
}
