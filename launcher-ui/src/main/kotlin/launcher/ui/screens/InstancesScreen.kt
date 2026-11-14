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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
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
import launcher.ui.model.WizardSource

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
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("全部实例", color = C.tx1, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.6).sp)
                        Chip("${state.instances.size}", Tone.DIM)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (state.instances.isEmpty()) "创建第一个世界，Aurora 会处理其余的事。"
                        else "管理你的世界、版本与加载器 · 共 ${fmtBytes(state.instanceSizes.values.sum())}",
                        color = C.tx3,
                        fontSize = T.s12,
                    )
                }
                Spacer(Modifier.weight(1f))
                Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 40.dp, icon = Icons.Outlined.Add, fontSize = 12.5f)
            }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.width(if (narrow) 220.dp else 286.dp)) {
                    launcher.ui.design.SearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "搜索名称 / 版本…",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!narrow) {
                    SelectField(
                        text = sort.label,
                        options = InstanceSort.entries.map { SelectOption(it.name, it.label) },
                        onSelect = { sort = InstanceSort.valueOf(it) },
                        width = 118.dp,
                        height = 38.dp,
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
                Spacer(Modifier.weight(1f))
                Text(
                    if (query.isBlank()) "${filtered.size} 个世界" else "找到 ${filtered.size} 个",
                    color = C.tx4,
                    fontSize = T.s10,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Spacer(Modifier.height(16.dp))

            when {
                state.instances.isEmpty() -> EmptyLibrary(model)
                filtered.isEmpty() -> EmptyState(
                    icon = Icons.Outlined.Search,
                    title = "没有匹配的实例",
                    desc = "换个关键词，或清空搜索条件。",
                    action = { Btn("清空搜索", { query = "" }, kind = BtnKind.SECONDARY) },
                )
                view == InstancesView.GRID -> {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val columns = if (maxWidth >= 1180.dp) 3 else if (maxWidth >= 760.dp) 2 else 1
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
                            item {
                                Spacer(Modifier.height(4.dp))
                                LibraryFooter(model)
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
                else -> InstanceList(filtered, state, model)
            }
        }
    }
}

@Composable
private fun InstanceCard(inst: Instance, state: State, model: LauncherModel) {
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
        crashed -> "异常退出"
        !installed -> "文件未下载"
        else -> "就绪"
    }
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .shadow(if (hovered) 26.dp else 0.dp, RoundedCornerShape(22.dp), ambientColor = C.acc.copy(alpha = .22f), spotColor = C.acc.copy(alpha = .18f))
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        if (hovered) listOf(Color(0xFF152344), Color(0xFF0B1223)) else listOf(Color(0xFF101A31), Color(0xFF0A1020)),
                    ),
                )
                .border(
                    1.dp,
                    when {
                        running -> C.ok.copy(alpha = .35f)
                        hovered -> C.acc.copy(alpha = .35f)
                        else -> Color.White.copy(alpha = .065f)
                    },
                    RoundedCornerShape(22.dp),
                )
                .clickable(interactionSource = interaction, indication = null) { model.openInstance(inst.id) }
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color.White.copy(alpha = .04f))
                        .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    BlockIcon(inst.icon, 46.dp, radius = 12.dp)
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            inst.name,
                            color = C.tx1,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-.2).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (inst.id == state.selectedId) Chip("当前", Tone.ACC)
                    }
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(inst.versionId, color = C.accSoft, fontSize = T.s11, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                        Chip(inst.loaderLabel, if (inst.loader.name == "VANILLA") Tone.DIM else Tone.INFO)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusDot(statusColor, glow = running)
                    Text(statusText, color = statusColor, fontSize = 9.5.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(fmtDate(inst.lastPlayed), color = C.tx3, fontSize = T.s10, maxLines = 1)
                Dot()
                Text("${state.worldCounts[inst.id] ?: 0} 世界", color = C.tx3, fontSize = T.s10)
                Dot()
                Text(fmtBytes(state.instanceSizes[inst.id] ?: 0L), color = C.tx3, fontSize = T.s10)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (inst.notes.isBlank()) "进入实例，管理模组、版本与启动参数" else inst.notes,
                    color = C.tx4,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .shadow(14.dp, RoundedCornerShape(12.dp), ambientColor = C.accStrong.copy(alpha = .35f), spotColor = C.accStrong.copy(alpha = .35f))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(C.gradStart, C.gradEnd)))
                            .clickable {
                                model.selectInstance(inst.id)
                                model.launch()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, "启动", tint = Color.White, modifier = Modifier.size(19.dp))
                    }
                    IconBtn(
                        Icons.Outlined.MoreVert,
                        "更多",
                        { menu = true },
                        bordered = true,
                        size = 38.dp,
                        iconSize = 16.dp,
                    )
                }
            }
        }
        PopupMenu(
            expanded = menu,
            onDismiss = { menu = false },
            alignment = Alignment.BottomEnd,
            offset = IntOffset(0, -4),
            width = 196.dp,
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
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Column(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    if (hovered) listOf(Color(0xFF101C37), Color(0xFF0A1121)) else listOf(Color(0xFF0B1223), Color(0xFF080D18)),
                ),
            )
            .border(1.dp, if (hovered) C.acc.copy(alpha = .32f) else C.strokeInput, RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null) { model.openWizard() }
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(C.accBgStrong, C.cyan.copy(alpha = .08f))))
                .border(1.dp, C.acc.copy(alpha = .28f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = C.accSoft, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("创建新世界", color = C.tx1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text("从游戏版本、整合包或本地文件开始", color = C.tx4, fontSize = 10.sp)
    }
}

@Composable
private fun EmptyLibrary(model: LauncherModel) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(C.accBgStrong, C.cyan.copy(alpha = .07f))))
                .border(1.dp, C.acc.copy(alpha = .24f), RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.GridView, null, tint = C.accSoft, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("这里还没有世界", color = C.tx1, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("创建一个实例，选择版本与加载器后即可开始。", color = C.tx3, fontSize = T.s12)
        Spacer(Modifier.height(18.dp))
        Btn("创建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 44.dp, icon = Icons.Outlined.Add)
    }
}

@Composable
private fun LibraryFooter(model: LauncherModel) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FooterAction(
            Icons.Outlined.Extension,
            "发现模组",
            "从 Modrinth 为当前实例添加内容",
            C.accSoft,
            Modifier.weight(1f),
        ) { model.openPage(Page.STORE) }
        FooterAction(
            Icons.Outlined.Inventory2,
            "导入整合包",
            "解析 .mrpack 并创建独立实例",
            C.cyanSoft,
            Modifier.weight(1f),
        ) { model.openWizard(); model.wizardSetSource(WizardSource.MODPACK) }
        FooterAction(
            Icons.Outlined.Storage,
            "数据目录",
            "版本、资源与实例的共享根目录",
            C.violet,
            Modifier.weight(1f),
        ) { model.openDataFolder() }
    }
}

