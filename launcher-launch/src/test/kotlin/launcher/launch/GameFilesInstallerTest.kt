package launcher.launch

import launcher.core.ArgumentEngine
import launcher.core.MojangJson
import launcher.core.Os
import launcher.core.VersionInfo
import org.json.JSONObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.ZipOutputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 安装计划（buildPlan）与 natives 展开（extractNatives）。
 * 用内联 version.json 构造数据，不触网。
 */
class GameFilesInstallerTest {

    private val modernJson = """
        {
          "id":"v1","type":"release","mainClass":"mc.Main",
          "arguments":{"jvm":["-cp","${'$'}{classpath}"],"game":["--x"]},
          "javaVersion":{"majorVersion":21},
          "downloads":{"client":{"url":"https://x/c.jar","sha1":"c1","size":10}},
          "libraries":[
            {"name":"org.a:lib:1.0","downloads":{"artifact":{"url":"https://x/lib.jar","sha1":"l1","size":10,"path":"org/a/lib/1.0/lib-1.0.jar"}}},
            {"name":"org.a:lib:1.0:natives-linux","rules":[{"action":"allow","os":{"name":"linux"}}],
             "downloads":{"artifact":{"url":"https://x/ln.jar","sha1":"ln","size":10,"path":"org/a/lib/1.0/lib-1.0-natives-linux.jar"}}},
            {"name":"org.a:lib:1.0:natives-windows","rules":[{"action":"allow","os":{"name":"windows"}}],
             "downloads":{"artifact":{"url":"https://x/lw.jar","sha1":"lw","size":10,"path":"org/a/lib/1.0/lib-1.0-natives-windows.jar"}}}
          ],
          "assets":"idx1",
          "assetIndex":{"url":"https://x/ai.json","sha1":"ai","size":5}
        }
    """.trimIndent()

    private val legacyJson = """
        {
          "id":"v1.8","type":"release","mainClass":"mc.Main",
          "minecraftArguments":"--name ${'$'}{auth_player_name}",
          "downloads":{"client":{"url":"https://x/c89.jar","sha1":"c89","size":10}},
          "libraries":[
            {"name":"org.lwjgl:lwjgl:2.9.4","url":"https://x/lwjgl.jar","url_hash":"h0","size":5,
             "natives":{"linux":"natives-linux","windows":"natives-windows"},
             "downloads":{"classifiers":{"natives-linux":{"url":"https://x/lwjgl-nl.jar","sha1":"hl","size":5,"path":"org/lwjgl/lwjgl/2.9.4/lwjgl-2.9.4-natives-linux.jar"}}}}
          ],
          "assets":"legacy"
        }
    """.trimIndent()

    private fun info(json: String): VersionInfo = MojangJson.parseVersion(JSONObject(json))

    @Test
    fun `现代格式 classpath 与 natives 分离，客户端 jar 殿后`(@TempDir dataDir: Path) = kotlinx.coroutines.runBlocking {
        val installer = GameFilesInstaller(dataDir)
        val plan = installer.buildPlan(info(modernJson), null, includeAssets = false)
        // natives-windows 被 rules 排除（linux 机）；natives-linux 进 nativeJars 不进 classpath
        assertEquals(2, plan.classpathJars.size, plan.classpathJars.toString())
        assertEquals(1, plan.nativeJars.size, plan.nativeJars.toString())
        assertTrue(plan.classpathJars.last().fileName.toString() == "v1.jar", "客户端 jar 应在 classpath 末尾")
        assertTrue(plan.classpathJars[0].toString().endsWith("org/a/lib/1.0/lib-1.0.jar"))
        assertEquals(3, plan.files.size, "lib + natives-linux + client")
        assertEquals(0, plan.assetsCount)
        assertEquals(dataDir.resolve("versions/v1"), plan.versionDir)
    }

    @Test
    fun `旧格式 主 artifact 上 classpath，classifier 上 natives`(@TempDir dataDir: Path) = kotlinx.coroutines.runBlocking {
        val installer = GameFilesInstaller(dataDir)
        val plan = installer.buildPlan(info(legacyJson), null, includeAssets = false)
        assertEquals(2, plan.classpathJars.size, plan.classpathJars.toString())
        assertEquals(1, plan.nativeJars.size, plan.nativeJars.toString())
        assertTrue(plan.nativeJars[0].toString().endsWith("lwjgl-2.9.4-natives-linux.jar"))
        assertEquals(3, plan.files.size, "主 lib + classifier + client")
    }

