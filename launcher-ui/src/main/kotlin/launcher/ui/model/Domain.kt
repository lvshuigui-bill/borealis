package launcher.ui.model

import launcher.core.ManifestVersion
import launcher.jre.JavaInstall
import java.nio.file.Path
import java.util.UUID

// ---------------------------------------------------------------------------
// 实例 / 账号 / 设置
// ---------------------------------------------------------------------------

enum class Loader(val label: String, val supported: Boolean) {
    VANILLA("原版", true),
    FABRIC("Fabric", true),
    FORGE("Forge", false),
    NEOFORGE("NeoForge", false),
    OPTIFINE("OptiFine", false),
}

data class Instance(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val versionId: String,
    val loader: Loader = Loader.VANILLA,
    val loaderVersion: String? = null,
    val icon: String = "grass",
    val memoryMb: Int = 4096,
    val javaMajor: Int? = null,
    val jvmArgs: String = "",
    val dir: String,
    val created: Long = System.currentTimeMillis(),
    val lastPlayed: Long? = null,
    val playSeconds: Long = 0,
    val notes: String = "",
    val fabricApi: Boolean = true,
) {
    val loaderLabel: String get() = if (loader == Loader.VANILLA) "原版" else loader.label
    val gameDir: Path get() = Path.of(dir)
}

enum class AccountType { OFFLINE, MICROSOFT }

data class Account(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: AccountType = AccountType.OFFLINE,
    val avatar: String = "steve",
    val uuid: String = UUID.nameUUIDFromBytes("OfflinePlayer:$name".toByteArray()).toString(),
) {
    val typeLabel: String get() = if (type == AccountType.MICROSOFT) "微软" else "离线"
}

data class AppSettings(
    val defaultMemoryMb: Int = 4096,
    val downloadConcurrency: Int = 12,
    val autoScrollConsole: Boolean = true,
    val showSnapshotsInWizard: Boolean = false,
    val defaultJavaMajor: Int? = null,
    val fontScale: Float = 1.0f,
)

// ---------------------------------------------------------------------------
// 页面 / 详情页签
// ---------------------------------------------------------------------------

enum class Page { HOME, INSTANCES, STORE, SETTINGS, DETAIL, WIZARD }

enum class DetailTab(val label: String) {
    MODS("模组管理"),
    VERSIONS("版本与加载器"),
    FILES("游戏文件"),
    GAME_SETTINGS("游戏设置"),
    MULTIPLAYER("联机"),
    NOTES("备注"),
}

enum class VersionFilter(val label: String, val manifestType: String) {
    RELEASE("正式版", "release"),
    SNAPSHOT("快照版", "snapshot"),
    OLD_BETA("旧版 Beta", "old_beta"),
    OLD_ALPHA("旧版 Alpha", "old_alpha"),
}

// ---------------------------------------------------------------------------
// 模组
// ---------------------------------------------------------------------------

data class ModEntry(
    val fileName: String,
    val name: String,
    val modId: String,
    val version: String,
    val description: String,
    val enabled: Boolean,
    val size: Long,
    val dependencies: List<String> = emptyList(),
    val missingDependencies: List<String> = emptyList(),
    val provides: List<String> = emptyList(),
    val projectId: String? = null,
    val iconUrl: String? = null,
)

// ---------------------------------------------------------------------------
// 内容商店
// ---------------------------------------------------------------------------

enum class ContentTab(val label: String, val projectType: String?) {
    MODS("模组", "mod"),
    MODPACKS("整合包", "modpack"),
    RESOURCEPACKS("资源包", "resourcepack"),
    SHADERS("光影", "shader"),
}

/**
 * 内容工坊的分类：label 用于界面，facet 是 Modrinth 的 category 名称。
 * 不同项目类型（模组 / 整合包 / 资源包 / 光影）的分类互不通用。
 */
data class StoreCategory(val label: String, val facet: String?)

