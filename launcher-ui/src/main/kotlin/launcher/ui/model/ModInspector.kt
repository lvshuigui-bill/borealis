package launcher.ui.model

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 从 jar 元数据里读到的最小信息。 */
private data class RawMod(
    val file: Path,
    val name: String,
    val id: String,
    val version: String,
    val description: String,
    val depends: Map<String, String>,
    val provides: List<String>,
)

/**
 * 模组扫描器：直接读取 jar 内的 fabric.mod.json / mods.toml / mcmod.info。
 * 禁用通过文件名后缀 .disabled 表达，与游戏加载器行为一致。
 */
object ModInspector {

    private val builtinDependencies = setOf(
        "minecraft", "java", "fabricloader", "fabric", "forge", "neoforge", "quilt_loader",
    )

    suspend fun scan(modsDir: Path): List<ModEntry> = withContext(Dispatchers.IO) {
        if (!Files.isDirectory(modsDir)) return@withContext emptyList()
        val raw = Files.list(modsDir).use { list ->
            list.filter { Files.isRegularFile(it) }
                .filter { it.fileName.toString().endsWith(".jar") || it.fileName.toString().endsWith(".jar.disabled") }
                .map { readRaw(it) }
                .toList()
        }
        val ids = raw.flatMap { listOf(it.id) + it.provides }.map { it.lowercase() }.toSet()
        // Fabric API 自带大量 fabric-* 模块，不再单独注册 provides，安装后视为满足。
        val hasFabricApi = raw.any { it.id.equals("fabric-api", true) || it.name.contains("Fabric API", true) }
        raw.map { r ->
            val missing = r.depends.keys.filter { dep ->
                val key = dep.lowercase()
                key !in builtinDependencies && key !in ids && !(hasFabricApi && key.startsWith("fabric-"))
            }.distinct()
            ModEntry(
                fileName = r.file.fileName.toString(),
                name = r.name,
                modId = r.id,
                version = r.version,
                description = r.description,
                enabled = !r.file.fileName.toString().endsWith(".disabled"),
                size = runCatching { Files.size(r.file) }.getOrDefault(0L),
                dependencies = r.depends.keys.toList(),
                missingDependencies = missing,
                provides = r.provides,
            )
        }.sortedWith(compareByDescending<ModEntry> { it.enabled }.thenBy { it.name.lowercase() })
    }

    @Synchronized
    fun toggle(modsDir: Path, fileName: String): Boolean {
        val src = modsDir.resolve(fileName)
        if (!Files.isRegularFile(src)) return false
        val target = if (fileName.endsWith(".disabled")) {
            modsDir.resolve(fileName.removeSuffix(".disabled"))
        } else {
            modsDir.resolve(fileName + ".disabled")
        }
        if (Files.exists(target)) return false
        return runCatching { Files.move(src, target, StandardCopyOption.ATOMIC_MOVE); true }.getOrDefault(false)
    }

