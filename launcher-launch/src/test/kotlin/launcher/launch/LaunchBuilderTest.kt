package launcher.launch

import launcher.core.ArgumentEngine
import launcher.core.MojangJson
import launcher.core.Os
import launcher.core.TokenContext
import launcher.jre.JavaInstall
import org.json.JSONObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 启动命令构造（LaunchBuilder）：可执行文件选择、classpath 分隔符、
 * 令牌替换、legacy 参数补齐、内存/附加参数位置。
 */
class LaunchBuilderTest {

    private val modernJson = """
        {
          "id":"v1","type":"release","mainClass":"mc.Main",
          "arguments":{
            "jvm":["-Xss1M","-Djava.library.path=${'$'}{natives_directory}","-cp","${'$'}{classpath}","${'$'}{bogus_token}"],
            "game":["--username","${'$'}{auth_player_name}","--version","${'$'}{version_name}","--quickPlayMultiplayer","${'$'}{auth_session}"]
          },
          "javaVersion":{"majorVersion":21},
          "downloads":{"client":{"url":"https://x/c.jar","sha1":"c1","size":10}},
          "libraries":[
            {"name":"org.a:lib:1.0","downloads":{"artifact":{"url":"https://x/lib.jar","sha1":"l1","size":10,"path":"org/a/lib/1.0/lib-1.0.jar"}}},
            {"name":"org.a:lib:1.0:natives-linux","rules":[{"action":"allow","os":{"name":"linux"}}],
             "downloads":{"artifact":{"url":"https://x/ln.jar","sha1":"ln","size":10,"path":"org/a/lib/1.0/lib-1.0-natives-linux.jar"}}}
          ],
          "assets":"idx1",
          "assetIndex":{"url":"https://x/ai.json","sha1":"ai","size":5}
        }
    """.trimIndent()

    private val legacyJson = """
        {
          "id":"v1.8","type":"release","mainClass":"mc.Main",
          "minecraftArguments":"--username ${'$'}{auth_player_name} --version ${'$'}{version_name}",
          "downloads":{"client":{"url":"https://x/c89.jar","sha1":"c89","size":10}},
          "libraries":[
            {"name":"org.lwjgl:lwjgl:2.9.4","url":"https://x/lwjgl.jar","url_hash":"h0","size":5,
             "natives":{"linux":"natives-linux"},
             "downloads":{"classifiers":{"natives-linux":{"url":"https://x/lwjgl-nl.jar","sha1":"hl","size":5,"path":"org/lwjgl/lwjgl/2.9.4/lwjgl-2.9.4-natives-linux.jar"}}}}
          ],
          "assets":"legacy"
        }
    """.trimIndent()

    private fun tokens() = TokenContext(
        classpath = "",
        nativesDir = Paths.get("/tmp/natives"),
        gameDir = Paths.get("/tmp/game"),
        assetsRoot = Paths.get("/tmp/assets"),
        assetsIndexName = "idx1",
        versionName = "v1",
        versionType = "release",
        username = "Steve",
        uuid = "u-1",
    )

    private fun plan(dataDir: Path, json: String, engine: ArgumentEngine = ArgumentEngine(os = Os.LINUX)) =
        GameFilesInstaller(dataDir, engine).run {
            kotlinx.coroutines.runBlocking { buildPlan(MojangJson.parseVersion(JSONObject(json)), null, includeAssets = false) }
        }

    private val javaHome = Paths.get("/opt/jdk21")
    private val java = JavaInstall(javaHome, 21, "openjdk 21", JavaInstall.Source.POOL)

