package launcher.core

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * 数据目录解析：所有游戏文件 / 库 / 资源 / JRE / 日志的统一落点。
 *
 * 优先级：环境变量 MC_LAUNCHER_DATA_DIR > 系统属性 mcLauncher.dataDir > ~/.mc-launcher
 *
 * 目录布局：
 * ```
 * <dataDir>/
 * ├── versions/<id>/          每版本：version.json、<id>.jar（客户端）、natives/（展开的原生库）
 * ├── libraries/<path>        共享库仓库（path 取自清单 artifact.path，多版本复用）
 * ├── assets/indexes/         资源索引
 * ├── assets/objects/<hh>/    资源文件（文件名即 sha1，多版本复用）
 * ├── jre/java<NN>/           启动器自管的 JRE 池（按需下载 Temurin）
 * └── logs/                   启动日志（stderr + stdout + 退出码）
 * ```
 */
object LauncherPaths {

    fun dataDir(): Path {
        System.getenv("MC_LAUNCHER_DATA_DIR")?.takeIf { it.isNotBlank() }?.let { return Paths.get(it) }
        System.getProperty("mcLauncher.dataDir")?.takeIf { it.isNotBlank() }?.let { return Paths.get(it) }
        return Paths.get(System.getProperty("user.home"), ".mc-launcher")
    }

    fun versionsDir(base: Path = dataDir()): Path = base.resolve("versions")
    fun librariesDir(base: Path = dataDir()): Path = base.resolve("libraries")
    fun assetsDir(base: Path = dataDir()): Path = base.resolve("assets")
    fun jreDir(base: Path = dataDir()): Path = base.resolve("jre")
    fun logsDir(base: Path = dataDir()): Path = base.resolve("logs")

    fun ensureAll(base: Path = dataDir()) {
        listOf(base, versionsDir(base), librariesDir(base), assetsDir(base), jreDir(base), logsDir(base))
            .forEach { Files.createDirectories(it) }
    }
}
