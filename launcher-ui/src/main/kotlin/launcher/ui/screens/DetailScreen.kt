package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.SystemDialogs
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.SearchField
import launcher.ui.design.Segmented
import launcher.ui.design.SegOption
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.VScrollColumn
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.design.relativeFromIso
import launcher.ui.model.DetailTab
import launcher.ui.model.ModEntry
import launcher.ui.model.State
import launcher.ui.model.VersionFilter

@Composable
fun DetailScreen(state: State, model: LauncherModel) {
    val inst = state.selected
    if (inst == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("实例不存在", color = C.tx3, fontSize = T.s13)
        }
        return
    }
    LaunchedEffect(state.detailTab) {
        if (state.detailTab == DetailTab.VERSIONS && state.manifest.isEmpty()) model.loadVersionMetas()
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(76.dp).background(C.surface).border(width = 1.dp, color = C.line).padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBtn(Icons.Outlined.ArrowBack, "返回", { model.backToInstances() }, bordered = true, size = 32.dp)
            BlockIcon(inst.icon, 44.dp, radius = 10.dp)
            Column(Modifier.weight(1f)) {
                Text("实例库 / " + inst.name, color = C.tx3, fontSize = T.s11, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(inst.name, color = C.tx1, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(inst.versionId, color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
                    Chip(inst.loaderLabel, Tone.GRAY)
                    if (state.running?.instanceId == inst.id) Chip("运行中", Tone.OK)
                }
            }
            Btn("重新校验", { model.reverify() }, kind = BtnKind.SECONDARY, height = 34.dp, icon = Icons.Outlined.Refresh)
            IconBtn(Icons.Outlined.Folder, "打开目录", { model.openInstanceFolder(inst) }, bordered = true, size = 34.dp)
            Btn("启动游戏", { model.launch() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Filled.PlayArrow)
        }
        Row(Modifier.fillMaxWidth().height(42.dp).background(C.surface).padding(horizontal = 24.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            DetailTab.entries.forEach { tab ->
                val on = state.detailTab == tab
                Column(Modifier.clickable { model.selectDetailTab(tab) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(tabIcon(tab), null, tint = if (on) C.blue else C.tx3, modifier = Modifier.size(14.dp))
                        Text(tab.label, color = if (on) C.blue700 else C.tx3, fontSize = T.s12, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                        if (tab == DetailTab.MODS && state.mods.isNotEmpty()) Text(state.mods.size.toString(), color = C.tx4, fontSize = T.s10)
                    }
                    Box(Modifier.width(28.dp).height(2.dp).background(if (on) C.blue else Color.Transparent))
                }
            }
        }
        Divider()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state.detailTab) {
                DetailTab.MODS -> ModsTab(state, model)
                DetailTab.VERSIONS -> VersionsTab(state, model)
                DetailTab.FILES -> FilesTab(state, model)
                DetailTab.GAME_SETTINGS -> SettingsTab(state, model)
                DetailTab.MULTIPLAYER -> MultiplayerTab(state, model)
                DetailTab.NOTES -> NotesTab(state, model)
            }
        }
    }
}

private fun tabIcon(tab: DetailTab) = when (tab) {
    DetailTab.MODS -> Icons.Outlined.Layers
    DetailTab.VERSIONS -> Icons.Outlined.Label
    DetailTab.FILES -> Icons.Outlined.Storage
    DetailTab.GAME_SETTINGS -> Icons.Outlined.Tune
    DetailTab.MULTIPLAYER -> Icons.Outlined.Group
    DetailTab.NOTES -> Icons.Outlined.Description
}

@Composable
private fun ModsTab(state: State, model: LauncherModel) {
    var query by remember { mutableStateOf("") }
    val list = state.mods.filter { query.isBlank() || it.name.contains(query, true) || it.modId.contains(query, true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(210.dp)) {
                SearchField(query, { query = it }, "搜索已装模组", height = 34.dp)
            }
            CheckBox(state.mods.isNotEmpty() && state.modsSelection.size == state.mods.size, { model.setAllSelectedMods(it) })
            Text(if (state.modsSelection.isEmpty()) "全选" else "已选 " + state.modsSelection.size, color = C.tx3, fontSize = T.s11)
            Spacer(Modifier.weight(1f))
            Btn("启用", { model.setSelectedModsEnabled(true) }, kind = BtnKind.SECONDARY, height = 30.dp, enabled = state.modsSelection.isNotEmpty())
            Btn("禁用", { model.setSelectedModsEnabled(false) }, kind = BtnKind.SECONDARY, height = 30.dp, enabled = state.modsSelection.isNotEmpty())
            Btn("删除", { model.deleteSelectedMods() }, kind = BtnKind.SECONDARY, height = 30.dp, icon = Icons.Outlined.DeleteOutline, enabled = state.modsSelection.isNotEmpty())
            Btn("导入 .jar", {
                val files = SystemDialogs.pickFiles("选择模组 jar", "jar")
                if (files.isNotEmpty()) model.importMods(files)
            }, kind = BtnKind.SECONDARY, height = 30.dp, icon = Icons.Outlined.Upload)
            Btn("添加模组", { state.selected?.let { model.setStoreTarget(it.id) }; model.openPage(launcher.ui.model.Page.STORE) }, kind = BtnKind.PRIMARY, height = 30.dp, icon = Icons.Outlined.Search)
        }
        Spacer(Modifier.height(10.dp))
        SurfaceCard(Modifier.fillMaxSize(), padding = 0.dp) {
            Row(Modifier.fillMaxWidth().height(34.dp).background(C.surface2).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(26.dp))
                Text("模组", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("版本", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(120.dp))
                Text("启用", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(90.dp))
                Text("大小", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
                Spacer(Modifier.width(30.dp))
            }
            if (state.modsLoading && state.mods.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("正在扫描模组…", color = C.tx3, fontSize = T.s12) }
            } else if (list.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("还没有模组。把 .jar 拖进这里，或从内容工坊安装。", color = C.tx3, fontSize = T.s12)
                }
            } else {
                LazyScrollArea(Modifier.fillMaxSize()) {
                    items(list) { mod ->
                        ModRow(mod, state, model)
                        Divider(color = C.surface3)
                    }
                }
            }
            Divider()
            Row(Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("共 " + state.mods.size + " 个 · 启用 " + state.installedMods.size + " · 禁用 " + (state.mods.size - state.installedMods.size), color = C.tx3, fontSize = T.s10)
                Spacer(Modifier.weight(1f))
                Text("禁用通过重命名 .jar → .jar.disabled 实现", color = C.tx4, fontSize = T.s10)
            }
        }
    }
}

