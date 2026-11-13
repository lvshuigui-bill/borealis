package launcher.ui.model

import org.json.JSONArray
import org.json.JSONObject
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * 启动器 UI 层持久化：实例、账号、设置。
 *
 * 与游戏文件分离：文件都在 dataDir 下（versions / libraries / assets / instances），
 * 这里只保存“用户配置”。写入采用临时文件 + 原子移动，避免半截 JSON。
 */
class ConfigStore(private val dataDir: Path) {

    data class Config(
        val instances: List<Instance> = emptyList(),
        val accounts: List<Account> = emptyList(),
        val activeAccountId: String? = null,
        val selectedId: String? = null,
        val settings: AppSettings = AppSettings(),
    )

    private val file: Path = dataDir.resolve("ui-state.json")

    fun load(): Config {
        if (!Files.isRegularFile(file)) return Config()
        return runCatching {
            val root = JSONObject(Files.readString(file))
            val instances = root.optJSONArray("instances")?.let { arr ->
                (0 until arr.length()).mapNotNull { parseInstance(arr.optJSONObject(it)) }
            } ?: emptyList()
            val accounts = root.optJSONArray("accounts")?.let { arr ->
                (0 until arr.length()).mapNotNull { parseAccount(arr.optJSONObject(it)) }
            } ?: emptyList()
            val settings = root.optJSONObject("settings")?.let { s ->
                AppSettings(
                    defaultMemoryMb = s.optInt("defaultMemoryMb", 4096),
                    downloadConcurrency = s.optInt("downloadConcurrency", 12),
                    autoScrollConsole = s.optBoolean("autoScrollConsole", true),
                    showSnapshotsInWizard = s.optBoolean("showSnapshotsInWizard", false),
                    defaultJavaMajor = s.optInt("defaultJavaMajor", 0).takeIf { it > 0 },
                    fontScale = s.optDouble("fontScale", 1.2).toFloat().coerceIn(0.9f, 1.35f),
                )
            } ?: AppSettings()
            Config(
                instances = instances,
                accounts = accounts,
                activeAccountId = root.optString("activeAccountId").takeIf { it.isNotBlank() },
                selectedId = root.optString("selectedId").takeIf { it.isNotBlank() },
                settings = settings,
            )
        }.getOrElse { Config() }
    }

    @Synchronized
    fun save(config: Config) {
        val root = JSONObject()
        root.put("version", 1)
        root.put("instances", JSONArray().apply { config.instances.forEach { put(instanceJson(it)) } })
        root.put("accounts", JSONArray().apply { config.accounts.forEach { put(accountJson(it)) } })
        root.put("activeAccountId", config.activeAccountId ?: "")
        root.put("selectedId", config.selectedId ?: "")
        root.put(
            "settings",
            JSONObject().apply {
                put("defaultMemoryMb", config.settings.defaultMemoryMb)
                put("downloadConcurrency", config.settings.downloadConcurrency)
                put("autoScrollConsole", config.settings.autoScrollConsole)
                put("showSnapshotsInWizard", config.settings.showSnapshotsInWizard)
                put("defaultJavaMajor", config.settings.defaultJavaMajor ?: 0)
                put("fontScale", config.settings.fontScale.toDouble())
            },
        )
        runCatching {
            Files.createDirectories(dataDir)
            val tmp = dataDir.resolve("ui-state.json.tmp")
            Files.writeString(tmp, root.toString(2))
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
    }

    private fun instanceJson(i: Instance) = JSONObject().apply {
        put("id", i.id)
        put("name", i.name)
        put("versionId", i.versionId)
        put("loader", i.loader.name)
        put("loaderVersion", i.loaderVersion ?: "")
        put("icon", i.icon)
        put("memoryMb", i.memoryMb)
        put("javaMajor", i.javaMajor ?: 0)
        put("jvmArgs", i.jvmArgs)
        put("dir", i.dir)
        put("created", i.created)
        put("lastPlayed", i.lastPlayed ?: 0)
        put("playSeconds", i.playSeconds)
        put("notes", i.notes)
        put("fabricApi", i.fabricApi)
    }

    private fun parseInstance(o: JSONObject?): Instance? {
        o ?: return null
        val name = o.optString("name")
        val version = o.optString("versionId")
        val dir = o.optString("dir")
        if (name.isBlank() || version.isBlank() || dir.isBlank()) return null
        return Instance(
            id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = name,
            versionId = version,
            loader = runCatching { Loader.valueOf(o.optString("loader", "VANILLA")) }.getOrDefault(Loader.VANILLA),
            loaderVersion = o.optString("loaderVersion").takeIf { it.isNotBlank() },
            icon = o.optString("icon", "grass"),
            memoryMb = o.optInt("memoryMb", 4096),
            javaMajor = o.optInt("javaMajor", 0).takeIf { it > 0 },
            jvmArgs = o.optString("jvmArgs"),
            dir = dir,
            created = o.optLong("created", System.currentTimeMillis()),
            lastPlayed = o.optLong("lastPlayed", 0).takeIf { it > 0 },
            playSeconds = o.optLong("playSeconds", 0),
            notes = o.optString("notes"),
            fabricApi = o.optBoolean("fabricApi", true),
        )
    }

    private fun accountJson(a: Account) = JSONObject().apply {
        put("id", a.id)
        put("name", a.name)
        put("type", a.type.name)
        put("avatar", a.avatar)
        put("uuid", a.uuid)
    }

    private fun parseAccount(o: JSONObject?): Account? {
        o ?: return null
        val name = o.optString("name")
        if (name.isBlank()) return null
        return Account(
            id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            name = name,
            type = runCatching { AccountType.valueOf(o.optString("type", "OFFLINE")) }.getOrDefault(AccountType.OFFLINE),
            avatar = o.optString("avatar", "steve"),
            uuid = o.optString("uuid").ifBlank {
                java.util.UUID.nameUUIDFromBytes("OfflinePlayer:$name".toByteArray()).toString()
            },
        )
    }
}
