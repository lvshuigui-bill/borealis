package launcher.ui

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.ProgressBar
import launcher.ui.design.StatusDot
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.fmtElapsed
import launcher.ui.design.fmtPlayTime
import launcher.ui.model.ConsoleTab
import launcher.ui.model.LaunchState
import launcher.ui.model.LogLevel
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.TaskStatus
import launcher.ui.model.UiTask

// ---------------------------------------------------------------------------
// 底部启动坞（68dp）
// ---------------------------------------------------------------------------

@Composable
fun LaunchBar(state: State, model: LauncherModel, compact: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .background(C.surface)
            .border(width = 1.dp, color = C.line)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InstanceChip(state, model, compact)
        if (!compact) {
            Box(Modifier.width(1.dp).height(30.dp).background(C.line))
            DockStatus(state, Modifier.weight(1f))
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (state.tasks.isNotEmpty()) {
            DownloadChip(state, model, compact)
        }
        ConsoleChip(state, model)
        PlayArea(state, model, compact)
    }
}

@Composable
private fun InstanceChip(state: State, model: LauncherModel, compact: Boolean) {
    val inst = state.selected
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box {
        Row(
            Modifier
                .height(46.dp)
                .widthIn()
                .clip(RoundedCornerShape(D.r10))
                .background(if (state.instanceMenuOpen) C.blue50 else if (hovered) C.surface3 else Color.Transparent)
                .clickable(interactionSource = interaction, indication = null) {
                    if (inst == null) model.openWizard() else model.toggleInstanceMenu()
                }
                .padding(start = 6.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (inst != null) {
                BlockIcon(inst.icon, 30.dp, radius = 8.dp)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(inst.name, color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        if (state.running?.instanceId == inst.id) StatusDot(C.ok)
                    }
                    Text(
                        inst.versionId + " · " + inst.loaderLabel,
                        color = C.tx3,
                        fontSize = T.s11,
                        maxLines = 1,
                    )
                }
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx4, modifier = Modifier.size(13.dp))
            } else {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(D.r8)).background(C.blue50),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Add, null, tint = C.blue, modifier = Modifier.size(16.dp))
                }
                Column {
                    Text("创建或选择实例", color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium)
                    Text("开始第一段旅程", color = C.tx3, fontSize = T.s10)
                }
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx4, modifier = Modifier.size(13.dp))
            }
        }
        PopupMenu(
            expanded = state.instanceMenuOpen,
            onDismiss = { model.closeInstanceMenu() },
            alignment = Alignment.BottomStart,
            offset = IntOffset(0, -8),
            width = 320.dp,
        ) {
            state.instances.forEach { i ->
                val on = i.id == state.selectedId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(D.r8))
                        .background(if (on) C.blue50 else Color.Transparent)
                        .clickable { model.selectInstance(i.id); model.closeInstanceMenu() }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    BlockIcon(i.icon, 28.dp, radius = 7.dp)
                    Column(Modifier.weight(1f)) {
                        Text(i.name, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(i.versionId + " · " + i.loaderLabel, color = C.tx3, fontSize = T.s10, maxLines = 1)
                    }
                    if (on) Icon(Icons.Filled.PlayArrow, null, tint = C.blue, modifier = Modifier.size(13.dp))
                }
            }
            MenuDivider()
            MenuItem("新建实例", { model.closeInstanceMenu(); model.openWizard() }, icon = Icons.Outlined.Add)
            MenuItem("管理全部实例", { model.closeInstanceMenu(); model.openPage(Page.INSTANCES) }, icon = Icons.Outlined.Folder)
        }
    }
}

private fun Modifier.widthIn(): Modifier = this.width(280.dp)

