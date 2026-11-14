package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.SystemDialogs
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.EmptyState
import launcher.ui.design.FabricApiIcon
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.SearchField
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.model.ModEntry
import launcher.ui.model.Page
import launcher.ui.model.State
import java.io.File

@Composable
fun ModsPage(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var query by remember { mutableStateOf("") }
    val filtered = state.mods.filter {
        query.isBlank() || it.name.contains(query, true) || it.modId.contains(query, true)
    }
    val allSelected = state.mods.isNotEmpty() && state.modsSelection.size == state.mods.size

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text("已安装模组", color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
            Chip("${state.mods.size}", Tone.DIM)
            if (state.mods.any { it.updateVersion != null }) {
                Chip("${state.mods.count { it.updateVersion != null }} 个可更新", Tone.WARN)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.width(200.dp)) {
                SearchField(query, { query = it }, "搜索模组 / mod id…", modifier = Modifier.fillMaxWidth(), height = 36.dp)
            }
            Btn(
                if (state.modUpdatesChecking) "检查中…" else "检查更新",
                { model.checkModUpdates() },
                kind = BtnKind.SECONDARY,
                height = 36.dp,
                icon = Icons.Outlined.Refresh,
                fontSize = 11.5f,
            )
            Btn(
                "导入 .jar",
                {
                    val files = SystemDialogs.pickFiles("选择模组 jar", "jar")
                    if (files.isNotEmpty()) model.importMods(files)
                },
                kind = BtnKind.SECONDARY,
                height = 36.dp,
                icon = Icons.Outlined.Upload,
                fontSize = 11.5f,
            )
            Btn(
                "添加模组",
                { model.setStoreTarget(inst.id); model.openPage(Page.STORE) },
                kind = BtnKind.PRIMARY,
                height = 36.dp,
                icon = Icons.Outlined.Add,
                fontSize = 11.5f,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))

        when {
            state.modsLoading && state.mods.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = C.acc, strokeWidth = 2.dp)
                        Text("扫描 mods 目录…", color = C.tx3, fontSize = T.s115)
                    }
                }
            }
            state.mods.isEmpty() -> {
                EmptyState(
                    icon = Icons.Outlined.Extension,
                    title = "还没有安装模组",
                    desc = "从下载中心安装模组，或直接把 .jar 拖入/导入到实例的 mods 目录。",
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Btn("去下载中心", { model.setStoreTarget(inst.id); model.openPage(Page.STORE) }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Add)
                            Btn("打开 mods 目录", { model.openPath(inst.gameDir.resolve("mods")) }, icon = Icons.Outlined.Folder)
                        }
                    },
                )
            }
            else -> {
                TableHeader(allSelected) { model.setAllSelectedMods(!allSelected) }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("没有匹配“$query”的模组", color = C.tx3, fontSize = T.s12)
                    }
                } else {
                    LazyScrollArea(Modifier.weight(1f)) {
                        items(filtered.size) { idx ->
                            ModRow(filtered[idx], state, model)
                        }
                    }
                }
                if (state.modsSelection.isNotEmpty()) {
                    BatchBar(state, model)
                }
            }
        }
        if (state.mods.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "共 ${state.mods.size} 个 · 启用 ${state.mods.count { it.enabled }} · 禁用 ${state.mods.count { !it.enabled }}",
                    color = C.tx4,
                    fontSize = T.s10,
                )
                Spacer(Modifier.weight(1f))
                Text("禁用通过重命名 .jar ↔ .jar.disabled 实现；支持 Fabric / Quilt / Forge 元数据", color = C.tx4, fontSize = T.s10)
            }
        }
    }
}

@Composable
private fun TableHeader(allSelected: Boolean, onToggleAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(30.dp)) { CheckBox(allSelected, { onToggleAll() }) }
        Text("模组", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
        Text("版本", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(190.dp))
        Text("状态", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(100.dp))
        Text("大小", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(80.dp))
        Text("操作", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(90.dp))
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
}