    @Test
    fun `assets 纳入计划：索引 + 对象按 hash 前两段路径`(@TempDir dataDir: Path) = kotlinx.coroutines.runBlocking {
        val installer = GameFilesInstaller(dataDir)
        val index = launcher.core.AssetIndex(
            id = "idx1",
            objects = linkedMapOf(
                "icon.png" to launcher.core.AssetObject("ab12cd", 100),
                "click.ogg" to launcher.core.AssetObject("ef9012", 10),
            ),
        )
        val plan = installer.buildPlan(info(modernJson), index, includeAssets = true)
        assertEquals(2, plan.assetsCount)
        val indexTask = plan.files.first { it.label.startsWith("assets-index") }
        assertTrue(indexTask.dest.toString().endsWith("assets/indexes/idx1.json"), indexTask.dest.toString())
        val objTask = plan.files.first { it.label == "assets:icon.png" }
        assertTrue(objTask.dest.toString().endsWith("assets/objects/ab/ab12cd"), objTask.dest.toString())
        assertTrue(objTask.url == launcher.core.AssetIndex.objectUrl("ab12cd"))
        // includeAssets=false 时不产生 assets 任务
        val none = installer.buildPlan(info(modernJson), index, includeAssets = false)
        assertEquals(0, none.assetsCount)
        assertTrue(none.files.none { it.label.startsWith("assets") })
    }

    @Test
    fun `extractNatives 布局 保留路径+扁平副本+scratch 目录 且幂等`(@TempDir dataDir: Path) = kotlinx.coroutines.runBlocking {
        val installer = GameFilesInstaller(dataDir)
        // 造一个 natives jar：深层 .so + 根文件 + META-INF（应被跳过）
        val jar = dataDir.resolve("fake-native.jar")
        ZipOutputStream(Files.newOutputStream(jar)).use { z ->
            fun put(name: String, data: ByteArray) {
                z.putNextEntry(java.util.zip.ZipEntry(name)); z.write(data); z.closeEntry()
            }
            put("linux/x64/org/lwjgl/liblwjgl.so", "SO-BYTES".toByteArray())
            put("top.bin", "TOP".toByteArray())
            put("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n".toByteArray())
        }
        val info = info(modernJson)
        val full = installer.buildPlan(info, null, includeAssets = false)
        val plan = full.copy(nativeJars = listOf(jar))

        val n = installer.extractNatives(plan)
        assertEquals(2, n, "两个非 META-INF 文件")
        val nd = plan.nativesDir
        assertTrue(Files.exists(nd.resolve("linux/x64/org/lwjgl/liblwjgl.so")), "jar 内路径保留")
        assertTrue(Files.exists(nd.resolve("liblwjgl.so")), "扁平副本（natives/ 根）")
        assertTrue(Files.exists(nd.resolve("java/liblwjgl.so")), "扁平副本（natives/java/）")
        assertEquals("TOP", Files.readString(nd.resolve("top.bin")))
        assertFalse(Files.exists(nd.resolve("java/top.bin")), "根文件不需要扁平副本")
        assertFalse(Files.exists(nd.resolve("META-INF")), "META-INF 不展开")
        for (s in listOf("java", "jna", "lwjgl", "netty")) assertTrue(Files.isDirectory(nd.resolve(s)), "scratch $s")

        // 幂等：指纹一致 → 0
        assertEquals(0, installer.extractNatives(plan))
    }

    @Test
    fun `zip 路径穿越被拒绝`(@TempDir dataDir: Path) = kotlinx.coroutines.runBlocking {
        val installer = GameFilesInstaller(dataDir)
        val jar = dataDir.resolve("evil.jar")
        ZipOutputStream(Files.newOutputStream(jar)).use { z ->
            z.putNextEntry(java.util.zip.ZipEntry("../evil.so")); z.write("x".toByteArray()); z.closeEntry()
        }
        val plan = installer.buildPlan(info(modernJson), null, includeAssets = false)
            .copy(nativeJars = listOf(jar))
        assertFailsWith<IllegalArgumentException> { installer.extractNatives(plan) }
    }
}
