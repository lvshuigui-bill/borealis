package launcher.ui.model

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户配置持久化：实例、账号、设置与当前选择。
 *
 * 游戏文件保存在数据目录的 versions / libraries / assets / instances 下；
 * 这里只保存「用户配置」，并沿用 ui-state.json 的结构，已有玩家数据无需迁移。
 * 写入采用临时文件 + 原子移动，close() 会等待最后一笔写盘，避免退出丢状态。
 */
class ConfigRepository(private val dataDir: Path) {

    data class Snapshot(
        val instances: List<Instance> = emptyList(),
        val accounts: List<Account> = emptyList(),
        val activeAccountId: String? = null,
        val selectedId: String? = null,
        val settings: AppSettings = AppSettings(),
    )

    private val file: Path = dataDir.resolve("ui-state.json")

    fun load(): Snapshot {
        if (!Files.isRegularFile(file)) return Snapshot()
        return runCatching {
            val root = JSONObject(Files.readString(file))
            val instances = root.optJSONArray("instances")?.let { arr ->
                (0 until arr.length()).mapNotNull { parseInstance(arr.optJSONObject(it)) }
            }.orEmpty()
            val accounts = root.optJSONArray("accounts")?.let { arr ->
                (0 until arr.length()).mapNotNull { parseAccount(arr.optJSONObject(it)) }
            }.orEmpty()
            val settings = root.optJSONObject("settings")?.let { s ->
                AppSettings(
                    defaultMemoryMb = s.optInt("defaultMemoryMb", 4096).coerceIn(512, 65536),
                    downloadConcurrency = s.optInt("downloadConcurrency", 12).coerceIn(1, 32),
                    autoScrollConsole = s.optBoolean("autoScrollConsole", true),
                    showSnapshotsInWizard = s.optBoolean("showSnapshotsInWizard", false),
                    defaultJavaMajor = s.optInt("defaultJavaMajor", 0).takeIf { it > 0 },
                    fontScale = s.optDouble("fontScale", 1.0).toFloat().coerceIn(0.9f, 1.35f),
                )
            } ?: AppSettings()
            Snapshot(
                instances = instances,
                accounts = accounts,
                activeAccountId = root.optString("activeAccountId").takeIf { it.isNotBlank() },
                selectedId = root.optString("selectedId").takeIf { it.isNotBlank() },
                settings = settings,
            )
        }.getOrElse { Snapshot() }
    }

    @Synchronized
    fun save(state: State) {
        val root = JSONObject()
        root.put("version", 1)
        root.put("instances", JSONArray().apply { state.instances.forEach { put(instanceJson(it)) } })
        root.put("accounts", JSONArray().apply { state.accounts.forEach { put(accountJson(it)) } })
        root.put("activeAccountId", state.activeAccountId ?: "")
        root.put("selectedId", state.selectedId ?: "")
        root.put("settings", JSONObject().apply {
            put("defaultMemoryMb", state.settings.defaultMemoryMb)
            put("downloadConcurrency", state.settings.downloadConcurrency)
            put("autoScrollConsole", state.settings.autoScrollConsole)
            put("showSnapshotsInWizard", state.settings.showSnapshotsInWizard)
            put("defaultJavaMajor", state.settings.defaultJavaMajor ?: 0)
            put("fontScale", state.settings.fontScale.toDouble())
        })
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
        val name = o.optString("name").trim()
        val version = o.optString("versionId").trim()
        val dir = o.optString("dir").trim()
        if (name.isBlank() || version.isBlank() || dir.isBlank()) return null
        return Instance(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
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
        val name = o.optString("name").trim()
        if (name.isBlank()) return null
        return Account(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = name,
            type = runCatching { AccountType.valueOf(o.optString("type", "OFFLINE")) }.getOrDefault(AccountType.OFFLINE),
            // 旧配置里第二人物代号为 "bob"，统一映射为游戏官方的 alex
            avatar = o.optString("avatar", "steve").let { if (it == "bob") "alex" else it },
            uuid = o.optString("uuid").ifBlank { UUID.nameUUIDFromBytes("OfflinePlayer:$name".toByteArray()).toString() },
        )
    }
}