@Composable
private fun ModRow(mod: ModEntry, state: State, model: LauncherModel) {
    val selected = mod.fileName in state.modsSelection
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(if (hovered) C.elev.copy(alpha = .65f) else Color.Transparent)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(30.dp)) {
            CheckBox(selected, {
                model.setModsSelection(
                    if (selected) state.modsSelection - mod.fileName else state.modsSelection + mod.fileName,
                )
            })
        }
        Row(Modifier.weight(1f).padding(end = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (mod.modId.equals("fabric-api", true) || mod.name.contains("Fabric API", true)) {
                FabricApiIcon(34.dp)
            } else {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(C.inset),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Extension, null, tint = Color(0xFF6B7790), modifier = Modifier.size(15.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        mod.name,
                        color = if (mod.enabled) C.tx1 else C.tx3,
                        fontSize = T.s125,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (mod.missingDependencies.isNotEmpty()) {
                        Chip("缺依赖 ${mod.missingDependencies.take(2).joinToString("、")}", Tone.ERR)
                    }
                    if (mod.updateVersion != null) Chip("可更新", Tone.WARN)
                }
                Text(
                    mod.description.ifBlank { "${mod.modId} · ${mod.fileName}" },
                    color = C.tx4,
                    fontSize = T.s10,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Column(Modifier.width(190.dp)) {
            Text(
                mod.version,
                color = C.tx2,
                fontSize = T.s115,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (mod.updateVersion != null) {
                Text("→ ${mod.updateVersion}", color = C.warn, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.width(100.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ToggleSwitch(mod.enabled, { model.toggleMod(mod.fileName) })
            Text(if (mod.enabled) "启用" else "禁用", color = if (mod.enabled) C.ok else C.tx4, fontSize = T.s10)
        }
        Text(fmtBytes(mod.size), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(80.dp))
        Row(Modifier.width(90.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (mod.updateVersion != null) {
                Btn("更新", { model.installModUpdate(mod.fileName) }, kind = BtnKind.PRIMARY, height = 26.dp, fontSize = 10.5f, corner = 7.dp)
            }
            Box {
                IconBtn(Icons.Outlined.MoreVert, "更多", { menu = true }, size = 28.dp, iconSize = 15.dp)
                PopupMenu(
                    expanded = menu,
                    onDismiss = { menu = false },
                    alignment = Alignment.BottomEnd,
                    offset = androidx.compose.ui.unit.IntOffset(0, -4),
                    width = 200.dp,
                ) {
                    MenuItem(
                        "打开 mods 目录",
                        {
                            menu = false
                            state.selected?.let { model.openPath(it.gameDir.resolve("mods")) }
                        },
                        icon = Icons.Outlined.Folder,
                    )
                    MenuItem("复制文件名", { menu = false; model.copyText(mod.fileName) }, icon = Icons.Outlined.ContentCopy)
                    if (mod.projectId != null) {
                        MenuItem("在 Modrinth 查看", { menu = false; model.openUrl("https://modrinth.com/mod/${mod.projectId}") }, icon = Icons.Outlined.OpenInNew)
                    }
                    MenuDivider()
                    MenuItem(
                        "删除",
                        {
                            menu = false
                            model.setModsSelection(setOf(mod.fileName))
                            model.deleteSelectedMods()
                        },
                        icon = Icons.Outlined.DeleteOutline,
                        danger = true,
                    )
                }
            }
        }
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp).height(1.dp).background(C.strokeInput.copy(alpha = .55f)))
}

@Composable
private fun BatchBar(state: State, model: LauncherModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(C.elev)
            .border(1.dp, C.strokeInput)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Chip("已选 ${state.modsSelection.size} 项", Tone.ACC)
        Spacer(Modifier.width(4.dp))
        Btn("启用", { model.setSelectedModsEnabled(true) }, kind = BtnKind.SECONDARY, height = 28.dp, fontSize = 11f)
        Btn("禁用", { model.setSelectedModsEnabled(false) }, kind = BtnKind.SECONDARY, height = 28.dp, fontSize = 11f)
        Btn("删除选中", { model.deleteSelectedMods() }, kind = BtnKind.DANGER, height = 28.dp, fontSize = 11f, icon = Icons.Outlined.DeleteOutline)
        Spacer(Modifier.weight(1f))
        TextAction("取消选择", { model.setModsSelection(emptySet()) })
    }
}
