package launcher.ui.model

import org.json.JSONObject
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

/**
 * 本地模组扫描：直接读 jar 内的 fabric.mod.json / quilt.mod.json / mods.toml，
 * 不依赖任何远端服务。禁用通过重命名 `.jar` ↔ `.jar.disabled` 实现，可逆且游戏端无需额外逻辑。
 */
object ModScanner {

    fun scan(modsDir: Path): List<ModEntry> {
        if (!Files.isDirectory(modsDir)) return emptyList()
        val files = Files.list(modsDir).use { s ->
            s.filter { Files.isRegularFile(it) && isModFile(it.fileName.toString()) }.toList()
        }.sortedBy { it.fileName.toString().lowercase() }

        val parsed = files.map { readOne(it) }
        // Fabric API 等模组会通过 provides 声明自己实现了哪些模块（如 fabric-rendering-v1）。
        val installedIds = parsed.flatMap { listOf(it.modId) + it.provides }.toSet()
        return parsed.map { m ->
            m.copy(
                missingDependencies = m.dependencies.filter { dep ->
                    dep.isNotBlank() && dep !in installedIds && dep !in setOf("minecraft", "java", "fabricloader", "quilt_loader")
                },
            )
        }
    }

    fun isModFile(name: String): Boolean =
        name.endsWith(".jar", ignoreCase = true) || name.endsWith(".jar.disabled", ignoreCase = true)

    fun toggle(file: Path, enabled: Boolean): Path {
        val name = file.fileName.toString()
        val target = when {
            enabled && name.endsWith(".disabled", ignoreCase = true) ->
                file.resolveSibling(name.removeSuffix(".disabled"))
            !enabled && !name.endsWith(".disabled", ignoreCase = true) ->
                file.resolveSibling("$name.disabled")
            else -> return file
        }
        return Files.move(file, target, StandardCopyOption.REPLACE_EXISTING)
    }

    fun delete(files: List<Path>): Int {
        var n = 0
        files.forEach { f ->
            if (runCatching { Files.deleteIfExists(f) }.getOrDefault(false)) n++
        }
        return n
    }

    private fun readOne(file: Path): ModEntry {
        val fileName = file.fileName.toString()
        val enabled = !fileName.endsWith(".disabled", ignoreCase = true)
        val size = runCatching { Files.size(file) }.getOrDefault(0L)
        val fallbackName = fileName
            .removeSuffix(".disabled")
            .removeSuffix(".jar")
        var name = fallbackName
        var id = fallbackName
        var version = "—"
        var description = ""
        var deps: List<String> = emptyList()
        var provides: List<String> = emptyList()

        runCatching {
            ZipFile(file.toFile()).use { zf ->
                val fabric = zf.getEntry("fabric.mod.json")
                val quilt = zf.getEntry("quilt.mod.json")
                val forge = zf.getEntry("META-INF/mods.toml")
                when {
                    fabric != null -> {
                        val o = JSONObject(zf.getInputStream(fabric).bufferedReader().readText())
                        id = o.optString("id", id)
                        name = o.optString("name", name)
                        version = o.optString("version", version)
                        description = when (val d = o.opt("description")) {
                            is String -> d
                            is JSONObject -> d.optString("en_us", "")
                            else -> ""
                        }
                        deps = o.optJSONObject("depends")?.keys()?.asSequence()?.toList() ?: emptyList()
                        provides = parseProvides(o.optJSONArray("provides")) + nestedProvides(zf, o)
                    }
                    quilt != null -> {
                        val o = JSONObject(zf.getInputStream(quilt).bufferedReader().readText())
                        val loader = o.optJSONObject("quilt_loader")
                        id = loader?.optString("id", id) ?: id
                        version = loader?.optString("version", version) ?: version
                        val meta = loader?.optJSONObject("metadata")
                        name = meta?.optString("name", name) ?: name
                        description = meta?.optString("description", "") ?: ""
                        deps = loader?.optJSONObject("depends")?.keys()?.asSequence()?.toList() ?: emptyList()
                        provides = parseProvides(loader?.optJSONArray("provides"))
                    }
                    forge != null -> {
                        val text = zf.getInputStream(forge).bufferedReader().readText()
                        Regex("modId\\s*=\\s*\"([^\"]+)\"").find(text)?.let { id = it.groupValues[1] }
                        Regex("displayName\\s*=\\s*\"([^\"]+)\"").find(text)?.let { name = it.groupValues[1] }
                        Regex("version\\s*=\\s*\"([^\"]+)\"").find(text)?.let { version = it.groupValues[1] }
                        Regex("description\\s*=\\s*'''([\\s\\S]*?)'''").find(text)?.let { description = it.groupValues[1].trim() }
                        Regex("modId\\s*=\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }
                            .filter { it != id }.toList().let { deps = it }
                    }
                }
            }
        }
        return ModEntry(
            fileName = fileName,
            name = name,
            modId = id,
            version = version,
            description = description,
            enabled = enabled,
            size = size,
            dependencies = deps,
            provides = provides,
        )
    }

    /** Fabric API 等聚合模组把子模块放在 META-INF/jars 下的子 jar 中，子模块 id 也算已提供。 */
    private fun nestedProvides(zf: ZipFile, meta: JSONObject): List<String> {
        val jars = meta.optJSONArray("jars") ?: return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until jars.length()) {
            val name = jars.optJSONObject(i)?.optString("file").orEmpty()
            if (name.isBlank()) continue
            val entry = zf.getEntry(if (name.startsWith("META-INF/")) name else "META-INF/jars/$name") ?: continue
            runCatching {
                ZipInputStream(zf.getInputStream(entry)).use { zin ->
                    var e = zin.nextEntry
                    while (e != null) {
                        if (e.name == "fabric.mod.json") {
                            val o = JSONObject(zin.bufferedReader().readText())
                            o.optString("id").takeIf { it.isNotBlank() }?.let { out += it }
                            out += parseProvides(o.optJSONArray("provides"))
                            break
                        }
                        e = zin.nextEntry
                    }
                }
            }
        }
        return out
    }

    private fun parseProvides(arr: org.json.JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            when (val v = arr.opt(i)) {
                is String -> v.takeIf { it.isNotBlank() }
                is JSONObject -> v.optString("id").takeIf { it.isNotBlank() }
                else -> null
            }
        }
    }
}
