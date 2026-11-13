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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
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
import launcher.ui.design.StatusDot
import launcher.ui.design.T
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

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("实例", color = C.tx1, fontSize = T.s15, fontWeight = FontWeight.Bold)
            Chip("${state.instances.size}", Tone.DIM)
            Spacer(Modifier.weight(1f))
            androidx.compose.foundation.layout.Box(Modifier.width(230.dp)) {
                launcher.ui.design.SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "搜索名称 / 版本…",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SelectField(
                text = sort.label,
                options = InstanceSort.entries.map { SelectOption(it.name, it.label) },
                onSelect = { sort = InstanceSort.valueOf(it) },
                width = 112.dp,
                height = 34.dp,
            )
            Segmented(
                options = listOf(
                    SegOption(InstancesView.GRID.name, "卡片", Icons.Outlined.GridView),
                    SegOption(InstancesView.LIST.name, "列表", Icons.Outlined.ViewList),
                ),
                selected = view.name,
                onSelect = { view = InstancesView.valueOf(it) },
            )
            Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Outlined.Add, fontSize = 12.5f)
        }
        Spacer(Modifier.height(10.dp))

        if (state.instances.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.GridView,
                title = "还没有实例",
                desc = "创建一个实例，选择游戏版本与加载器后即可开始。",
                action = {
                    Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Add)
                },
            )
            return@Column
        }
        if (filtered.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Search,
                title = "没有匹配的实例",
                desc = "换个关键词，或清空搜索条件。",
                action = { Btn("清空搜索", { query = "" }, kind = BtnKind.SECONDARY) },
            )
            return@Column
        }

        if (view == InstancesView.GRID) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                val columns = if (maxWidth >= 1080.dp) 3 else if (maxWidth >= 760.dp) 2 else 1
                val rows = (filtered + listOf<Instance?>(null)).chunked(columns)
                LazyScrollArea(Modifier.fillMaxSize()) {
                    items(rows.size) { ri ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rows[ri].forEach { inst ->
                                Box(Modifier.weight(1f)) {
                                    if (inst == null) NewInstanceCard(model) else InstanceCard(inst, state, model, filtered.size)
                                }
                            }
                            repeat(columns - rows[ri].size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        } else {
            InstanceList(filtered, state, model)
        }
    }
}

@Composable
private fun InstanceCard(inst: Instance, state: State, model: LauncherModel, total: Int) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menu by remember { mutableStateOf(false) }
    val running = state.running?.instanceId == inst.id
    val crashed = state.crash?.instanceId == inst.id
    val installed = state.installedVersions.contains(inst.versionId)
    val statusColor = when {
        running -> C.ok
        crashed -> C.err
        !installed -> C.warn
        else -> C.tx4
    }
    val statusText = when {
        running -> "运行中"
        crashed -> "异常"
        !installed -> "文件未下载"
        else -> "就绪"
    }
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (hovered) C.elev else C.panel)
                .border(1.dp, if (hovered) C.strokeStrong else C.strokeInput, RoundedCornerShape(14.dp))
                .clickable(interactionSource = interaction, indication = null) { model.openInstance(inst.id) }
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                BlockIcon(inst.icon, 46.dp, radius = 12.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            inst.name,
                            color = C.tx1,
                            fontSize = T.s135,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (inst.id == state.selectedId) Chip("当前", Tone.ACC)
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(inst.versionId, color = C.accSoft, fontSize = T.s115, fontWeight = FontWeight.Medium)
                        Chip(inst.loaderLabel, if (inst.loader.name == "VANILLA") Tone.DIM else Tone.INFO)
                    }
                }
                StatusDot(statusColor, glow = running)
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${fmtDate(inst.lastPlayed)} · ${fmtBytes(state.instanceSizes[inst.id] ?: 0L)}",
                        color = C.tx3,
                        fontSize = T.s11,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(statusText, color = statusColor, fontSize = T.s10)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(C.accStrong)
                            .clickable {
                                model.selectInstance(inst.id)
                                model.launch()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, "启动", tint = Color(0xFF0A1020), modifier = Modifier.size(15.dp))
                    }
                    IconBtn(
                        Icons.Outlined.MoreVert,
                        "更多",
                        { menu = true },
                        bordered = true,
                        size = 30.dp,
                        iconSize = 15.dp,
                    )
                }
            }
        }
        PopupMenu(
            expanded = menu,
            onDismiss = { menu = false },
            alignment = Alignment.BottomEnd,
            offset = androidx.compose.ui.unit.IntOffset(0, -4),
            width = 190.dp,
        ) {
            MenuItem("打开实例", { menu = false; model.openInstance(inst.id) }, icon = Icons.Outlined.GridView)
            MenuItem("重命名", { menu = false; model.requestRename(inst) }, icon = Icons.Outlined.Edit)
            MenuItem("复制实例", { menu = false; model.duplicateInstance(inst) }, icon = Icons.Outlined.ContentCopy)
            MenuItem("打开目录", { menu = false; model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
            MenuDivider()
            MenuItem("删除", { menu = false; model.requestDelete(inst) }, icon = Icons.Outlined.DeleteOutline, danger = true)
        }
    }
}

