package launcher.ui.model

import java.nio.file.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import launcher.ui.design.fmtBytes

// ---------------------------------------------------------------------------
// 模组管理
// ---------------------------------------------------------------------------

fun LauncherModel.scanMods() {
    val instance = state.value.selected ?: return
    scope.launch {
        update { it.copy(modsLoading = true) }
        refreshMods(instance)
    }
}

fun LauncherModel.setModsSelection(selection: Set<String>) = update { it.copy(modsSelection = selection) }

fun LauncherModel.toggleMod(fileName: String) {
    val instance = state.value.selected ?: return
    scope.launch {
        val ok = withContext(Dispatchers.IO) { ModInspector.toggle(instance.gameDir.resolve("mods"), fileName) }
        if (!ok) {
            toast("无法切换模组状态：文件不存在或目标名称冲突")
            return@launch
        }
        refreshMods(instance)
        toast(if (fileName.endsWith(".disabled")) "已启用模组" else "已停用模组")
    }
}

fun LauncherModel.setSelectedModsEnabled(enabled: Boolean) {
    val instance = state.value.selected ?: return
    val selection = state.value.modsSelection
    if (selection.isEmpty()) return toast("请先选择模组")
    scope.launch {
        val changed = withContext(Dispatchers.IO) {
            selection.count { fileName ->
                val isEnabled = !fileName.endsWith(".disabled")
                if (isEnabled == enabled) false else ModInspector.toggle(instance.gameDir.resolve("mods"), fileName)
            }
        }
        update { it.copy(modsSelection = emptySet()) }
        refreshMods(instance)
        toast((if (enabled) "已启用 " else "已停用 ") + changed + " 个模组")
    }
}

fun LauncherModel.deleteSelectedMods() {
    val instance = state.value.selected ?: return
    val selection = state.value.modsSelection
    if (selection.isEmpty()) return toast("请先选择模组")
    scope.launch {
        val deleted = withContext(Dispatchers.IO) {
            selection.count { ModInspector.delete(instance.gameDir.resolve("mods"), it) }
        }
        update { it.copy(modsSelection = emptySet()) }
        refreshMods(instance)
        refreshLibraryFacts()
        toast("已删除 " + deleted + " 个模组")
    }
}

fun LauncherModel.importMods(files: List<Path>) {
    val instance = state.value.selected ?: return
    if (files.isEmpty()) return
    scope.launch {
        val imported = withContext(Dispatchers.IO) {
            ModInspector.importFiles(instance.gameDir.resolve("mods"), files)
        }
        refreshMods(instance)
        refreshLibraryFacts()
        toast("已导入 " + imported.size + " 个模组")
    }
}

internal suspend fun LauncherModel.refreshMods(instance: Instance) {
    // 禁用/启用/删除可能连续发生；只让最后一次扫描落库，避免旧快照覆盖新状态。
    val seq = ++modsSeq
    val mods = withContext(Dispatchers.IO) { ModInspector.scan(instance.gameDir.resolve("mods")) }
    if (seq != modsSeq) return
    update { it.copy(mods = mods, modsLoading = false) }
}

/** 供内容工坊使用：已安装内容在 UI 上显示版本号。 */
fun LauncherModel.installedContentVersion(instance: Instance?, projectId: String): String? {
    instance ?: return null
    return ContentIndex.read(instance)[projectId]
}

internal fun LauncherModel.modSizeLabel(entry: ModEntry): String = fmtBytes(entry.size)