@Composable
private fun DockStatus(state: State, modifier: Modifier = Modifier) {
    val (title, sub, color) = when (state.launchState) {
        LaunchState.S6_RUNNING -> Triple("游戏运行中", "日志与控制台实时更新", C.ok)
        LaunchState.S2_DOWNLOADING -> Triple("正在准备文件", state.busy?.label ?: "连接资源站", C.blue)
        LaunchState.S3_VERIFYING -> Triple("正在校验文件", "逐文件比对 SHA-1", C.blue)
        LaunchState.S4_MISSING_JAVA -> Triple("缺少 Java 运行时", "启动时自动下载 Temurin", C.warn)
        LaunchState.S7_CRASHED -> Triple("上次异常退出", "查看日志或重试启动", C.err)
        LaunchState.S0_NO_ACCOUNT -> Triple("尚未登录", "添加离线账号即可开始", C.warn)
        LaunchState.S1_NO_INSTANCE -> Triple("等待一个世界", "创建实例后即可启动", C.tx3)
        else -> Triple("准备就绪", "点击右侧启动", C.ok)
    }
    Row(modifier.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusDot(color)
        Column {
            Text(title, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(sub, color = C.tx3, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ConsoleChip(state: State, model: LauncherModel) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(if (hovered) C.surface3 else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null) {
                if (state.consoleExpanded) model.setConsoleExpanded(false) else model.setConsoleExpanded(true)
            }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Terminal, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        Text("日志", color = C.tx2, fontSize = T.s12)
        if (state.lines.isNotEmpty()) Chip(state.lines.size.toString(), Tone.GRAY)
    }
}

@Composable
private fun DownloadChip(state: State, model: LauncherModel, compact: Boolean) {
    val running = state.tasks.count { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
    val p = state.tasks.mapNotNull { it.progress }.average().takeIf { !it.isNaN() }?.toFloat() ?: 0f
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(C.surface3)
            .clickable { model.setTrayOpen(true) }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Outlined.Download, null, tint = C.blue, modifier = Modifier.size(13.dp))
        Text(running.toString() + " 项", color = C.tx2, fontSize = T.s11)
        ProgressBar(p, Modifier.width(46.dp), height = 3.dp)
    }
}

@Composable
private fun PlayArea(state: State, model: LauncherModel, compact: Boolean) {
    Box {
        when (state.launchState) {
            LaunchState.S6_RUNNING -> RunningButton(state, model)
            LaunchState.S2_DOWNLOADING, LaunchState.S3_VERIFYING -> Btn(
                "准备中 " + ((state.busy?.percent ?: 0f) * 100).toInt().toString() + "%",
                { model.setTrayOpen(true) },
                kind = BtnKind.PRIMARY,
                height = 44.dp,
                icon = Icons.Outlined.Download,
                progress = state.busy?.percent,
            )
            LaunchState.S4_MISSING_JAVA -> Btn(
                "下载 Java 并启动",
                { model.launch() },
                kind = BtnKind.PRIMARY,
                height = 44.dp,
                icon = Icons.Outlined.Memory,
            )
            LaunchState.S7_CRASHED -> Btn("重新启动", { model.retryLaunch() }, kind = BtnKind.DANGER, height = 44.dp, icon = Icons.Outlined.Refresh)
            LaunchState.S0_NO_ACCOUNT -> Btn("登录并游玩", { model.openAddAccount() }, kind = BtnKind.PRIMARY, height = 44.dp, icon = Icons.Outlined.Person)
            LaunchState.S1_NO_INSTANCE -> Btn("创建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 44.dp, icon = Icons.Outlined.Add)
            else -> ReadyPlayButton(model)
        }
        PopupMenu(
            expanded = state.playMenuOpen,
            onDismiss = { model.closePlayMenu() },
            alignment = Alignment.TopEnd,
            offset = IntOffset(0, -244),
            width = 236.dp,
        ) {
            MenuItem("离线启动", { model.closePlayMenu(); model.launchOffline() }, icon = Icons.Outlined.PlayCircle)
            MenuItem("打开游戏目录", { model.closePlayMenu(); model.openGameFolder() }, icon = Icons.Outlined.Folder)
            MenuItem("复制启动命令", { model.closePlayMenu(); model.copyLaunchCommand() }, icon = Icons.Outlined.ContentCopy)
            MenuDivider()
            MenuItem("重新校验文件", { model.closePlayMenu(); model.reverify() }, icon = Icons.Outlined.Refresh)
        }
    }
}

@Composable
private fun ReadyPlayButton(model: LauncherModel) {
    val shape = RoundedCornerShape(D.r10)
    Row(
        Modifier
            .width(176.dp)
            .height(44.dp)
            .clip(shape)
            .background(C.blue),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { model.launch() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("启动游戏", color = Color.White, fontSize = T.s135, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.width(1.dp).height(22.dp).background(Color.White.copy(alpha = .3f)))
        Box(
            Modifier.width(30.dp).fillMaxHeight().clickable { model.togglePlayMenu() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.ExpandMore, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun RunningButton(state: State, model: LauncherModel) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.running?.startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }
    val elapsed = ((now - (state.running?.startedAt ?: now)) / 1000).coerceAtLeast(0)
    Btn(
        "停止游戏  " + "%02d:%02d".format(elapsed / 60, elapsed % 60),
        { model.stopGame() },
        kind = BtnKind.SECONDARY,
        height = 44.dp,
        icon = Icons.Filled.Stop,
    )
}

// ---------------------------------------------------------------------------
// 下载托盘
// ---------------------------------------------------------------------------

@Composable
fun DownloadTray(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    Column(
        modifier
            .width(380.dp)
            .shadowCard()
            .clip(RoundedCornerShape(D.r14))
            .background(C.surface)
            .border(1.dp, C.line, RoundedCornerShape(D.r14))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("下载任务", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Chip(state.tasks.size.toString(), Tone.GRAY)
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.Outlined.ExpandMore, "收起", { model.setTrayOpen(false) }, size = 24.dp, iconSize = 13.dp)
        }
        Spacer(Modifier.height(6.dp))
        state.tasks.take(5).forEach { task -> TaskRow(task) }
        Divider(Modifier.padding(vertical = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val active = state.tasks.any { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
            if (active) TextAction("全部取消", { model.cancelOperation() }, tint = C.err)
            else TextAction("清除记录", { model.clearTasks() }, tint = C.tx3)
            Spacer(Modifier.weight(1f))
            TextAction("查看日志", { model.setConsoleExpanded(true) }, icon = Icons.Outlined.Terminal)
        }
    }
}

@Composable
private fun TaskRow(task: UiTask) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(D.r8)).background(C.surface3), contentAlignment = Alignment.Center) {
            when (task.status) {
                TaskStatus.DONE -> Icon(Icons.Outlined.Check, null, tint = C.ok, modifier = Modifier.size(14.dp))
                TaskStatus.FAILED -> Icon(Icons.Outlined.Close, null, tint = C.err, modifier = Modifier.size(14.dp))
                TaskStatus.CANCELED -> Icon(Icons.Outlined.Close, null, tint = C.tx4, modifier = Modifier.size(14.dp))
                else -> Icon(Icons.Outlined.Download, null, tint = C.blue, modifier = Modifier.size(14.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(task.title, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (task.progress != null && (task.status == TaskStatus.RUNNING || task.status == TaskStatus.VERIFYING)) {
                ProgressBar(task.progress, height = 3.dp)
            } else {
                Text(task.subtitle, color = C.tx3, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            if (task.progress != null) (task.progress * 100).toInt().toString() + "%" else task.status.name,
            color = C.tx3,
            fontSize = T.s10,
        )
    }
}

// ---------------------------------------------------------------------------
// 控制台抽屉
// ---------------------------------------------------------------------------

@Composable
fun ConsoleDrawer(state: State, model: LauncherModel) {
    if (!state.consoleExpanded) {
        val last = state.lines.lastOrNull()
        Row(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(C.surface2)
                .border(width = 1.dp, color = C.line)
                .clickable { model.setConsoleExpanded(true) }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Terminal, null, tint = C.tx3, modifier = Modifier.size(13.dp))
            Text("控制台", color = C.tx2, fontSize = T.s11, fontWeight = FontWeight.Medium)
            Text(
                last?.text ?: "启动游戏后，stdout / stderr 会实时显示在这里",
                color = if (last?.level == "ERROR") C.err else C.tx4,
                fontSize = T.s105,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(state.lines.size.toString() + " 行", color = C.tx4, fontSize = T.s10)
            IconBtn(Icons.Outlined.ContentCopy, "复制", { model.copyConsole() }, size = 22.dp, iconSize = 12.dp)
            IconBtn(Icons.Outlined.ExpandLess, "展开", { model.setConsoleExpanded(true) }, size = 22.dp, iconSize = 13.dp)
        }
    } else {
        ConsoleExpanded(state, model)
    }
}

@Composable
private fun ConsoleExpanded(state: State, model: LauncherModel) {
    val listState = rememberLazyListState()
    val tabLines = state.lines.filter { it.stream == state.consoleTab }
    val filtered = tabLines.filter { state.consoleLevel.matches(it) }
    LaunchedEffect(filtered.size, state.consoleAutoScroll, state.consoleTab, state.consoleLevel) {
        if (state.consoleAutoScroll && filtered.isNotEmpty()) listState.scrollToItem(filtered.lastIndex)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .height(224.dp)
            .background(C.surface2)
            .border(width = 1.dp, color = C.line),
    ) {
        Row(
            Modifier.fillMaxWidth().height(40.dp).background(C.surface).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Terminal, null, tint = C.blue, modifier = Modifier.size(14.dp))
            Text("控制台", color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
            ConsoleTab("stdout", tabLines.count { it.stream == ConsoleTab.STDOUT }, state.consoleTab == ConsoleTab.STDOUT) {
                model.setConsoleTab(ConsoleTab.STDOUT)
            }
            ConsoleTab("stderr", tabLines.count { it.stream == ConsoleTab.STDERR }, state.consoleTab == ConsoleTab.STDERR) {
                model.setConsoleTab(ConsoleTab.STDERR)
            }
            Spacer(Modifier.weight(1f))
            LogLevel.entries.forEach { level ->
                val on = state.consoleLevel == level
                Text(
                    level.label,
                    color = if (on) C.blue700 else C.tx4,
                    fontSize = T.s10,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (on) C.blue50 else Color.Transparent)
                        .clickable { model.setConsoleLevel(level) }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("跟随", color = C.tx4, fontSize = T.s10)
                ToggleSwitch(state.consoleAutoScroll, { model.setConsoleAutoScroll(it) })
            }
            TextAction("复制", { model.copyConsole() }, icon = Icons.Outlined.ContentCopy)
            TextAction("导出", { model.exportConsole() }, icon = Icons.Outlined.ArrowDownward)
            TextAction("清空", { model.clearConsole() }, icon = Icons.Outlined.Close)
            TextAction("收起", { model.setConsoleExpanded(false) }, icon = Icons.Outlined.ExpandMore)
        }
        Box(Modifier.fillMaxSize()) {
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (state.lines.isEmpty()) "启动游戏后，stdout / stderr 会实时显示在这里" else "当前筛选条件下没有日志",
                        color = C.tx4,
                        fontSize = T.s11,
                    )
                }
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), state = listState) {
                    itemsIndexed(filtered) { _, line ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(line.time, color = C.tx4, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                line.level,
                                color = when (line.level) {
                                    "ERROR" -> C.err
                                    "WARN" -> C.warn
                                    else -> C.tx4
                                },
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(34.dp),
                            )
                            Text(line.text, color = if (line.level == "ERROR") C.err else C.tx2, fontSize = 10.5.sp, fontFamily = FontFamily.Monospace, lineHeight = 15.sp)
                        }
                    }
                }
                androidx.compose.foundation.VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(listState),
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
                    style = androidx.compose.foundation.ScrollbarStyle(
                        minimalHeight = 24.dp,
                        thickness = 5.dp,
                        shape = RoundedCornerShape(3.dp),
                        hoverDurationMillis = 250,
                        unhoverColor = C.line3,
                        hoverColor = C.blue.copy(alpha = .55f),
                    ),
                )
            }
        }
    }
}

@Composable
private fun ConsoleTab(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) C.blue50 else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = if (selected) C.blue700 else C.tx3, fontSize = T.s10, fontFamily = FontFamily.Monospace)
        Text(count.toString(), color = C.tx4, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
    }
}

private fun Modifier.shadowCard(): Modifier = this.shadow(
    12.dp,
    RoundedCornerShape(D.r14),
    ambientColor = Color(0x1A161A22),
    spotColor = Color(0x1A161A22),
)

fun playTimeLabel(seconds: Long): String = fmtPlayTime(seconds)

fun elapsedLabel(startedAt: Long?): String = fmtElapsed(startedAt)