@Composable
private fun NewInstanceCard(model: LauncherModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(C.panel.copy(alpha = .45f))
            .border(1.dp, C.strokeInput, RoundedCornerShape(14.dp))
            .clickable { model.openWizard() }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(C.accBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = C.accSoft, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text("创建实例", color = C.tx2, fontSize = T.s125, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text("版本 / 整合包 / 导入文件", color = C.tx4, fontSize = T.s10)
    }
}

@Composable
private fun InstanceList(list: List<Instance>, state: State, model: LauncherModel) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().height(30.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("实例", color = C.tx4, fontSize = T.s10, modifier = Modifier.weight(1f))
            Text("版本", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(100.dp))
            Text("加载器", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(90.dp))
            Text("上次游玩", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(120.dp))
            Text("大小", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(80.dp))
            Text("状态", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(100.dp))
            Spacer(Modifier.width(80.dp))
        }
        LazyScrollArea(Modifier.fillMaxSize()) {
            items(list, key = { it.id }) { inst ->
                val running = state.running?.instanceId == inst.id
                val crashed = state.crash?.instanceId == inst.id
                val installed = state.installedVersions.contains(inst.versionId)
                val statusColor = when {
                    running -> C.ok
                    crashed -> C.err
                    !installed -> C.warn
                    else -> C.tx4
                }
                var menu by remember { mutableStateOf(false) }
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (hovered) C.elev else Color.Transparent)
                            .clickable(interactionSource = interaction, indication = null) { model.openInstance(inst.id) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            BlockIcon(inst.icon, 30.dp, radius = 8.dp)
                            Text(inst.name, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Medium, maxLines = 1)
                            if (inst.id == state.selectedId) Chip("当前", Tone.ACC)
                        }
                        Text(inst.versionId, color = C.accSoft, fontSize = T.s115, modifier = Modifier.width(100.dp))
                        Text(inst.loaderLabel, color = C.tx2, fontSize = T.s115, modifier = Modifier.width(90.dp))
                        Text(fmtDate(inst.lastPlayed), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(120.dp))
                        Text(fmtBytes(state.instanceSizes[inst.id] ?: 0L), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(80.dp))
                        Row(Modifier.width(100.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusDot(statusColor)
                            Text(
                                when {
                                    running -> "运行中"
                                    crashed -> "异常"
                                    !installed -> "未下载"
                                    else -> "就绪"
                                },
                                color = statusColor,
                                fontSize = T.s11,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconBtn(Icons.Filled.PlayArrow, "启动", { model.selectInstance(inst.id); model.launch() }, size = 28.dp, iconSize = 15.dp, tint = C.acc)
                            IconBtn(Icons.Outlined.MoreVert, "更多", { menu = true }, size = 28.dp, iconSize = 15.dp)
                        }
                    }
                    PopupMenu(
                        expanded = menu,
                        onDismiss = { menu = false },
                        alignment = Alignment.BottomEnd,
                        offset = androidx.compose.ui.unit.IntOffset(0, -4),
                        width = 190.dp,
                    ) {
                        MenuItem("打开实例", { menu = false; model.openInstance(inst.id) }, icon = Icons.Outlined.GridView)
                        MenuItem("重命名", { menu = false; model.requestRename(inst) }, icon = Icons.Outlined.Edit)
                        MenuItem("复制实例", { menu = false; model.duplicateInstance(inst) }, icon = Icons.Outlined.ContentCopy)
                        MenuItem("打开目录", { menu = false; model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
                        MenuDivider()
                        MenuItem("删除", { menu = false; model.requestDelete(inst) }, icon = Icons.Outlined.DeleteOutline, danger = true)
                    }
                }
            }
        }
    }
}
