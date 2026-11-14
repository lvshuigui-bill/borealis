package launcher.ui.model

import java.nio.file.Files
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// 新建实例向导
// ---------------------------------------------------------------------------

fun LauncherModel.openWizard() {
    val s = state.value
    val base = s.selected?.versionId
        ?: s.manifest.firstOrNull { it.type == "release" }?.id
        ?: s.installedVersions.firstOrNull()
        ?: "1.21.11"
    val loader = if (s.selected?.loader == Loader.FABRIC) Loader.FABRIC else Loader.VANILLA
    update {
        it.copy(
            page = Page.WIZARD,
            wizard = WizardState(
                step = 1,
                selectedVersion = base,
                loader = loader,
                memoryMb = it.settings.defaultMemoryMb,
            ),
            consoleExpanded = false,
            accountMenuOpen = false,
            instanceMenuOpen = false,
            playMenuOpen = false,
        )
    }
    if (s.manifest.isEmpty()) scope.launch { loadManifestInternal() }
    if (loader == Loader.FABRIC) loadLoaderVersions(base)
    else scope.launch {
        val versions = withContext(Dispatchers.IO) { runCatching { FabricService.loaderVersions(base) }.getOrDefault(emptyList()) }
        update { it.copy(loaderVersions = versions) }
    }
}

fun LauncherModel.openWizardForVersion(versionId: String) {
    openWizard()
    update { it.copy(wizard = it.wizard.copy(selectedVersion = versionId, loaderVersion = null)) }
    if (state.value.wizard.loader == Loader.FABRIC) loadLoaderVersions(versionId)
}

fun LauncherModel.closeWizard() = update { it.copy(page = Page.INSTANCES) }

fun LauncherModel.wizardSetSource(source: WizardSource) {
    if (source != WizardSource.GAME_VERSION) {
        toast("该来源将在后续版本开放；当前请选择游戏版本")
        return
    }
    update { it.copy(wizard = it.wizard.copy(source = source)) }
}

fun LauncherModel.wizardSetVersionType(filter: VersionFilter) {
    update { it.copy(wizard = it.wizard.copy(versionType = filter)) }
    loadVersionMetas(filter)
}

fun LauncherModel.wizardSetQuery(query: String) = update { it.copy(wizard = it.wizard.copy(versionQuery = query)) }

fun LauncherModel.wizardSelectVersion(version: String) {
    update { it.copy(wizard = it.wizard.copy(selectedVersion = version, loaderVersion = null)) }
    if (state.value.wizard.loader == Loader.FABRIC) loadLoaderVersions(version)
}

fun LauncherModel.wizardSetLoader(loader: Loader) {
    if (!loader.supported) {
        toast(loader.label + " 加载器将在后续版本支持")
        return
    }
    update { it.copy(wizard = it.wizard.copy(loader = loader, loaderVersion = null)) }
    if (loader == Loader.FABRIC) loadLoaderVersions(state.value.wizard.selectedVersion)
}

fun LauncherModel.wizardSetLoaderVersion(version: String) = update { it.copy(wizard = it.wizard.copy(loaderVersion = version)) }

fun LauncherModel.wizardSetName(name: String) = update { it.copy(wizard = it.wizard.copy(name = name)) }

fun LauncherModel.wizardSetIcon(icon: String) = update { it.copy(wizard = it.wizard.copy(icon = icon)) }

fun LauncherModel.wizardSetDir(dir: String) = update { it.copy(wizard = it.wizard.copy(dir = dir)) }

fun LauncherModel.wizardSetMemory(mb: Int) = update { it.copy(wizard = it.wizard.copy(memoryMb = mb.coerceIn(512, 65536))) }

fun LauncherModel.wizardSetJava(major: Int?) = update { it.copy(wizard = it.wizard.copy(javaMajor = major)) }

fun LauncherModel.wizardSetJvm(args: String) = update { it.copy(wizard = it.wizard.copy(jvmArgs = args)) }

fun LauncherModel.wizardSetFabricApi(value: Boolean) = update { it.copy(wizard = it.wizard.copy(fabricApi = value)) }

