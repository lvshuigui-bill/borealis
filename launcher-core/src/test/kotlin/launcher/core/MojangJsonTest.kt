package launcher.core

import org.json.JSONObject
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MojangJsonTest {

    @Test
    fun `parseManifest 兼容 releaseTime 与 time 两种字段`() {
        val raw = JSONObject(
            """{"versions":[
                {"id":"1.21.4","type":"release","url":"u1","releaseTime":"2025-07-17T00:00:00Z","sha1":"s1"},
                {"id":"1.8.9","type":"release","url":"u2","time":"2016-02-29T00:00:00Z"}
            ]}"""
        )
        val list = MojangJson.parseManifest(raw)
        assertEquals(2, list.size)
        assertEquals("1.21.4", list[0].id)
        assertEquals("release", list[0].type)
        assertEquals("s1", list[0].sha1)
        assertEquals("2016-02-29T00:00:00Z", list[1].releaseTime)
        assertEquals("", list[1].sha1)
    }

    @Test
    fun `parseVersion 现代格式 arguments 分支`() {
        val raw = JSONObject(
            """{
              "id":"21.4","type":"release","mainClass":"net.minecraft.client.main.Main",
              "arguments":{
                "jvm":["-Xss1M","-Djava.library.path=${'$'}{natives_directory}","-cp","${'$'}{classpath}",
                        {"rules":[{"action":"disallow","os":{"name":"linux"}}],"value":"-Dwin=true"}],
                "game":["--username","${'$'}{auth_player_name}","--version","${'$'}{version_name}"]
              },
              "javaVersion":{"component":"runtime","majorVersion":21},
              "downloads":{"client":{"url":"https://x/client.jar","sha1":"c1","size":100}},
              "libraries":[
                {"name":"org.lwjgl:lwjgl:3.3.3",
                 "downloads":{"artifact":{"url":"https://x/l1.jar","sha1":"l1","size":10,"path":"org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3.jar"}}},
                {"name":"org.lwjgl:lwjgl:3.3.3:natives-linux",
                 "rules":[{"action":"allow","os":{"name":"linux"}}],
                 "downloads":{"artifact":{"url":"https://x/ln.jar","sha1":"ln","size":10,"path":"org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3-natives-linux.jar"}}},
                {"name":"org.lwjgl:lwjgl:3.3.3:natives-windows",
                 "rules":[{"action":"allow","os":{"name":"windows"}}],
                 "downloads":{"artifact":{"url":"https://x/lw.jar","sha1":"lw","size":10,"path":"org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3-natives-windows.jar"}}}
              ],
              "assets":"17",
              "assetIndex":{"url":"https://x/ai.json","sha1":"ai","size":5}
            }"""
        )
        val v = MojangJson.parseVersion(raw)
        assertEquals("21.4", v.id)
        assertEquals("net.minecraft.client.main.Main", v.mainClass)
        assertEquals(21, v.javaMajorVersion)
        // arguments 原样保留（含带 rules 的对象），由 ArgumentEngine 在解析期过滤
        assertEquals(5, v.jvmArguments.size)
        assertEquals(4, v.gameArguments.size)
        assertNull(v.minecraftArguments)
        assertEquals("https://x/client.jar", v.client?.url)
        assertEquals("17", v.assetsId)
        assertEquals("ai", v.assetIndex?.sha1)
        assertEquals(3, v.libraries.size)
        assertNull(v.libraries[0].nativesKey)
        assertEquals("natives-linux", v.libraries[1].nativesKey)
        assertEquals("natives-windows", v.libraries[2].nativesKey)
        assertEquals("org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3.jar", v.libraries[0].artifact?.path)
    }

    @Test
    fun `parseVersion 旧格式 minecraftArguments 分支`() {
        val raw = JSONObject(
            """{
              "id":"1.8.9","type":"release","mainClass":"net.minecraft.client.main.Main",
              "minecraftArguments":"--username ${'$'}{auth_player_name} --version ${'$'}{version_name}",
              "downloads":{"client":{"url":"https://x/c89.jar","sha1":"c89","size":10}},
              "libraries":[
                {"name":"org.lwjgl:lwjgl:2.9.4","url":"https://x/lwjgl.jar","url_hash":"h0","size":5,
                 "natives":{"linux":"natives-linux","windows":"natives-windows"},
                 "downloads":{"classifiers":{"natives-linux":{"url":"https://x/lwjgl-nl.jar","sha1":"hl","size":5,"path":"org/lwjgl/lwjgl/2.9.4/lwjgl-2.9.4-natives-linux.jar"}}}}
              ],
              "assets":"legacy",
              "assetIndex":{"url":"https://x/ai89.json","sha1":"ai89","size":5}
            }"""
        )
        val v = MojangJson.parseVersion(raw)
        assertEquals("1.8.9", v.id)
        assertTrue(v.jvmArguments.isEmpty())
        assertTrue(v.gameArguments.isEmpty())
        assertNull(v.javaMajorVersion)
        assertTrue(v.minecraftArguments!!.contains("--username"))
        val lib = v.libraries.single()
        assertEquals("https://x/lwjgl.jar", lib.artifact?.url)
        assertEquals("h0", lib.artifact?.sha1)
        assertNull(lib.nativesKey) // 旧格式没有 :natives-* 名称
        assertEquals("natives-linux", lib.legacyNativesClassifier(Os.LINUX))
        assertEquals("https://x/lwjgl-nl.jar", lib.classifiers["natives-linux"]?.url)
    }

    @Test
    fun `parseVersion 缺失字段安全回退`() {
        val v = MojangJson.parseVersion(JSONObject("""{"id":"x","mainClass":"  "}"""))
        assertEquals("x", v.id)
        assertNull(v.mainClass) // 空白 mainClass 视为缺失
        assertNull(v.client)
        assertNull(v.assetIndex)
        assertTrue(v.libraries.isEmpty())
        assertEquals("release", v.type) // 缺省
    }

    @Test
    fun `parseAssetIndex 与 objectUrl 前两段路径`() {
        val raw = JSONObject(
            """{"id":"17","objects":{
                "textures/blocks/grass.png":{"hash":"ab12cd34","size":1024},
                "sounds/click.ogg":{"hash":"ef56","size":10}
            }}"""
        )
        val idx = MojangJson.parseAssetIndex(raw)
        assertEquals("17", idx.id)
        assertEquals(2, idx.objects.size)
        assertEquals(1024, idx.objects["textures/blocks/grass.png"]?.size)
        assertEquals("https://resources.download.minecraft.net/ab/ab12cd34", AssetIndex.objectUrl("ab12cd34"))
        assertEquals("https://resources.download.minecraft.net/ef/ef56", AssetIndex.objectUrl("ef56"))
    }
}