@Composable
private fun ModRow(mod: ModEntry, state: State, model: LauncherModel) {
    var menu by remember(mod.fileName) { mutableStateOf(false) }
    val selected = mod.fileName in state.modsSelection
    Row(Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        CheckBox(selected, {
            model.setModsSelection(if (selected) state.modsSelection - mod.fileName else state.modsSelection + mod.fileName)
        })
        Spacer(Modifier.width(10.dp))
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(D.r8)).background(C.surface3), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Layers, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(mod.name, color = if (mod.enabled) C.tx1 else C.tx3, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (mod.missingDependencies.isNotEmpty()) Chip("缺依赖", Tone.ERR)
            }
            Text(mod.description.ifBlank { mod.modId }, color = C.tx3, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(mod.version, color = C.tx2, fontSize = T.s11, modifier = Modifier.width(120.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.width(90.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ToggleSwitch(mod.enabled, { model.toggleMod(mod.fileName) })
            Text(if (mod.enabled) "启用" else "禁用", color = if (mod.enabled) C.ok else C.tx3, fontSize = T.s10)
        }
        Text(fmtBytes(mod.size), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(70.dp))
        Box {
            IconBtn(Icons.Outlined.MoreVert, "更多", { menu = true }, size = 26.dp, iconSize = 14.dp)
            PopupMenu(expanded = menu, onDismiss = { menu = false }, width = 180.dp) {
                MenuItem("打开 mods 目录", { menu = false; state.selected?.let { model.openPath(it.gameDir.resolve("mods")) } }, icon = Icons.Outlined.Folder)
                MenuItem("复制文件名", { menu = false; model.copyText(mod.fileName) }, icon = Icons.Outlined.Description)
            }
        }
    }
}

@Composable
private fun VersionsTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var filter by remember { mutableStateOf(VersionFilter.RELEASE) }
    var query by remember { mutableStateOf("") }
    val versions = state.manifest.filter { it.type == filter.type }.filter { query.isBlank() || it.id.contains(query, true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Segmented(VersionFilter.entries.map { SegOption(it.name, it.label) }, filter.name, { filter = VersionFilter.valueOf(it) })
            Spacer(Modifier.weight(1f))
            Box(Modifier.width(200.dp)) { SearchField(query, { query = it }, "搜索版本", height = 34.dp) }
            Btn("刷新清单", { model.loadVersionMetas(filter) }, kind = BtnKind.SECONDARY, height = 34.dp)
        }
        Spacer(Modifier.height(10.dp))
        SurfaceCard(Modifier.fillMaxSize(), padding = 0.dp) {
            Row(Modifier.fillMaxWidth().height(34.dp).background(C.surface2).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("版本", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("发布日期", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(110.dp))
                Text("操作", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(100.dp))
            }
            if (state.versionsLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载版本清单…", color = C.tx3, fontSize = T.s12) }
            } else {
                LazyScrollArea(Modifier.fillMaxSize()) {
                    items(versions) { v ->
                        val current = v.id == inst.versionId
                        val installed = state.installedVersions.contains(v.id)
                        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(v.id, color = if (current) C.blue700 else C.tx1, fontSize = T.s12, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal)
                                if (current) Chip("当前", Tone.BLUE)
                                if (installed && !current) Chip("已装", Tone.OK)
                            }
                            Text(v.releaseTime.take(10), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(110.dp))
                            Box(Modifier.width(100.dp)) {
                                if (!current) {
                                    Btn(
                                        if (installed) "切换" else "下载并切换",
                                        { if (installed) model.switchVersion(v.id) else model.downloadAndSwitch(v.id) },
                                        kind = if (installed) BtnKind.SECONDARY else BtnKind.PRIMARY,
                                        height = 28.dp,
                                        fontSize = 10.5f,
                                    )
                                }
                            }
                        }
                        Divider(color = C.surface3)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        SurfaceCard(Modifier.fillMaxWidth()) {
            Text("游戏文件", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            FileRow("状态", if (state.installed) "已安装并校验" else "待下载")
            FileRow("游戏版本", inst.versionId)
            FileRow("加载器", inst.loaderLabel + (inst.loaderVersion?.let { " " + it } ?: ""))
            FileRow("所需 Java", state.requiredJava?.let { "Java " + it } ?: "—")
            FileRow("资源文件", state.assetCount.toString() + " 个")
            FileRow("实例目录", inst.dir)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("打开实例目录", { model.openInstanceFolder(inst) }, kind = BtnKind.SECONDARY, height = 34.dp, icon = Icons.Outlined.Folder)
                Btn("重新校验", { model.reverify() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Outlined.Refresh)
            }
        }
    }
}

@Composable
private fun FileRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.tx2, fontSize = T.s12, modifier = Modifier.width(120.dp))
        Text(value, color = C.tx1, fontSize = T.s12, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
    Divider(color = C.surface3)
}

@Composable
private fun SettingsTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var memory by remember(inst.id) { mutableStateOf(inst.memoryMb) }
    var jvm by remember(inst.id) { mutableStateOf(inst.jvmArgs) }
    var javaMajor by remember(inst.id) { mutableStateOf(inst.javaMajor) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        SurfaceCard(Modifier.fillMaxWidth()) {
            Text("实例设置", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("内存上限", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(120.dp))
                Segmented(
                    listOf(2048, 4096, 6144, 8192, 12288).map { SegOption(it.toString(), (it / 1024).toString() + " GB") },
                    memory.toString(),
                    { memory = it.toInt() },
                )
            }
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Java", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(120.dp))
                SelectField(
                    javaMajor?.let { "Java " + it } ?: "自动",
                    buildList {
                        add(SelectOption("auto", "自动"))
                        state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java " + it)) }
                    },
                    { javaMajor = it.toIntOrNull() },
                    width = 220.dp,
                    height = 32.dp,
                )
            }
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("JVM 参数", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(120.dp))
                Box(Modifier.weight(1f)) {
                    SearchField(jvm, { jvm = it }, "例如 -XX:+UseG1GC", height = 34.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row {
                Spacer(Modifier.weight(1f))
                Btn("保存", { model.updateInstanceSettings(memoryMb = memory, jvmArgs = jvm, javaMajor = javaMajor) }, kind = BtnKind.PRIMARY, height = 34.dp)
            }
        }
    }
}

@Composable
private fun MultiplayerTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        SurfaceCard(Modifier.fillMaxWidth()) {
            Text("联机", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text("联机由游戏内的多人游戏入口发起。启动器负责准备一致的客户端版本与模组环境。", color = C.tx3, fontSize = T.s12, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("打开实例目录", { model.openInstanceFolder(inst) }, kind = BtnKind.SECONDARY, height = 34.dp, icon = Icons.Outlined.Folder)
                Btn("启动游戏", { model.launch() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Filled.PlayArrow)
            }
        }
    }
}

@Composable
private fun NotesTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var text by remember(inst.id) { mutableStateOf(inst.notes) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        SurfaceCard(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("备注", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Btn("保存", { model.setNotes(text) }, kind = BtnKind.PRIMARY, height = 30.dp)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(D.r8)).background(C.surface2).border(1.dp, C.line, RoundedCornerShape(D.r8)).padding(12.dp),
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = TextStyle(color = C.tx1, fontSize = 12.5.sp, lineHeight = 20.sp),
                    cursorBrush = SolidColor(C.blue),
                    modifier = Modifier.fillMaxSize(),
                    decorationBox = { inner ->
                        Box {
                            if (text.isBlank()) Text("记录这个实例的玩法、模组组合或注意事项…", color = C.tx4, fontSize = T.s12)
                            inner()
                        }
                    },
                )
            }
        }
    }
}
