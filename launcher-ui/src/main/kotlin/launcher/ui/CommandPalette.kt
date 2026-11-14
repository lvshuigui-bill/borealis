package launcher.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.C
import launcher.ui.design.T
import launcher.ui.design.fmtDate
import launcher.ui.model.Page
import launcher.ui.model.State

private sealed interface PaletteRow {
    data class Header(val group: String) : PaletteRow
    data class Row(val item: CommandItem, val flatIndex: Int) : PaletteRow
}

private data class CommandItem(
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val accent: Color = C.accSoft,
    val action: () -> Unit,
)

@Composable
fun CommandPalette(state: State, model: LauncherModel, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var index by remember { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val listState = rememberLazyListState()

    val commands = remember(state.page, state.instances, state.running, state.selectedId) {
        buildList {
            add(CommandItem("工作台", "回到当前实例概览", "前往", Icons.Outlined.Home) { model.openPage(Page.HOME) })
            add(CommandItem("实例库", "浏览、复制、重命名全部实例", "前往", Icons.Outlined.GridView) { model.openPage(Page.INSTANCES) })
            add(CommandItem("内容工坊", "从 Modrinth 发现模组、光影与整合包", "前往", Icons.Outlined.Download) { model.openPage(Page.STORE) })
            add(CommandItem("偏好设置", "字号、内存、Java 与账号", "前往", Icons.Outlined.Settings) { model.openPage(Page.SETTINGS) })
            add(CommandItem("创建实例", "选择版本与加载器，开启新世界", "操作", Icons.Outlined.Add) { model.openWizard() })
            add(CommandItem("添加离线账号", "用新的玩家名开始游戏", "操作", Icons.Outlined.PersonAdd) { model.openAddAccount() })
            add(CommandItem("打开控制台", "查看 stdout / stderr 实时日志", "工具", Icons.Outlined.Terminal) { model.setConsoleExpanded(true) })
            add(CommandItem("下载任务", "查看正在下载与校验的文件", "工具", Icons.Outlined.Download) { model.setTrayOpen(true) })
            state.selected?.let { inst ->
                add(CommandItem("启动 ${inst.name}", "${inst.versionId} · ${inst.loaderLabel}", "实例", Icons.Filled.PlayArrow, C.ok) { model.launch() })
                add(CommandItem("打开 ${inst.name}", "进入实例详情与管理页", "实例", Icons.Outlined.Folder) { model.openInstance(inst.id) })
                add(CommandItem("打开实例目录", inst.dir, "工具", Icons.Outlined.Folder) { model.openInstanceFolder(inst) })
                add(CommandItem("重新校验文件", "逐文件比对 SHA-1", "工具", Icons.Outlined.Refresh) { model.reverify() })
            }
            if (state.running != null) {
                add(CommandItem("停止游戏", "优雅结束当前游戏进程", "实例", Icons.Outlined.StopCircle, C.err) { model.stopGame() })
            }
        }
    }

    val filtered = remember(query, commands) {
        val q = query.trim()
        if (q.isBlank()) commands
        else commands.filter {
            it.title.contains(q, true) || it.subtitle.contains(q, true) || it.group.contains(q, true)
        }
    }.take(24)
    val groups = filtered.groupBy { it.group }

    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(query, filtered.size) {
        index = 0
        listState.scrollToItem(0)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF03050A).copy(alpha = .72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .padding(top = 86.dp)
                .width(640.dp)
                .shadow(50.dp, RoundedCornerShape(24.dp), ambientColor = C.accStrong.copy(alpha = .24f))
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF121C34), Color(0xFF0A1020))),
                )
                .border(1.dp, Color.White.copy(alpha = .1f), RoundedCornerShape(24.dp))
                .pointerInput(Unit) {},
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(C.accBgStrong),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Search, null, tint = C.accSoft, modifier = Modifier.size(18.dp))
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = C.tx1, fontSize = 16.sp),
                    cursorBrush = SolidColor(C.accSoft),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focus)
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionDown -> {
                                    if (filtered.isNotEmpty()) index = (index + 1) % filtered.size
                                    true
                                }
                                Key.DirectionUp -> {
                                    if (filtered.isNotEmpty()) index = (index - 1 + filtered.size) % filtered.size
                                    true
                                }
                                Key.Enter, Key.NumPadEnter -> {
                                    filtered.getOrNull(index)?.action?.invoke()
                                    onClose()
                                    true
                                }
                                Key.Escape -> {
                                    onClose()
                                    true
                                }
                                else -> false
                            }
                        },
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text("输入页面、实例或操作…", color = C.tx3, fontSize = 15.sp)
                            }
                            inner()
                        }
                    },
                )
                Text(
                    "ESC",
                    color = C.tx4,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(C.inset)
                        .border(1.dp, C.strokeInput, RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f)))
            if (filtered.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().height(150.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("没有找到匹配的命令", color = C.tx2, fontSize = T.s13, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text("试试“实例”“下载”“控制台”", color = C.tx4, fontSize = T.s11)
                }
            } else {
                val rows = remember(groups) {
                    buildList<PaletteRow> {
                        var flat = 0
                        groups.forEach { (group, items) ->
                            add(PaletteRow.Header(group))
                            items.forEach { add(PaletteRow.Row(it, flat)) ; flat++ }
                        }
                    }
                }
                LaunchedEffect(index, rows) {
                    val target = rows.indexOfFirst { it is PaletteRow.Row && it.flatIndex == index }
                    if (target >= 0) listState.animateScrollToItem(target)
                }
                Box(Modifier.fillMaxWidth().heightIn(max = 470.dp)) {
                    LazyColumn(
                        Modifier.fillMaxWidth().padding(end = 6.dp),
                        state = listState,
                    ) {
                        items(rows.size) { i ->
                            when (val row = rows[i]) {
                                is PaletteRow.Header -> Text(
                                    row.group.uppercase(),
                                    color = C.tx4,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.8.sp,
                                    modifier = Modifier.padding(start = 10.dp, top = 9.dp, bottom = 4.dp),
                                )
                                is PaletteRow.Row -> CommandRow(row.item, row.flatIndex == index) {
                                    row.item.action()
                                    onClose()
                                }
                            }
                        }
                        item { Spacer(Modifier.height(8.dp)) }
                    }
                    val info = listState.layoutInfo
                    val total = info.totalItemsCount
                    val visible = info.visibleItemsInfo
                    if (visible.isNotEmpty() && total > visible.size) {
                        val first = visible.first().index
                        BoxWithConstraints(
                            Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(4.dp)
                                .padding(vertical = 8.dp),
                        ) {
                            val track = maxHeight
                            val frac = visible.size.toFloat() / total
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(track * frac)
                                    .offset(y = track * (first.toFloat() / total))
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(C.acc.copy(alpha = .42f)),
                            )
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .06f)))
            Row(
                Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("↑↓ 选择", color = C.tx4, fontSize = 9.5.sp)
                Text("↵ 执行", color = C.tx4, fontSize = 9.5.sp)
                Spacer(Modifier.weight(1f))
                Text("Ctrl K 随时呼出", color = C.tx4, fontSize = 9.5.sp)
            }
        }
    }
}

@Composable
private fun CommandRow(item: CommandItem, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                when {
                    selected -> Brush.horizontalGradient(listOf(C.accBgStrong, C.accBg.copy(alpha = .4f)))
                    hovered -> SolidColor(C.hover.copy(alpha = .8f))
                    else -> SolidColor(Color.Transparent)
                },
            )
            .border(1.dp, if (selected) C.acc.copy(alpha = .2f) else Color.Transparent, RoundedCornerShape(11.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(C.inset.copy(alpha = .8f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, null, tint = if (selected) item.accent else C.tx3, modifier = Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, color = if (selected) C.tx1 else C.tx2, fontSize = T.s125, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(item.subtitle, color = C.tx4, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) {
            Text("↵", color = C.accSoft, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }
    }
}