    @Test
    fun `linux 命令 java 可执行文件与冒号 classpath 与令牌替换`(@TempDir dataDir: Path) {
        val cmd = LaunchBuilder(ArgumentEngine(os = Os.LINUX))
            .build(plan(dataDir, modernJson), java, tokens())
        assertEquals(javaHome.resolve("bin/java"), cmd.executable)
        // classpath 用 : 连接且 natives 不在 classpath
        val cp = cmd.args[cmd.args.indexOf("-cp") + 1]
        assertTrue(cp.contains(":"), cp)
        assertTrue(cp.endsWith("v1.jar"), "客户端 jar 殿后: $cp")
        // 已知令牌被替换
        assertTrue("--username" in cmd.args)
        val ui = cmd.args.indexOf("--username")
        assertEquals("Steve", cmd.args[ui + 1])
        assertEquals("v1", cmd.args[cmd.args.indexOf("--version") + 1])
        // 未知令牌条目被丢弃并有告警
        assertEquals(1, cmd.warnings.size)
        assertTrue(cmd.warnings[0].contains("bogus_token"))
        assertTrue("${'$'}{bogus_token}" !in cmd.args.joinToString(" "))
        // 主类位于 jvm 参数与 game 参数之间
        val mi = cmd.args.indexOf("mc.Main")
        assertTrue(mi > cmd.args.indexOf("-cp") && mi < cmd.args.indexOf("--username"))
        assertEquals(plan(dataDir, modernJson).versionDir, cmd.workingDir)
    }

    @Test
    fun `windows 引擎 javaw 与分号 classpath`(@TempDir dataDir: Path) {
        val engine = ArgumentEngine(os = Os.WINDOWS)
        val cmd = LaunchBuilder(engine).build(plan(dataDir, modernJson, engine), java, tokens())
        assertEquals(javaHome.resolve("bin/javaw.exe"), cmd.executable)
        val cp = cmd.args[cmd.args.indexOf("-cp") + 1]
        assertTrue(cp.contains(";"), cp)
        assertFalse(cp.contains(":"))
        // useJavaw=false → java.exe
        val cmd2 = LaunchBuilder(engine).build(plan(dataDir, modernJson, engine), java, tokens(), useJavaw = false)
        assertEquals(javaHome.resolve("bin/java.exe"), cmd2.executable)
    }

    @Test
    fun `旧版本由启动器补齐 library path 与 cp`(@TempDir dataDir: Path) {
        val p = plan(dataDir, legacyJson)
        val cmd = LaunchBuilder(ArgumentEngine(os = Os.LINUX)).build(p, JavaInstall(javaHome, 8, "j8", JavaInstall.Source.POOL), tokens())
        val libPath = cmd.args.first { it.startsWith("-Djava.library.path=") }
        assertEquals(p.nativesDir.toString(), libPath.removePrefix("-Djava.library.path="))
        assertTrue("-cp" in cmd.args)
        // minecraftArguments 拆分并替换令牌
        assertEquals("Steve", cmd.args[cmd.args.indexOf("--username") + 1])
        assertEquals("v1.8", cmd.args[cmd.args.indexOf("--version") + 1])
    }

    @Test
    fun `内存与附加 JVM 参数位于主类之前`(@TempDir dataDir: Path) {
        val cmd = LaunchBuilder(ArgumentEngine(os = Os.LINUX))
            .build(plan(dataDir, modernJson), java, tokens(), maxMemoryMb = 4096, extraJvmArgs = listOf("-Dfoo=bar"))
        val mi = cmd.args.indexOf("mc.Main")
        val xmx = cmd.args.indexOf("-Xmx4096M")
        val xms = cmd.args.indexOf("-Xms2048M")
        val foo = cmd.args.indexOf("-Dfoo=bar")
        assertTrue(xmx >= 0 && xmx < xms && xms < foo && foo < mi,
            "顺序应为 Xmx($xmx) < Xms($xms) < extra($foo) < 主类($mi): ${cmd.args.take(12)}")
    }

    @Test
    fun `Xms 下限钳制`(@TempDir dataDir: Path) {
        val b = LaunchBuilder(ArgumentEngine(os = Os.LINUX))
        val small = b.build(plan(dataDir, modernJson), java, tokens(), maxMemoryMb = 128)
        assertTrue("-Xms256M" in small.args, "128/2=64 → 钳制到下限 256: ${small.args.take(8)}")
        val big = b.build(plan(dataDir, modernJson), java, tokens(), maxMemoryMb = 16384)
        assertTrue("-Xms2048M" in big.args, "16384/2=8192 → 钳制到上限 2048: ${big.args.take(8)}")
    }
}