private val storeCategoriesByTab: Map<ContentTab, List<StoreCategory>> = mapOf(
    ContentTab.MODS to listOf(
        StoreCategory("全部", null),
        StoreCategory("优化", "optimization"),
        StoreCategory("科技", "technology"),
        StoreCategory("魔法", "magic"),
        StoreCategory("冒险", "adventure"),
        StoreCategory("农业", "food"),
        StoreCategory("装饰", "decoration"),
        StoreCategory("库", "library"),
        StoreCategory("世界生成", "worldgen"),
        StoreCategory("存储", "storage"),
        StoreCategory("装备", "equipment"),
    ),
    ContentTab.MODPACKS to listOf(
        StoreCategory("全部", null),
        StoreCategory("冒险", "adventure"),
        StoreCategory("挑战", "challenging"),
        StoreCategory("战斗", "combat"),
        StoreCategory("科技", "technology"),
        StoreCategory("魔法", "magic"),
        StoreCategory("优化", "optimization"),
        StoreCategory("任务", "quests"),
        StoreCategory("轻量", "lightweight"),
        StoreCategory("多人", "multiplayer"),
        StoreCategory("综合", "kitchen-sink"),
    ),
    ContentTab.RESOURCEPACKS to listOf(
        StoreCategory("全部", null),
        StoreCategory("写实", "realistic"),
        StoreCategory("简约", "simplistic"),
        StoreCategory("主题", "themed"),
        StoreCategory("方块", "blocks"),
        StoreCategory("物品", "items"),
        StoreCategory("界面", "gui"),
        StoreCategory("环境", "environment"),
        StoreCategory("模型", "models"),
        StoreCategory("音效", "audio"),
        StoreCategory("字体", "fonts"),
        StoreCategory("原版风", "vanilla-like"),
        StoreCategory("微调", "tweaks"),
    ),
    ContentTab.SHADERS to listOf(
        StoreCategory("全部", null),
        StoreCategory("写实", "realistic"),
        StoreCategory("半写实", "semi-realistic"),
        StoreCategory("卡通", "cartoon"),
        StoreCategory("幻想", "fantasy"),
        StoreCategory("氛围", "atmosphere"),
        StoreCategory("阴影", "shadows"),
        StoreCategory("反射", "reflections"),
        StoreCategory("泛光", "bloom"),
        StoreCategory("PBR", "pbr"),
        StoreCategory("低配", "potato"),
        StoreCategory("原版风", "vanilla-like"),
    ),
)

fun storeCategories(tab: ContentTab): List<StoreCategory> = storeCategoriesByTab[tab].orEmpty()

fun storeCategoryFacet(tab: ContentTab, label: String): String? =
    storeCategories(tab).firstOrNull { it.label == label }?.facet

enum class StoreSource(val label: String) { DUAL("双源"), MODRINTH("Modrinth"), CURSEFORGE("CurseForge") }

enum class StoreSort(val label: String, val apiIndex: String) {
    DOWNLOADS("下载量", "downloads"),
    UPDATED("最近更新", "updated"),
    NEWEST("最新发布", "newest"),
    RELEVANCE("相关度", "relevance"),
}

data class StoreItem(
    val projectId: String,
    val slug: String,
    val title: String,
    val description: String,
    val author: String,
    val iconUrl: String?,
    val downloads: Long,
    val updated: String,
    val categories: List<String>,
    val gameVersions: List<String>,
    val loaders: List<String> = emptyList(),
    val projectType: String,
    val source: String,
    val installedVersion: String? = null,
    val latestVersion: String? = null,
    val compatible: Boolean = true,
    val incompatibleReason: String? = null,
)

data class StoreState(
    val tab: ContentTab = ContentTab.MODS,
    val query: String = "",
    val category: String = "全部",
    val source: StoreSource = StoreSource.DUAL,
    val showIncompatible: Boolean = false,
    val sort: StoreSort = StoreSort.RELEVANCE,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val items: List<StoreItem> = emptyList(),
    val totalHits: Int = 0,
    val hiddenIncompatible: Int = 0,
    val featured: StoreItem? = null,
    val error: String? = null,
    val offset: Int = 0,
    val targetId: String? = null,
    val selectedItem: StoreItem? = null,
)

data class VersionMeta(
    val javaMajor: Int,
    val clientSize: Long,
    val releaseTime: String,
)

// ---------------------------------------------------------------------------
// 新建实例向导
// ---------------------------------------------------------------------------

enum class WizardSource(val label: String) { GAME_VERSION("游戏版本"), MODPACK("整合包"), IMPORT("导入文件") }

data class WizardState(
    val step: Int = 1,
    val source: WizardSource = WizardSource.GAME_VERSION,
    val versionType: VersionFilter = VersionFilter.RELEASE,
    val versionQuery: String = "",
    val selectedVersion: String = "",
    val loader: Loader = Loader.VANILLA,
    val loaderVersion: String? = null,
    val name: String = "",
    val icon: String = "grass",
    val dir: String = "",
    val memoryMb: Int = 4096,
    val javaMajor: Int? = null,
    val jvmArgs: String = "",
    val fabricApi: Boolean = true,
    val creating: Boolean = false,
)

// ---------------------------------------------------------------------------
// 控制台 / 任务 / 运行态
// ---------------------------------------------------------------------------

enum class ConsoleTab { STDOUT, STDERR }

enum class LogLevel(val label: String) {
    ALL("全部"), INFO("INFO"), WARN("WARN"), ERROR("ERROR");

    fun matches(line: ConsoleLine): Boolean = when (this) {
        ALL -> true
        INFO -> line.level == "INFO"
        WARN -> line.level == "WARN"
        ERROR -> line.level == "ERROR"
    }
}

