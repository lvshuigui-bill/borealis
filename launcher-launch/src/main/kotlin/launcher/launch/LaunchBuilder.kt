package launcher.launch

import launcher.core.ArgumentEngine
import launcher.core.Os
import launcher.core.TokenContext
import launcher.jre.JavaInstall
import java.nio.file.Path

/**
 * 启动参数构造层（独立隔离，开发文档 5.3 节）。
 *
 * 平台差异全部收敛在这里：
 * - Windows 用 javaw.exe（不弹控制台），其他平台用 java；
 * - 类路径分隔符：Windows `;`，其他 `:`；
 * - natives 目录布局（由 GameFilesInstaller 保证）；
 * - jvm 参数：1.13+ 走清单 arguments.jvm（rules + ${令牌}），更早版本由本类补传统参数。
 */
class LaunchBuilder(private val engine: ArgumentEngine = ArgumentEngine()) {

    data class Command(
        val executable: Path,
        val args: List<String>,
        val workingDir: Path,
        val warnings: List<String> = emptyList(),
    )

    fun build(
        plan: GameFilesInstaller.Plan,
        java: JavaInstall,
        tokens: TokenContext,
        useJavaw: Boolean = true,
        maxMemoryMb: Int? = null,
        extraJvmArgs: List<String> = emptyList(),
    ): Command {
        val os = engine.os
        val classpath = plan.classpathJars.joinToString(if (os == Os.WINDOWS) ";" else ":") { it.toString() }
        val ctx = tokens.copy(
            classpath = classpath,
            nativesDir = plan.nativesDir,
            gameDir = plan.versionDir,
            assetsRoot = LauncherLayout.assetsDir(plan.dataDir),
            assetsIndexName = plan.versionInfo.assetsId,
            versionName = plan.versionInfo.id,
            versionType = plan.versionInfo.type,
        )

        val warnings = mutableListOf<String>()

        val info = plan.versionInfo
        val jvmArgs = if (info.jvmArguments.isNotEmpty()) {
            info.jvmArguments.flatMap { engine.resolve(it, ctx, warnings) }
        } else {
            // 1.13 之前：清单不带 jvm 参数，由启动器补齐传统形式
            listOf(
                "-Djava.library.path=" + plan.nativesDir,
                "-cp", classpath,
            )
        }

        val gameArgs = if (info.gameArguments.isNotEmpty()) {
            info.gameArguments.flatMap { engine.resolve(it, ctx, warnings) }
        } else {
            info.minecraftArguments
                ?.split(" ")
                ?.filter { it.isNotBlank() }
                ?.flatMap { engine.resolve(it, ctx, warnings) }
                ?: emptyList()
        }

        val mainClass = info.mainClass ?: error("版本 ${info.id} 缺少 mainClass")
        val exeName = when {
            os == Os.WINDOWS && useJavaw -> "javaw.exe"
            os == Os.WINDOWS -> "java.exe"
            else -> "java"
        }
        // 实例级内存 / JVM 参数：必须位于主类之前
        val instanceJvm = buildList {
            if (maxMemoryMb != null) {
                add("-Xmx${maxMemoryMb}M")
                add("-Xms${(maxMemoryMb / 2).coerceIn(256, 2048)}M")
            }
            addAll(extraJvmArgs)
        }
        return Command(
            executable = java.home.resolve("bin").resolve(exeName),
            args = instanceJvm + jvmArgs + mainClass + gameArgs,
            workingDir = plan.versionDir,
            warnings = warnings,
        )
    }
}
