package launcher.ui

import androidx.compose.foundation.VerticalScrollbar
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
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
import androidx.compose.ui.graphics.Brush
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
import launcher.ui.design.MenuHeader
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.ProgressBar
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.Tone
import launcher.ui.design.fmtElapsed
import launcher.ui.design.fmtBytes
import launcher.ui.model.BusyKind
import launcher.ui.model.ConsoleTab
import launcher.ui.model.LaunchState
import launcher.ui.model.LogLevel
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.TaskStatus
import launcher.ui.model.UiTask

// ---------------------------------------------------------------------------
// 全局启动栏
// ---------------------------------------------------------------------------

@Composable
fun LaunchBar(state: State, model: LauncherModel, compact: Boolean) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.stroke))
    Row(
        Modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(C.panel)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        InstanceChip(state, model)
        Spacer(Modifier.weight(1f))
        if (state.tasks.isNotEmpty()) {
            DownloadChip(state, model)
        }
        ConsoleChip(state, model)
        PlayArea(state, model)
    }
}

@Composable
private fun InstanceChip(state: State, model: LauncherModel) {
    val inst = state.selected
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box {
        Row(
            Modifier
                .heightIn(min = 66.dp)
                .widthIn(min = 210.dp, max = 430.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(C.elev)
                .border(
                    1.dp,
                    if (state.instanceMenuOpen) C.acc.copy(alpha = .55f) else if (hovered) C.strokeStrong else C.strokeInput,
                    RoundedCornerShape(10.dp),
                )
                .clickable(interactionSource = interaction, indication = null) {
                    if (inst == null) model.openWizard() else model.toggleInstanceMenu()
                }
                .padding(start = 8.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (inst != null) {
                BlockIcon(inst.icon, 28.dp, radius = 8.dp)
                Column(Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            inst.name,
                            color = C.tx1,
                            fontSize = T.s125,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.running?.instanceId == inst.id) {
                            Chip("运行中", Tone.OK)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(inst.versionId, color = C.accSoft, fontSize = T.s10, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text("·", color = C.tx4, fontSize = T.s10)
                        Text(inst.loaderLabel, color = C.tx3, fontSize = T.s10, maxLines = 1)
                        Text("·", color = C.tx4, fontSize = T.s10)
                        val javaText = state.requiredJava?.let { j ->
                            if (state.javaInstall != null) "Java $j" else "Java $j 未装"
                        } ?: "Java —"
                        Text(
                            javaText,
                            color = if (state.requiredJava != null && state.javaInstall == null) C.warn else C.tx3,
                            fontSize = T.s10,
                            maxLines = 1,
                        )
                        Text("·", color = C.tx4, fontSize = T.s10)
                        Text(
                            if (state.installed) "文件就绪" else "文件未下载",
                            color = if (state.installed) C.ok else C.warn,
                            fontSize = T.s10,
                            maxLines = 1,
                        )
                    }
                }
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(12.dp))
            } else {
                Box(
                    Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(C.inset),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.ArrowDownward, null, tint = C.tx4, modifier = Modifier.size(14.dp))
                }
                Text("创建或选择实例", color = C.tx2, fontSize = T.s125, fontWeight = FontWeight.Medium)
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(12.dp))
            }
        }
        PopupMenu(
            expanded = state.instanceMenuOpen,
            onDismiss = { model.closeInstanceMenu() },
            alignment = Alignment.BottomStart,
            offset = IntOffset(0, -8),
            width = 330.dp,
        ) {
            MenuHeader("切换实例")
            state.instances.forEach { i ->
                val on = i.id == state.selectedId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (on) C.accBg else Color.Transparent)
                        .clickable {
                            model.selectInstance(i.id)
                            model.closeInstanceMenu()
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    BlockIcon(i.icon, 28.dp, radius = 8.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(i.name, color = C.tx1, fontSize = T.s125, lineHeight = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Spacer(Modifier.height(1.dp))
                        Text("${i.versionId} · ${i.loaderLabel}", color = C.tx3, fontSize = T.s10, lineHeight = 15.sp, maxLines = 1)
                    }
                    if (on) Icon(Icons.Filled.Check, null, tint = C.acc, modifier = Modifier.size(14.dp))
                }
            }
            MenuDivider()
            MenuItem("新建实例", { model.closeInstanceMenu(); model.openWizard() }, icon = Icons.Outlined.Add)
            MenuItem("管理全部实例", { model.closeInstanceMenu(); model.openPage(Page.INSTANCES) }, icon = Icons.Outlined.Folder)
        }
    }
}