fun LauncherModel.wizardNext() {
    val wizard = state.value.wizard
    when (wizard.step) {
        1 -> {
            if (wizard.source != WizardSource.GAME_VERSION) {
                toast("当前请选择游戏版本作为来源")
                return
            }
            if (wizard.selectedVersion.isBlank()) {
                toast("请选择游戏版本")
                return
            }
            if (wizard.loader == Loader.FABRIC && wizard.loaderVersion.isNullOrBlank()) {
                val latest = state.value.loaderVersions.firstOrNull()
                if (latest == null) {
                    toast("正在获取 Fabric 加载器版本，请稍候")
                    loadLoaderVersions(wizard.selectedVersion)
                    return
                }
                update { it.copy(wizard = it.wizard.copy(loaderVersion = latest)) }
            }
            val name = wizard.name.ifBlank { "新实例 " + wizard.selectedVersion }
            val dir = wizard.dir.ifBlank {
                dataDir.resolve("instances").resolve(slugify(name, "instance") + "-" + UUID.randomUUID().toString().take(6)).toString()
            }
            update { it.copy(wizard = it.wizard.copy(step = 2, name = name, dir = dir)) }
        }
        2 -> {
            if (wizard.name.isBlank()) {
                toast("实例名称不能为空")
                return
            }
            update { it.copy(wizard = it.wizard.copy(step = 3)) }
        }
        else -> finishWizard()
    }
}

fun LauncherModel.wizardBack() {
    val step = state.value.wizard.step
    if (step <= 1) closeWizard() else update { it.copy(wizard = it.wizard.copy(step = step - 1)) }
}

fun LauncherModel.finishWizard() {
    if (state.value.wizard.creating) return
    val wizard = state.value.wizard
    if (wizard.selectedVersion.isBlank()) return toast("请选择游戏版本")
    update { it.copy(wizard = it.wizard.copy(creating = true)) }
    scope.launch {
        var loader = wizard.loader
        var loaderVersion = wizard.loaderVersion
        if (loader == Loader.FABRIC && loaderVersion.isNullOrBlank()) {
            val versions = withContext(Dispatchers.IO) {
                runCatching { FabricService.loaderVersions(wizard.selectedVersion) }.getOrDefault(emptyList())
            }
            loaderVersion = versions.firstOrNull()
            if (loaderVersion == null) {
                loader = Loader.VANILLA
                toast("该版本没有 Fabric 加载器，已按原版创建")
            }
        }
        val name = wizard.name.trim().ifBlank { "新实例 " + wizard.selectedVersion }
        val dir = wizard.dir.trim().ifBlank {
            dataDir.resolve("instances").resolve(slugify(name, "instance") + "-" + UUID.randomUUID().toString().take(6)).toString()
        }
        val instance = Instance(
            name = name,
            versionId = wizard.selectedVersion,
            loader = loader,
            loaderVersion = loaderVersion,
            icon = wizard.icon,
            memoryMb = wizard.memoryMb,
            javaMajor = wizard.javaMajor,
            jvmArgs = wizard.jvmArgs,
            dir = dir,
            fabricApi = loader == Loader.FABRIC && wizard.fabricApi,
        )
        withContext(Dispatchers.IO) {
            runCatching { Files.createDirectories(instance.gameDir) }
            listOf("mods", "saves", "resourcepacks", "shaderpacks", "logs", "config")
                .forEach { runCatching { Files.createDirectories(instance.gameDir.resolve(it)) } }
        }
        update { s ->
            s.copy(
                instances = s.instances + instance,
                selectedId = instance.id,
                page = Page.DETAIL,
                detailTab = DetailTab.MODS,
                wizard = s.wizard.copy(creating = false),
            )
        }
        persist()
        loadInstance(instance)
        toast("已创建实例 " + instance.name)
        if (autoPrepareOnCreate) {
            opJob = scope.launch {
                runCatching { ensureFiles(instance) }
                    .onFailure { toast("实例已创建；文件准备失败：" + (it.message ?: "未知错误")) }
                loadInstance(instance)
                refreshLibraryFacts()
            }
        }
    }
}