data class ConsoleLine(
    val time: String,
    val level: String,
    val stream: ConsoleTab,
    val text: String,
)

enum class TaskStatus { RUNNING, VERIFYING, DONE, FAILED, CANCELED }

data class UiTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val progress: Float? = null,
    val status: TaskStatus = TaskStatus.RUNNING,
    val kind: String = "download",
)

enum class BusyKind { GAME_DOWNLOAD, GAME_VERIFY, JAVA, LAUNCH, MOD_INSTALL, MODPACK, VERSION_SWITCH }

data class Busy(
    val kind: BusyKind,
    val label: String,
    val percent: Float? = null,
    val cancelable: Boolean = true,
)

data class RunningInfo(
    val instanceId: String,
    val pid: Long?,
    val startedAt: Long,
    val logFile: Path,
)

data class CrashInfo(
    val instanceId: String,
    val exitCode: Int,
    val logFile: Path,
    val at: Long = System.currentTimeMillis(),
    val lines: List<ConsoleLine> = emptyList(),
)

// ---------------------------------------------------------------------------
// 派生：启动按钮状态机 S0–S7
// ---------------------------------------------------------------------------

enum class LaunchState { S0_NO_ACCOUNT, S1_NO_INSTANCE, S2_DOWNLOADING, S3_VERIFYING, S4_MISSING_JAVA, S5_READY, S6_RUNNING, S7_CRASHED }

// ---------------------------------------------------------------------------
// 聚合状态
// ---------------------------------------------------------------------------

data class State(
    val manifest: List<ManifestVersion> = emptyList(),
    val manifestLoading: Boolean = true,
    val instances: List<Instance> = emptyList(),
    val selectedId: String? = null,
    val accounts: List<Account> = emptyList(),
    val activeAccountId: String? = null,
    val settings: AppSettings = AppSettings(),
    val page: Page = Page.HOME,
    val detailTab: DetailTab = DetailTab.MODS,
    val requiredJava: Int? = null,
    val javaInstall: JavaInstall? = null,
    val javaList: List<JavaInstall> = emptyList(),
    val installed: Boolean = false,
    val assetCount: Int = 0,
    val mods: List<ModEntry> = emptyList(),
    val modsLoading: Boolean = false,
    val busy: Busy? = null,
    val tasks: List<UiTask> = emptyList(),
    val trayOpen: Boolean = false,
    val consoleExpanded: Boolean = false,
    val consoleTab: ConsoleTab = ConsoleTab.STDOUT,
    val consoleLevel: LogLevel = LogLevel.ALL,
    val consoleAutoScroll: Boolean = true,
    val lines: List<ConsoleLine> = emptyList(),
    val running: RunningInfo? = null,
    val crash: CrashInfo? = null,
    val error: String? = null,
    val toast: String? = null,
    val versionMeta: Map<String, VersionMeta> = emptyMap(),
    val versionsLoading: Boolean = false,
    val versionFilter: VersionFilter = VersionFilter.RELEASE,
    val versionQuery: String = "",
    val loaderVersions: List<String> = emptyList(),
    val store: StoreState = StoreState(),
    val wizard: WizardState = WizardState(),
    val instanceSizes: Map<String, Long> = emptyMap(),
    val installedVersions: Set<String> = emptySet(),
    val worldCounts: Map<String, Int> = emptyMap(),
    val accountMenuOpen: Boolean = false,
    val instanceMenuOpen: Boolean = false,
    val playMenuOpen: Boolean = false,
    val modsSelection: Set<String> = emptySet(),
    val confirmDeleteInstance: Instance? = null,
    val renameInstance: Instance? = null,
    val addAccountOpen: Boolean = false,
    val aboutOpen: Boolean = false,
    val editName: String = "",
    val editAccountName: String = "",
) {
    val selected: Instance? get() = instances.firstOrNull { it.id == selectedId }
    val activeAccount: Account? get() = accounts.firstOrNull { it.id == activeAccountId }
    val installedMods: List<ModEntry> get() = mods.filter { it.enabled }

    val launchState: LaunchState
        get() = when {
            busy?.kind == BusyKind.GAME_DOWNLOAD || busy?.kind == BusyKind.VERSION_SWITCH -> LaunchState.S2_DOWNLOADING
            busy?.kind == BusyKind.GAME_VERIFY -> LaunchState.S3_VERIFYING
            busy?.kind == BusyKind.JAVA -> LaunchState.S4_MISSING_JAVA
            running != null -> LaunchState.S6_RUNNING
            crash != null -> LaunchState.S7_CRASHED
            activeAccount == null -> LaunchState.S0_NO_ACCOUNT
            selected == null -> LaunchState.S1_NO_INSTANCE
            javaInstall == null && requiredJava != null -> LaunchState.S4_MISSING_JAVA
            else -> LaunchState.S5_READY
        }
}