@Composable
private fun DownloadChip(state: State, model: LauncherModel) {
    val p = state.tasks.count { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
    val progress = state.tasks.mapNotNull { it.progress }.average().takeIf { !it.isNaN() }?.toFloat()
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(C.elev)
            .border(1.dp, C.strokeInput, RoundedCornerShape(8.dp))
            .clickable { model.setTrayOpen(true) }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Outlined.Download, null, tint = C.acc, modifier = Modifier.size(14.dp))
        Text(if (p > 0) "$p 项任务" else "任务完成", color = C.tx2, fontSize = T.s11, fontWeight = FontWeight.Medium)
        if (progress != null) {
            Box(Modifier.width(46.dp)) { ProgressBar(progress, height = 3.dp) }
        }
        Icon(Icons.Outlined.ExpandLess, null, tint = C.tx4, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun ConsoleChip(state: State, model: LauncherModel) {
    val count = state.lines.size
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (state.consoleExpanded) C.accBg else C.elev)
            .border(1.dp, if (state.consoleExpanded) C.acc.copy(alpha = .4f) else C.strokeInput, RoundedCornerShape(8.dp))
            .clickable { model.toggleConsole() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Terminal, null, tint = if (state.consoleExpanded) C.accSoft else C.tx3, modifier = Modifier.size(14.dp))
        Text("日志", color = if (state.consoleExpanded) Color(0xFFC9D6FF) else C.tx3, fontSize = T.s11, fontWeight = FontWeight.Medium)
        if (count > 0) {
            Text("$count", color = C.tx4, fontSize = T.s10, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun PlayArea(state: State, model: LauncherModel) {
    val ls = state.launchState
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (ls == LaunchState.S6_RUNNING) {
            StopButton(model)
        }
        if (ls == LaunchState.S2_DOWNLOADING || ls == LaunchState.S3_VERIFYING) {
            val p = state.busy?.percent ?: 0f
            val label = when (ls) {
                LaunchState.S2_DOWNLOADING -> {
                    val total = state.progress?.total ?: 0
                    val done = state.progress?.finished ?: 0
                    if (total > 0) "下载 ${(p * 100).toInt()}% · $done/$total" else "下载游戏文件…"
                }
                else -> {
                    val total = state.progress?.total ?: 0
                    val done = state.progress?.finished ?: 0
                    if (total > 0) "校验文件 $done/$total" else "校验文件…"
                }
            }
            Btn(
                label,
                { model.setTrayOpen(true) },
                Modifier.width(190.dp),
                BtnKind.PRIMARY,
                40.dp,
                icon = if (ls == LaunchState.S2_DOWNLOADING) Icons.Outlined.Download else Icons.Outlined.Check,
                progress = p,
            )
            IconBtn(
                Icons.Outlined.Close,
                "取消",
                { model.cancelOperation() },
                bordered = true,
                tint = C.err,
                size = 36.dp,
                iconSize = 15.dp,
            )
        } else {
            when (ls) {
                LaunchState.S0_NO_ACCOUNT -> Btn(
                    "登录并游玩",
                    { model.openAddAccount() },
                    Modifier.width(190.dp),
                    BtnKind.PRIMARY,
                    40.dp,
                    icon = Icons.Outlined.Person,
                )
                LaunchState.S1_NO_INSTANCE -> Btn(
                    "开始游戏",
                    { model.launch() },
                    Modifier.width(190.dp),
                    BtnKind.PRIMARY,
                    40.dp,
                    icon = Icons.Filled.PlayArrow,
                )
                LaunchState.S4_MISSING_JAVA -> Btn(
                    "下载 Java ${state.requiredJava ?: "?"} 并启动",
                    { model.launch() },
                    Modifier.width(190.dp),
                    BtnKind.PRIMARY,
                    40.dp,
                    icon = Icons.Outlined.Memory,
                )
                LaunchState.S6_RUNNING -> RunningButton(state, Modifier.width(190.dp))
                LaunchState.S7_CRASHED -> Btn(
                    "重试启动",
                    { model.retryLaunch() },
                    Modifier.width(190.dp),
                    BtnKind.DANGER,
                    40.dp,
                    icon = Icons.Outlined.Refresh,
                )
                else -> ReadyPlayButton(state, model)
            }
        }
    }
}

@Composable
private fun StopButton(model: LauncherModel) {
    IconBtn(
        Icons.Filled.Stop,
        "停止游戏",
        { model.stopGame() },
        bordered = true,
        tint = C.err,
        size = 40.dp,
        iconSize = 16.dp,
    )
}

@Composable
private fun RunningButton(state: State, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.running?.startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }
    val elapsed = ((now - (state.running?.startedAt ?: now)) / 1000).coerceAtLeast(0)
    Btn(
        "运行中 · %02d:%02d".format(elapsed / 60, elapsed % 60),
        {},
        modifier,
        BtnKind.RUN,
        40.dp,
        icon = Icons.Filled.PlayArrow,
    )
}

@Composable
private fun ReadyPlayButton(state: State, model: LauncherModel) {
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.width(190.dp).height(40.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(shape)
                .background(Brush.linearGradient(listOf(C.gradStart, C.gradEnd)))
                .shadow(14.dp, shape, ambientColor = C.accStrong.copy(alpha = .35f), spotColor = C.accStrong.copy(alpha = .35f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { model.launch() }
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color(0xFF0A1020), modifier = Modifier.size(16.dp))
                Text("启动游戏", color = Color(0xFF0A1020), fontSize = T.s135, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.width(1.dp).height(18.dp).background(Color(0x22000000)))
            Box(
                Modifier
                    .width(32.dp)
                    .fillMaxHeight()
                    .clickable { model.togglePlayMenu() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.ExpandMore, null, tint = Color(0xFF0A1020), modifier = Modifier.size(13.dp))
            }
        }
        PopupMenu(
            expanded = state.playMenuOpen,
            onDismiss = { model.closePlayMenu() },
            alignment = Alignment.TopEnd,
            offset = IntOffset(0, -226),
            width = 246.dp,
        ) {
            MenuItem("离线启动", { model.launchOffline() }, icon = Icons.Outlined.PlayCircle)
            MenuItem("打开游戏目录", { model.openGameFolder() }, icon = Icons.Outlined.Folder)
            MenuItem("复制启动命令", { model.copyLaunchCommand() }, icon = Icons.Outlined.ContentCopy)
            MenuDivider()
            MenuItem(
                "再开一个",
                { model.launchAnother() },
                icon = Icons.Outlined.PlayCircle,
                trailing = { Chip("需复制实例", Tone.DIM) },
            )
            MenuDivider()
            MenuItem("重新校验文件", { model.reverify() }, icon = Icons.Outlined.Refresh)
        }
    }
}

// ---------------------------------------------------------------------------
// 下载托盘
// ---------------------------------------------------------------------------

@Composable
fun DownloadPill(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    val running = state.tasks.count { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
    val p = state.tasks.mapNotNull { it.progress }.average().takeIf { !it.isNaN() }?.toFloat() ?: 0f
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(C.elev)
            .border(1.dp, C.strokeStrong, RoundedCornerShape(12.dp))
            .shadow(18.dp, RoundedCornerShape(12.dp))
            .clickable { model.setTrayOpen(true) }
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(Icons.Outlined.Download, null, tint = C.acc, modifier = Modifier.size(15.dp))
        Column {
            Text("$running 项任务进行中", color = C.tx1, fontSize = T.s115, fontWeight = FontWeight.SemiBold)
            Text("${(p * 100).toInt()}% · 展开查看", color = C.tx3, fontSize = T.s10)
        }
        Icon(Icons.Outlined.ExpandLess, null, tint = C.tx3, modifier = Modifier.size(13.dp))
    }
}

@Composable
fun DownloadTray(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    Column(
        modifier
            .width(390.dp)
            .shadow(26.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(C.elev)
            .border(1.dp, C.strokeStrong, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        val active = state.tasks.count { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("下载任务", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.Bold)
            Chip("${state.tasks.size}", Tone.DIM)
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.Outlined.ExpandMore, "收起", { model.setTrayOpen(false) }, size = 24.dp, iconSize = 13.dp)
        }
        Spacer(Modifier.height(7.dp))
        state.tasks.take(5).forEach { task ->
            TaskRow(task, model)
        }
        Divider(Modifier.padding(vertical = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (active > 0) TextAction("全部取消", { model.cancelOperation() }, tint = C.err)
            else TextAction("清除记录", { model.clearTasks() }, tint = C.tx3)
            Spacer(Modifier.weight(1f))
            TextAction("查看日志", { model.setConsoleExpanded(true) }, icon = Icons.Outlined.Terminal)
        }
    }
}

@Composable
private fun TaskRow(task: UiTask, model: LauncherModel) {
    Row(
        Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(C.inset),
            contentAlignment = Alignment.Center,
        ) {
            when (task.status) {
                TaskStatus.DONE -> Icon(Icons.Outlined.Check, null, tint = C.ok, modifier = Modifier.size(15.dp))
                TaskStatus.FAILED -> Icon(Icons.Outlined.Close, null, tint = C.err, modifier = Modifier.size(15.dp))
                TaskStatus.CANCELED -> Icon(Icons.Outlined.Close, null, tint = C.tx4, modifier = Modifier.size(15.dp))
                else -> Icon(Icons.Outlined.Download, null, tint = C.acc, modifier = Modifier.size(15.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(task.title, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                task.subtitle,
                color = when (task.status) {
                    TaskStatus.FAILED -> C.err
                    TaskStatus.DONE -> C.ok
                    else -> C.tx3
                },
                fontSize = T.s10,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (task.status == TaskStatus.RUNNING || task.status == TaskStatus.VERIFYING) {
                if (task.progress != null) ProgressBar(task.progress, height = 3.dp) else ProgressBar(0f, height = 3.dp)
            }
        }
        when (task.status) {
            TaskStatus.DONE -> Chip("完成", Tone.OK)
            TaskStatus.FAILED -> Chip("失败", Tone.ERR)
            TaskStatus.CANCELED -> Chip("已取消", Tone.DIM)
            TaskStatus.VERIFYING -> Chip("校验", Tone.ACC)
            else -> {
                if (task.progress != null) {
                    Text("${(task.progress * 100).toInt()}%", color = C.tx3, fontSize = T.s10, fontFamily = FontFamily.Monospace)
                } else {
                    Icon(Icons.Outlined.Download, null, tint = C.acc.copy(alpha = .6f), modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 控制台抽屉
// ---------------------------------------------------------------------------

@Composable
fun ConsoleDrawer(state: State, model: LauncherModel) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.stroke))
    if (!state.consoleExpanded) {
        val last = state.lines.lastOrNull()
        Row(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(C.panel)
                .clickable { model.setConsoleExpanded(true) }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Terminal, null, tint = C.tx3, modifier = Modifier.size(13.dp))
            Text("控制台", color = C.tx3, fontSize = T.s11, fontWeight = FontWeight.Medium)
            if (last != null) {
                Text(
                    last.text,
                    color = if (last.level == "ERROR") C.err else C.tx4,
                    fontSize = T.s11,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Text("${state.lines.size} 行", color = C.tx4, fontSize = T.s10, fontFamily = FontFamily.Monospace)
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
        if (state.consoleAutoScroll && filtered.isNotEmpty()) {
            listState.scrollToItem(filtered.lastIndex)
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .height(224.dp)
            .background(C.inset),
    ) {
        Row(
            Modifier.fillMaxWidth().height(42.dp).background(C.panel).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Terminal, null, tint = C.acc, modifier = Modifier.size(14.dp))
            Text("控制台", color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            ConsoleTabButton("stdout", tabLines.count { it.stream == ConsoleTab.STDOUT }, state.consoleTab == ConsoleTab.STDOUT) {
                model.setConsoleTab(ConsoleTab.STDOUT)
            }
            ConsoleTabButton("stderr", tabLines.count { it.stream == ConsoleTab.STDERR }, state.consoleTab == ConsoleTab.STDERR) {
                model.setConsoleTab(ConsoleTab.STDERR)
            }
            Spacer(Modifier.weight(1f))
            LogLevel.entries.forEach { level ->
                val on = state.consoleLevel == level
                Text(
                    level.label,
                    color = if (on) C.accSoft else C.tx4,
                    fontSize = T.s10,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (on) C.accBg else Color.Transparent)
                        .clickable { model.setConsoleLevel(level) }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("跟随", color = C.tx4, fontSize = T.s10)
                androidx.compose.material3.Switch(
                    checked = state.consoleAutoScroll,
                    onCheckedChange = { model.setConsoleAutoScroll(it) },
                    modifier = Modifier.height(20.dp).width(32.dp),
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFFC9D6FF),
                        checkedTrackColor = C.acc.copy(alpha = .55f),
                        uncheckedThumbColor = C.tx3,
                        uncheckedTrackColor = C.strokeStrong,
                    ),
                )
            }
            TextAction("复制", { model.copyConsole() }, icon = Icons.Outlined.ContentCopy)
            TextAction("导出", { model.exportConsole() }, icon = Icons.Outlined.ArrowDownward)
            TextAction("清空", { model.clearConsole() }, icon = Icons.Outlined.Close)
            TextAction("收起", { model.setConsoleExpanded(false) }, icon = Icons.Outlined.ExpandMore)
        }
        Box(Modifier.fillMaxSize()) {
            if (filtered.isEmpty()) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (state.lines.isEmpty()) "启动游戏后，stdout / stderr 会实时显示在这里" else "当前筛选条件下没有日志",
                        color = C.tx4,
                        fontSize = T.s11,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    state = listState,
                ) {
                    itemsIndexed(filtered) { _, line ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(line.time, color = C.tx4, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(
                                line.level,
                                color = when (line.level) {
                                    "ERROR" -> C.err
                                    "WARN" -> C.warn
                                    else -> C.tx4
                                },
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.width(34.dp),
                            )
                            Text(
                                line.text,
                                color = if (line.level == "ERROR") Color(0xFFFF9B93) else C.tx2,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }
                VerticalScrollbar(
                    adapter = rememberScrollbarAdapter(listState),
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
                    style = androidx.compose.foundation.ScrollbarStyle(
                        minimalHeight = 24.dp,
                        thickness = 5.dp,
                        shape = RoundedCornerShape(3.dp),
                        hoverDurationMillis = 250,
                        unhoverColor = C.strokeStrong.copy(alpha = .6f),
                        hoverColor = C.acc.copy(alpha = .55f),
                    ),
                )
            }
        }
    }
}

@Composable
private fun ConsoleTabButton(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) C.accBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = if (selected) C.accSoft else C.tx3, fontSize = T.s10, fontFamily = FontFamily.Monospace)
        Text("$count", color = C.tx4, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
    }
}