    fun importFiles(modsDir: Path, files: List<Path>): List<Path> = runCatching {
        Files.createDirectories(modsDir)
        files.filter { Files.isRegularFile(it) && it.fileName.toString().endsWith(".jar", true) }.map { src ->
            var dest = modsDir.resolve(src.fileName.toString())
            var n = 1
            while (Files.exists(dest)) {
                dest = modsDir.resolve(src.fileName.toString().removeSuffix(".jar") + "-" + n + ".jar")
                n++
            }
            Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING)
            dest
        }
    }.getOrDefault(emptyList())

    fun delete(modsDir: Path, fileName: String): Boolean =
        runCatching { Files.deleteIfExists(modsDir.resolve(fileName)) }.getOrDefault(false)

    private fun readRaw(file: Path): RawMod {
        val fileName = file.fileName.toString()
        val fallbackName = fileName.removeSuffix(".disabled").removeSuffix(".jar").ifBlank { fileName }
        return runCatching {
            ZipFile(file.toFile()).use { zip ->
                fun text(path: String): String? = zip.getEntry(path)?.let { entry ->
                    zip.getInputStream(entry).bufferedReader().use { it.readText() }
                }
                text("fabric.mod.json")?.let { return@use parseFabric(file, it, fallbackName) }
                text("META-INF/neoforge.mods.toml")?.let { return@use parseToml(file, it, fallbackName) }
                text("META-INF/mods.toml")?.let { return@use parseToml(file, it, fallbackName) }
                text("mcmod.info")?.let { return@use parseMcmod(file, it, fallbackName) }
                null
            } ?: fallback(file, fallbackName)
        }.getOrElse { fallback(file, fallbackName) }
    }

    private fun parseFabric(file: Path, json: String, fallbackName: String): RawMod {
        val o = JSONObject(json)
        val depends = LinkedHashMap<String, String>()
        o.optJSONObject("depends")?.let { d ->
            for (key in d.keys()) {
                val value = d.opt(key)
                if (value != null) depends[key] = value.toString()
            }
        }
        val provides = o.optJSONArray("provides")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.orEmpty()
        return RawMod(
            file = file,
            name = o.optString("name").takeIf { it.isNotBlank() } ?: fallbackName,
            id = o.optString("id").takeIf { it.isNotBlank() } ?: fallbackName,
            version = o.optString("version").takeIf { it.isNotBlank() } ?: "—",
            description = o.optString("description").takeIf { it.isNotBlank() } ?: "",
            depends = depends,
            provides = provides,
        )
    }

    private fun parseToml(file: Path, text: String, fallbackName: String): RawMod {
        var id = ""
        var name = ""
        var version = ""
        var description = ""
        val depends = LinkedHashMap<String, String>()
        var inDependencies = false
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.startsWith("[[")) {
                inDependencies = line.startsWith("[[dependencies")
                continue
            }
            if (line.startsWith("[")) {
                inDependencies = false
                continue
            }
            val key = line.substringBefore('=', "").trim()
            val value = line.substringAfter('=', "").trim().trim('"')
            when (key) {
                "modId" -> if (inDependencies) {
                    if (value.isNotBlank()) depends[value] = "required"
                } else if (id.isBlank()) id = value
                "displayName" -> if (name.isBlank()) name = value
                "version" -> if (version.isBlank()) version = value
                "description" -> if (description.isBlank()) description = value.substringBefore("\n")
                "mandatory" -> if (inDependencies && !value.equals("true", true)) {
                    depends.keys.lastOrNull()?.let { depends.remove(it) }
                }
            }
        }
        return RawMod(
            file = file,
            name = name.ifBlank { fallbackName },
            id = id.ifBlank { fallbackName },
            version = version.ifBlank { "—" },
            description = description,
            depends = depends,
            provides = emptyList(),
        )
    }

    private fun parseMcmod(file: Path, json: String, fallbackName: String): RawMod {
        val arr = JSONArray(json)
        val o = if (arr.length() > 0) arr.optJSONObject(0) else null
        if (o == null) return fallback(file, fallbackName)
        val depends = LinkedHashMap<String, String>()
        o.optJSONArray("requiredMods")?.let { req ->
            (0 until req.length()).mapNotNull { req.optString(it) }.forEach { depends[it] = "required" }
        }
        return RawMod(
            file = file,
            name = o.optString("name").ifBlank { fallbackName },
            id = o.optString("modid").ifBlank { fallbackName },
            version = o.optString("version").ifBlank { "—" },
            description = o.optString("description"),
            depends = depends,
            provides = emptyList(),
        )
    }

    private fun fallback(file: Path, name: String) = RawMod(
        file = file,
        name = name,
        id = name,
        version = "—",
        description = "未提供模组元数据",
        depends = emptyMap(),
        provides = emptyList(),
    )
}

/**
 * 每个实例的内容索引：记录从商店安装的 projectId 与版本号，
 * 用于商店卡片的「已安装」状态与后续管理。
 */
object ContentIndex {

    private const val FILE = ".borealis-content.json"

    fun read(instance: Instance): Map<String, String> = runCatching {
        val path = instance.gameDir.resolve(FILE)
        if (!Files.isRegularFile(path)) return@runCatching emptyMap()
        val root = JSONObject(Files.readString(path))
        val out = LinkedHashMap<String, String>()
        for (key in root.keys()) out[key] = root.optString(key)
        out
    }.getOrDefault(emptyMap())

    @Synchronized
    fun record(instance: Instance, projectId: String, version: String) {
        val map = read(instance).toMutableMap()
        map[projectId] = version
        write(instance, map)
    }

    @Synchronized
    fun forget(instance: Instance, projectId: String) {
        val map = read(instance).toMutableMap()
        map.remove(projectId)
        write(instance, map)
    }

    private fun write(instance: Instance, map: Map<String, String>) {
        runCatching {
            Files.createDirectories(instance.gameDir)
            val root = JSONObject()
            map.forEach { (k, v) -> root.put(k, v) }
            Files.writeString(instance.gameDir.resolve(FILE), root.toString(2))
        }
    }
}