@Composable
private fun FooterAction(
    icon: ImageVector,
    title: String,
    desc: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier
            .height(70.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (hovered) C.elev else C.panelSoft.copy(alpha = .6f))
            .border(1.dp, if (hovered) C.strokeStrong else C.strokeInput, RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = .1f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(desc, color = C.tx4, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Dot() {
    Box(Modifier.size(3.dp).clip(CircleShape).background(C.tx4.copy(alpha = .65f)))
}

@Composable
private fun InstanceList(list: List<Instance>, state: State, model: LauncherModel) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("实例", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
            Text("版本", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(104.dp))
            Text("加载器", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(92.dp))
            Text("上次游玩", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(126.dp))
            Text("大小", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(84.dp))
            Text("状态", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(104.dp))
            Spacer(Modifier.width(82.dp))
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
                            .height(62.dp)
                            .padding(bottom = 5.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (hovered) C.elev else Color.Transparent)
                            .clickable(interactionSource = interaction, indication = null) { model.openInstance(inst.id) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BlockIcon(inst.icon, 36.dp, radius = 10.dp)
                            Text(inst.name, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Medium, maxLines = 1)
                            if (inst.id == state.selectedId) Chip("当前", Tone.ACC)
                        }
                        Text(inst.versionId, color = C.accSoft, fontSize = T.s115, modifier = Modifier.width(104.dp), fontFamily = FontFamily.Monospace)
                        Text(inst.loaderLabel, color = C.tx2, fontSize = T.s115, modifier = Modifier.width(92.dp))
                        Text(fmtDate(inst.lastPlayed), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(126.dp))
                        Text(fmtBytes(state.instanceSizes[inst.id] ?: 0L), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(84.dp))
                        Row(Modifier.width(104.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            IconBtn(Icons.Filled.PlayArrow, "启动", { model.selectInstance(inst.id); model.launch() }, size = 32.dp, iconSize = 16.dp, tint = C.acc)
                            IconBtn(Icons.Outlined.MoreVert, "更多", { menu = true }, size = 32.dp, iconSize = 16.dp)
                        }
                    }
                    PopupMenu(
                        expanded = menu,
                        onDismiss = { menu = false },
                        alignment = Alignment.BottomEnd,
                        offset = IntOffset(0, -4),
                        width = 196.dp,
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
