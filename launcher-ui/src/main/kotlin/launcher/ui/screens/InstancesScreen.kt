package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import launcher.ui.design.SearchField
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.design.dashedBorder
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.model.*
import launcher.ui.model.Instance
import launcher.ui.model.State

private enum class InstView { GRID, LIST }

private enum class InstSort(val label: String) {
    RECENT("最近游玩"), NAME("名称"), VERSION("版本")
}

@Composable
fun InstancesScreen(state: State, model: LauncherModel) {
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(InstSort.RECENT) }
    var view by remember { mutableStateOf(InstView.GRID) }
    val filtered = state.instances
        .filter {
            query.isBlank() || it.name.contains(query, true) || it.versionId.contains(query, true) ||
                it.loaderLabel.contains(query, true)
        }
        .sortedWith(
            when (sort) {
                InstSort.RECENT -> compareByDescending<Instance> { it.lastPlayed ?: 0L }
                InstSort.NAME -> compareBy { it.name.lowercase() }
                InstSort.VERSION -> compareBy { it.versionId }
            },
        )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth < 900.dp
        Column(Modifier.fillMaxSize().padding(horizontal = D.pageH, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.width(if (narrow) 190.dp else 262.dp)) {
                    SearchField(query, { query = it }, "搜索名称、版本、加载器", height = 34.dp)
                }
                Segmented(
                    listOf(
                        SegOption(InstView.GRID.name, if (narrow) "" else "卡片", Icons.Outlined.GridView),
                        SegOption(InstView.LIST.name, if (narrow) "" else "列表", Icons.Outlined.ViewList),
                    ),
                    view.name,
                    { view = InstView.valueOf(it) },
                )
                Spacer(Modifier.weight(1f))
                SelectField(sort.label, InstSort.entries.map { SelectOption(it.name, it.label) }, { sort = InstSort.valueOf(it) }, width = 118.dp, height = 34.dp)
                Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Outlined.Add)
            }
            Spacer(Modifier.height(14.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.instances.isEmpty() -> EmptyLibrary(model)
                    filtered.isEmpty() -> EmptyState(Icons.Outlined.Search, "没有匹配的实例", "换个关键词，或清空搜索条件。") {
                        Btn("清空搜索", { query = "" }, kind = BtnKind.SECONDARY, height = 34.dp)
                    }
                    view == InstView.GRID -> GridList(filtered, state, model)
                    else -> InstanceTable(filtered, state, model)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(D.r11))
                    .background(C.surface2)
                    .border(1.dp, C.line, RoundedCornerShape(D.r11))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                SumText(state.instances.size.toString(), " 个实例")
                SumText("磁盘 ", fmtBytes(state.instanceSizes.values.sum()))
                SumText("默认启动 ", state.selected?.name ?: "—")
                Spacer(Modifier.weight(1f))
                Text("按 Ctrl+N 新建 · 卡片右下角可直接启动", color = C.tx4, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun SumText(prefix: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(prefix, color = C.tx3, fontSize = 11.5.sp)
        Text(value, color = C.tx1, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun GridList(list: List<Instance>, state: State, model: LauncherModel) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 980.dp) 3 else if (maxWidth >= 680.dp) 2 else 1
        val rows = (list + listOf<Instance?>(null)).chunked(columns)
        LazyScrollArea(Modifier.fillMaxSize()) {
            items(rows.size) { ri ->
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    rows[ri].forEach { item ->
                        Box(Modifier.weight(1f)) {
                            if (item == null) NewCard(model) else InstanceCard(item, state, model)
                        }
                    }
                    repeat(columns - rows[ri].size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item { Spacer(Modifier.height(2.dp)) }
        }
    }
}

@Composable
private fun InstanceCard(inst: Instance, state: State, model: LauncherModel) {
    val installed = state.installedVersions.contains(inst.versionId)
    val current = inst.id == state.selectedId
    var menu by remember(inst.id) { mutableStateOf(false) }
    SurfaceCard(
        Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clickable { model.openInstance(inst.id) },
        padding = 16.dp,
        border = if (current) C.blueLine else C.line,
        elevation = if (current) 5.dp else 2.dp,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            BlockIcon(inst.icon, 44.dp, radius = 10.dp)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(inst.name, color = C.tx1, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (current) Chip("当前", Tone.BLUE)
                }
                Spacer(Modifier.height(3.dp))
                Text(inst.versionId + " · " + inst.loaderLabel + (inst.loaderVersion?.let { " " + it } ?: ""), color = C.tx3, fontSize = 11.5.sp, maxLines = 1)
            }
            Box {
                IconBtn(Icons.Outlined.MoreVert, "更多", { menu = true }, tint = C.tx3)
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
            if (installed) Chip("就绪", Tone.OK, dot = true) else Chip("文件未下载", Tone.WARN, dot = true)
            val effectiveJava = inst.javaMajor ?: if (inst.id == state.selectedId) state.javaInstall?.major else null
            if (effectiveJava != null) Chip("Java " + effectiveJava, Tone.GRAY)
            Chip((inst.memoryMb / 1024).toString() + " GB", Tone.GRAY)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            (state.worldCounts[inst.id] ?: 0).toString() + " 个世界 · " + (if (inst.lastPlayed != null) "上次正常退出" else "首次启动需补全文件"),
            color = C.tx3,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawLine(C.surface3, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(fmtDate(inst.lastPlayed), color = C.tx3, fontSize = 11.sp)
            Text("·", color = C.tx4, fontSize = 11.sp)
            Text(fmtBytes(state.instanceSizes[inst.id] ?: 0L), color = C.tx3, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(C.blue50)
                    .pointerInput(inst.id) { detectTapGestures { model.selectInstance(inst.id); model.launch() } },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (installed) Icons.Filled.PlayArrow else Icons.Outlined.Download,
                    if (installed) "启动" else "下载",
                    tint = C.blue,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
private fun NewCard(model: LauncherModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(238.dp)
            .clip(RoundedCornerShape(D.r14))
            .dashedBorder(C.line3, D.r14)
            .background(C.surface.copy(alpha = .45f))
            .clickable { model.openWizard() },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(D.r12)).background(C.blue50), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, null, tint = C.blue, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text("新建实例", color = C.tx2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        Text("原版 / Fabric / Forge / 整合包", color = C.tx3, fontSize = 11.5.sp)
    }
}

@Composable
private fun EmptyLibrary(model: LauncherModel) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(D.r14)).background(C.surface3), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Add, null, tint = C.tx3, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text("还没有实例", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("创建第一个世界，启动器会处理下载与校验", color = C.tx3, fontSize = 12.sp)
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
            Text("实例", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.weight(1f))
            Text("状态", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(92.dp))
            Text("上次游玩", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(96.dp))
            Text("磁盘", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(80.dp))
            Spacer(Modifier.width(34.dp))
        }
        LazyScrollArea(Modifier.fillMaxSize()) {
            items(list) { inst ->
                val installed = state.installedVersions.contains(inst.versionId)
                Row(
                    Modifier.fillMaxWidth().height(60.dp).clickable { model.openInstance(inst.id) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BlockIcon(inst.icon, 30.dp, radius = 8.dp)
                        Column {
                            Text(inst.name, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            Text(inst.versionId + " · " + inst.loaderLabel, color = C.tx3, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                    Box(Modifier.width(92.dp)) {
                        if (installed) Chip("就绪", Tone.OK, dot = true) else Chip("未下载", Tone.WARN, dot = true)
                    }
                    Text(fmtDate(inst.lastPlayed), color = C.tx3, fontSize = 11.sp, modifier = Modifier.width(96.dp))
                    Text(fmtBytes(state.instanceSizes[inst.id] ?: 0L), color = C.tx3, fontSize = 11.sp, modifier = Modifier.width(80.dp))
                    IconBtn(Icons.Filled.PlayArrow, "启动", { model.selectInstance(inst.id); model.launch() }, size = 28.dp, bordered = true, tint = C.blue, iconSize = 14.dp)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.surface3))
            }
        }
    }
}
