package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewList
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.EmptyState
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.model.Instance
import launcher.ui.model.Page
import launcher.ui.model.State

private enum class InstancesView { GRID, LIST }

private enum class InstanceSort(val label: String) {
    RECENT("最近游玩"), NAME("名称"), VERSION("版本")
}

@Composable
fun InstancesScreen(state: State, model: LauncherModel) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(InstanceSort.RECENT) }
    var view by remember { mutableStateOf(InstancesView.GRID) }

    val filtered = state.instances
        .filter { it.name.contains(query, true) || it.versionId.contains(query, true) }
        .sortedWith(
            when (sort) {
                InstanceSort.RECENT -> compareByDescending<Instance> { it.lastPlayed ?: 0L }
                InstanceSort.NAME -> compareBy { it.name.lowercase() }
                InstanceSort.VERSION -> compareBy { it.versionId }
            },
        )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth < 860.dp
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "实例",
                    color = C.tx1,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-.3).sp,
                )
                Chip(state.instances.size.toString(), Tone.DIM)
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(if (narrow) 200.dp else 260.dp)) {
                    launcher.ui.design.SearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "搜索名称、版本、加载器",
                        height = 34.dp,
                    )
                }
                Segmented(
                    options = listOf(
                        SegOption(InstancesView.GRID.name, if (narrow) "" else "卡片", Icons.Outlined.GridView),
                        SegOption(InstancesView.LIST.name, if (narrow) "" else "列表", Icons.Outlined.ViewList),
                    ),
                    selected = view.name,
                    onSelect = { view = InstancesView.valueOf(it) },
                )
                SelectField(
                    text = sort.label,
                    options = InstanceSort.entries.map { SelectOption(it.name, it.label) },
                    onSelect = { sort = InstanceSort.valueOf(it) },
                    width = 122.dp,
                    height = 34.dp,
                )
                Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Outlined.Add)
            }
            Spacer(Modifier.height(14.dp))

            when {
                state.instances.isEmpty() -> EmptyLibrary(model)
                filtered.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.Search,
                    title = "没有匹配的实例",
                    desc = "换个关键词，或清空搜索条件。",
                    action = { Btn("清空搜索", { query = "" }, kind = BtnKind.SECONDARY, height = 34.dp) },
                )
                view == InstancesView.GRID -> {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val columns = if (maxWidth >= 980.dp) 3 else if (maxWidth >= 680.dp) 2 else 1
                        val rows = (filtered + listOf<Instance?>(null)).chunked(columns)
                        LazyScrollArea(Modifier.fillMaxSize()) {
                            items(rows.size) { ri ->
                                Row(
                                    Modifier.fillMaxWidth().padding(bottom = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    rows[ri].forEach { inst ->
                                        Box(Modifier.weight(1f)) {
                                            if (inst == null) NewInstanceCard(model) else InstanceCard(inst, state, model)
                                        }
                                    }
                                    repeat(columns - rows[ri].size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            item { Spacer(Modifier.height(4.dp)) }
                        }
                    }
                }
                else -> Box(Modifier.weight(1f)) {
                    InstanceTable(filtered, state, model)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    state.instances.size.toString() + " 个实例",
                    color = C.tx3,
                    fontSize = T.s11,
                )
                Text("磁盘 " + fmtBytes(state.instanceSizes.values.sum()), color = C.tx3, fontSize = T.s11)
                Text("默认启动 " + (state.selected?.name ?: "—"), color = C.tx3, fontSize = T.s11)
                Spacer(Modifier.weight(1f))
                Text("按 Ctrl+N 新建 · 右键卡片可快速操作", color = C.tx4, fontSize = T.s11)
            }
        }
    }
}

@Composable
private fun InstanceCard(inst: Instance, state: State, model: LauncherModel) {
    val installed = state.installedVersions.contains(inst.versionId)
    val current = inst.id == state.selectedId
    var menu by remember(inst.id) { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()

    SurfaceCard(
        Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clickable(interactionSource = interaction, indication = null) { model.openInstance(inst.id) },
        padding = 16.dp,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            BlockIcon(inst.icon, 44.dp, radius = 10.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        inst.name,
                        color = C.tx1,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (current) Chip("当前", Tone.ACC)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    inst.versionId + " · " + inst.loaderLabel,
                    color = C.tx3,
                    fontSize = T.s11,
                    maxLines = 1,
                )
            }
            Box {
                IconBtn(Icons.Outlined.MoreVert, "更多", { menu = true }, tint = C.tx3.copy(alpha = if (hovered) 1f else .55f))
                PopupMenu(expanded = menu, onDismiss = { menu = false }, width = 176.dp) {
                    MenuItem("打开实例", { menu = false; model.openInstance(inst.id) })
                    MenuItem("重命名", { menu = false; model.requestRename(inst) }, icon = Icons.Outlined.Edit)
                    MenuItem("创建副本", { menu = false; model.duplicateInstance(inst) }, icon = Icons.Outlined.ContentCopy)
                    MenuItem("打开文件夹", { menu = false; model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
                    MenuDivider()
                    MenuItem("删除实例", { menu = false; model.requestDelete(inst) }, icon = Icons.Outlined.DeleteOutline, danger = true)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (installed) Chip("就绪", Tone.OK) else Chip("文件未下载", Tone.WARN)
            Chip((inst.memoryMb / 1024).toString() + " GB", Tone.DIM)
            if (inst.javaMajor != null) Chip("Java " + inst.javaMajor, Tone.DIM)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            (state.worldCounts[inst.id] ?: 0).toString() + " 个世界 · " + (if (inst.lastPlayed != null) "上次 " + fmtDate(inst.lastPlayed) else "从未游玩"),
            color = C.tx3,
            fontSize = T.s11,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.surface3))
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(fmtDate(inst.lastPlayed), color = C.tx3, fontSize = 10.5.sp)
            Text(" · ", color = C.tx4, fontSize = 10.5.sp)
            Text(fmtBytes(state.instanceSizes[inst.id] ?: 0L), color = C.tx3, fontSize = 10.5.sp)
            Spacer(Modifier.weight(1f))
            IconBtn(
                Icons.Filled.PlayArrow,
                "启动",
                { model.selectInstance(inst.id); model.launch() },
                size = 28.dp,
                bordered = true,
                tint = C.acc,
                iconSize = 14.dp,
            )
        }
    }
}

@Composable
private fun NewInstanceCard(model: LauncherModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clip(RoundedCornerShape(D.r16))
            .border(1.dp, C.line3, RoundedCornerShape(D.r16))
            .background(C.panel.copy(alpha = .45f))
            .clickable { model.openWizard() },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(C.accBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = C.acc, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text("新建实例", color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text("原版 / Fabric / Forge / 整合包", color = C.tx3, fontSize = T.s11)
    }
}

@Composable
private fun EmptyLibrary(model: LauncherModel) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(C.inset),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = C.tx3, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("还没有实例", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("创建第一个世界，启动器会处理下载与校验", color = C.tx3, fontSize = T.s12)
        Spacer(Modifier.height(16.dp))
        Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 40.dp, icon = Icons.Outlined.Add)
    }
}

@Composable
private fun InstanceTable(list: List<Instance>, state: State, model: LauncherModel) {
    SurfaceCard(Modifier.fillMaxSize(), padding = 0.dp) {
        Row(
            Modifier.fillMaxWidth().height(38.dp).background(C.surface2).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("实例", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("状态", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(90.dp))
            Text("上次游玩", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(96.dp))
            Text("磁盘", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))
            Spacer(Modifier.width(40.dp))
        }
        LazyScrollArea(Modifier.fillMaxSize()) {
            items(list) { inst ->
                val installed = state.installedVersions.contains(inst.versionId)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clickable { model.openInstance(inst.id) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BlockIcon(inst.icon, 30.dp, radius = 8.dp)
                        Column {
                            Text(inst.name, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(inst.versionId + " · " + inst.loaderLabel, color = C.tx3, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                    Box(Modifier.width(90.dp)) {
                        if (installed) Chip("就绪", Tone.OK) else Chip("未下载", Tone.WARN)
                    }
                    Text(fmtDate(inst.lastPlayed), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(96.dp))
                    Text(fmtBytes(state.instanceSizes[inst.id] ?: 0L), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(80.dp))
                    IconBtn(
                        Icons.Filled.PlayArrow,
                        "启动",
                        { model.selectInstance(inst.id); model.launch() },
                        size = 28.dp,
                        bordered = true,
                        tint = C.acc,
                        iconSize = 14.dp,
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.surface3))
            }
        }
    }
}

@Composable
private fun Dot() {
    Box(Modifier.size(3.dp).clip(RoundedCornerShape(2.dp)).background(C.line3))
}
