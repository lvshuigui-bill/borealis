package launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import launcher.ui.design.SearchField
import launcher.ui.design.StatusDot
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.fmtElapsed
import launcher.ui.design.fmtElapsedLong
import launcher.ui.design.fmtPlayTime
import launcher.ui.model.*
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
fun LaunchDock(state: State, model: LauncherModel, compact: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(D.dock)
            .background(C.surface)
            .border(width = 1.dp, color = C.line)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DockInstance(state, model)
        if (!compact) {
            Text(
                dockStatus(state),
                color = C.tx2,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        if (state.tasks.isNotEmpty()) DownloadChip(state, model)
        DockConsoleButton(state, model)
        DockLaunchButton(state, model)
    }
}

private fun dockStatus(state: State): String = when (state.launchState) {
    LaunchState.S6_RUNNING -> "运行中 · " + fmtElapsedLong(state.running?.startedAt) + " · 日志实时更新"
    LaunchState.S2_DOWNLOADING -> (state.busy?.label ?: "正在下载") + (state.busy?.percent?.let { " · " + (it * 100).toInt() + "%" } ?: "")
    LaunchState.S3_VERIFYING -> "正在校验文件 · 逐文件比对 SHA-1"
    LaunchState.S4_MISSING_JAVA -> "缺少 Java 运行时 · 启动时自动下载 Temurin"
    LaunchState.S7_CRASHED -> "上次异常退出 · 查看日志或重试"
    LaunchState.S0_NO_ACCOUNT -> "尚未登录 · 添加离线账号即可开始"
    LaunchState.S1_NO_INSTANCE -> "等待一个世界 · 创建实例后即可启动"
    else -> "已就绪 · 点击右侧启动"
}

@Composable
private fun DockInstance(state: State, model: LauncherModel) {
    val inst = state.selected
    Box {
        Row(
            Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(D.r10))
                .background(if (state.instanceMenuOpen) C.blue50 else Color.Transparent)
                .pointerInput(inst?.id) {
                    detectTapGestures { if (inst == null) model.openWizard() else model.toggleInstanceMenu() }
                }
                .padding(start = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (inst != null) {
                BlockIcon(inst.icon, 30.dp, radius = 8.dp)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(inst.name, color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val running = state.running?.instanceId == inst.id
                        if (running) Chip("运行中", Tone.OK, dot = true, height = 18.dp, fontSize = 10f)
                        else if (state.launchState == LaunchState.S5_READY) Chip("当前", Tone.BLUE, height = 18.dp, fontSize = 10f)
                    }
                    Text(
                        inst.versionId + " · " + inst.loaderLabel + (state.javaInstall?.let { " · Java " + it.major } ?: ""),
                        color = C.tx3,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                    )
                }
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx4, modifier = Modifier.size(13.dp))
            } else {
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(D.r8)).background(C.blue50), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, null, tint = C.blue, modifier = Modifier.size(16.dp))
                }
                Column {
                    Text("创建或选择实例", color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    Text("开始第一段旅程", color = C.tx3, fontSize = 10.5.sp)
                }
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx4, modifier = Modifier.size(13.dp))
            }
        }
        PopupMenu(
            expanded = state.instanceMenuOpen,
            onDismiss = { model.closeInstanceMenu() },
            alignment = Alignment.BottomStart,
            offset = IntOffset(0, -8),
            width = 330.dp,
        ) {
            state.instances.forEach { i ->
                val on = i.id == state.selectedId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(D.r8))
                        .background(if (on) C.blue50 else Color.Transparent)
                        .pointerInput(i.id) { detectTapGestures { model.selectInstance(i.id); model.closeInstanceMenu() } }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    BlockIcon(i.icon, 28.dp, radius = 7.dp)
                    Column(Modifier.weight(1f)) {
                        Text(i.name, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(i.versionId + " · " + i.loaderLabel, color = C.tx3, fontSize = 10.sp, maxLines = 1)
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

@Composable
private fun DockConsoleButton(state: State, model: LauncherModel) {
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(if (state.consoleExpanded) C.surface3 else Color.Transparent)
            .pointerInput(Unit) { detectTapGestures { model.toggleConsole() } }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Terminal, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        Text("日志", color = C.tx2, fontSize = 12.sp)
        if (state.running != null) {
            Chip("实时", Tone.BLUE, height = 18.dp, fontSize = 10f)
        } else if (state.lines.isNotEmpty()) {
            Chip(state.lines.size.toString(), Tone.GRAY, height = 18.dp, fontSize = 10f)
        }
    }
}

@Composable
private fun DownloadChip(state: State, model: LauncherModel) {
    val running = state.tasks.count { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
    val p = state.tasks.mapNotNull { it.progress }.average().takeIf { !it.isNaN() }?.toFloat() ?: 0f
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(C.surface3)
            .pointerInput(Unit) { detectTapGestures { model.setTrayOpen(true) } }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Outlined.Download, null, tint = C.blue, modifier = Modifier.size(13.dp))
        Text(running.toString() + " 项", color = C.tx2, fontSize = 11.sp)
        ProgressBar(p, Modifier.width(46.dp), height = 3.dp)
    }
}

@Composable
private fun DockLaunchButton(state: State, model: LauncherModel) {
    Box {
        when (state.launchState) {
            LaunchState.S6_RUNNING -> RunningLaunchButton(state, model)
            LaunchState.S2_DOWNLOADING, LaunchState.S3_VERIFYING -> Btn(
                "下载中 " + ((state.busy?.percent ?: 0f) * 100).toInt().toString() + "%",
                { model.setTrayOpen(true) },
                kind = BtnKind.PROGRESS,
                height = 44.dp,
                fontSize = 13.5f,
                icon = Icons.Outlined.Download,
                progress = state.busy?.percent,
            )
            LaunchState.S4_MISSING_JAVA -> Btn(
                "下载 Java 并启动",
                { model.launch() },
                kind = BtnKind.PRIMARY,
                height = 44.dp,
                fontSize = 13.5f,
                icon = Icons.Outlined.Memory,
            )
            LaunchState.S7_CRASHED -> Btn(
                "重新启动",
                { model.retryLaunch() },
                kind = BtnKind.DANGER_SOFT,
                height = 44.dp,
                fontSize = 13.5f,
                icon = Icons.Outlined.Refresh,
            )
            LaunchState.S0_NO_ACCOUNT -> Btn(
                "登录并游玩",
                { model.openAddAccount() },
                kind = BtnKind.PRIMARY,
                height = 44.dp,
                fontSize = 13.5f,
                icon = Icons.Outlined.Person,
            )
            LaunchState.S1_NO_INSTANCE -> Btn(
                "创建实例",
                { model.openWizard() },
                kind = BtnKind.PRIMARY,
                height = 44.dp,
                fontSize = 13.5f,
                icon = Icons.Outlined.Add,
            )
            else -> ReadyLaunchButton(model)
        }
        PlayMenu(state, model)
    }
}

@Composable
private fun ReadyLaunchButton(model: LauncherModel) {
    val shape = RoundedCornerShape(D.r11)
    Row(
        Modifier
            .width(176.dp)
            .height(44.dp)
            .clip(shape)
            .background(C.blue)
            .shadow(6.dp, shape, ambientColor = Color(0x382F6BFF), spotColor = Color(0x382F6BFF)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(Unit) { detectTapGestures { model.launch() } },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("启动游戏", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = .3f)))
        Box(
            Modifier.width(30.dp).fillMaxHeight().pointerInput(Unit) { detectTapGestures { model.togglePlayMenu() } },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.ExpandMore, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun RunningLaunchButton(state: State, model: LauncherModel) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.running?.startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }
    val elapsed = ((now - (state.running?.startedAt ?: now)) / 1000).coerceAtLeast(0)
    val shape = RoundedCornerShape(D.r11)
    Row(
        Modifier
            .width(190.dp)
            .height(44.dp)
            .clip(shape)
            .background(C.dark)
            .shadow(4.dp, shape, ambientColor = C.shadowPop, spotColor = C.shadowPop),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(Unit) { detectTapGestures { model.stopGame() } },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Stop, null, tint = Color.White, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(7.dp))
            Text("停止游戏", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(7.dp))
            Text("%02d:%02d".format(elapsed / 60, elapsed % 60), color = Color.White.copy(alpha = .55f), fontSize = 11.sp)
        }
        Box(Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = .16f)))
        Box(
            Modifier.width(30.dp).fillMaxHeight().pointerInput(Unit) { detectTapGestures { model.togglePlayMenu() } },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.ExpandMore, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun PlayMenu(state: State, model: LauncherModel) {
    PopupMenu(
        expanded = state.playMenuOpen,
        onDismiss = { model.closePlayMenu() },
        alignment = Alignment.BottomEnd,
        offset = IntOffset(0, -8),
        width = 230.dp,
    ) {
        MenuItem("离线启动", { model.closePlayMenu(); model.launchOffline() }, icon = Icons.Outlined.PlayCircle)
        MenuItem("打开游戏目录", { model.closePlayMenu(); model.openGameFolder() }, icon = Icons.Outlined.Folder)
        MenuItem("复制启动命令", { model.closePlayMenu(); model.copyLaunchCommand() }, icon = Icons.Outlined.ContentCopy)
        MenuDivider()
        MenuItem("重新校验文件", { model.closePlayMenu(); model.reverify() }, icon = Icons.Outlined.Refresh)
    }
}

// ---------------------------------------------------------------------------
// 下载托盘
// ---------------------------------------------------------------------------

@Composable
fun DownloadTray(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    Column(
        modifier
            .width(380.dp)
            .shadow(24.dp, RoundedCornerShape(D.r14), ambientColor = C.shadowPop, spotColor = C.shadowPop)
            .clip(RoundedCornerShape(D.r14))
            .background(C.surface)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("下载任务", color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
    Row(
        Modifier.fillMaxWidth().height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(Modifier.size(28.dp).clip(RoundedCornerShape(D.r8)).background(C.surface3), contentAlignment = Alignment.Center) {
            when (task.status) {
                TaskStatus.DONE -> Icon(Icons.Outlined.Check, null, tint = C.ok, modifier = Modifier.size(14.dp))
                TaskStatus.FAILED -> Icon(Icons.Outlined.Close, null, tint = C.err, modifier = Modifier.size(14.dp))
                TaskStatus.CANCELED -> Icon(Icons.Outlined.Close, null, tint = C.tx4, modifier = Modifier.size(14.dp))
                else -> Icon(Icons.Outlined.Download, null, tint = C.blue, modifier = Modifier.size(14.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(task.title, color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (task.progress != null && (task.status == TaskStatus.RUNNING || task.status == TaskStatus.VERIFYING)) {
                ProgressBar(task.progress, height = 3.dp)
            } else {
                Text(task.subtitle, color = C.tx3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(
            if (task.progress != null) (task.progress * 100).toInt().toString() + "%" else task.status.name,
            color = C.tx3,
            fontSize = 10.sp,
        )
    }
}

// ---------------------------------------------------------------------------
// 控制台面板
// ---------------------------------------------------------------------------

@Composable
fun ConsolePanel(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val tabLines = state.lines.filter { it.stream == state.consoleTab }
    val filtered = tabLines
        .filter { state.consoleLevel.matches(it) }
        .filter { query.isBlank() || it.text.contains(query, true) }
    LaunchedEffect(filtered.size, state.consoleAutoScroll, state.consoleTab, state.consoleLevel, query) {
        if (state.consoleAutoScroll && filtered.isNotEmpty()) listState.scrollToItem(filtered.lastIndex)
    }
    Column(
        modifier
            .fillMaxWidth()
            .height(248.dp)
            .shadow(18.dp, RoundedCornerShape(topStart = D.r14, topEnd = D.r14), ambientColor = C.shadowPop, spotColor = C.shadowPop)
            .clip(RoundedCornerShape(topStart = D.r14, topEnd = D.r14))
            .background(C.surface2),
    ) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).background(C.surface).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Terminal, null, tint = C.tx3, modifier = Modifier.size(15.dp))
            Text("控制台", color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(state.selected?.name ?: "—", color = C.tx3, fontSize = 11.sp, maxLines = 1)
            if (state.running != null) Chip("运行中", Tone.OK, dot = true, height = 18.dp, fontSize = 9.5f)
            else Chip("已停止", Tone.GRAY, height = 18.dp, fontSize = 9.5f)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ConsoleTabChip("stdout", state.consoleTab == ConsoleTab.STDOUT) { model.setConsoleTab(ConsoleTab.STDOUT) }
                ConsoleTabChip("stderr", state.consoleTab == ConsoleTab.STDERR) { model.setConsoleTab(ConsoleTab.STDERR) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                LogLevel.entries.forEach { level ->
                    val on = state.consoleLevel == level
                    Text(
                        level.label,
                        color = if (on) C.blue700 else C.tx4,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (on) C.blue50 else Color.Transparent)
                            .pointerInput(level) { detectTapGestures { model.setConsoleLevel(level) } }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
            Box(Modifier.width(150.dp)) {
                SearchField(query, { query = it }, "过滤日志", height = 26.dp, fontSize = 11f)
            }
            IconBtn(Icons.Outlined.ContentCopy, "复制", { model.copyConsole() }, size = 26.dp, iconSize = 13.dp)
            IconBtn(Icons.Outlined.ArrowDownward, "导出", { model.exportConsole() }, size = 26.dp, iconSize = 13.dp)
            IconBtn(Icons.Outlined.ExpandMore, "收起", { model.setConsoleExpanded(false) }, size = 26.dp, iconSize = 13.dp)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (state.lines.isEmpty()) "启动游戏后，stdout / stderr 会实时显示在这里" else "当前筛选条件下没有日志",
                        color = C.tx4,
                        fontSize = 11.sp,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    state = listState,
                ) {
                    itemsIndexed(filtered) { _, line ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(
                                line.time,
                                color = C.tx4,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                modifier = Modifier.widthIn(min = 48.dp),
                            )
                            Text(
                                line.level,
                                color = when (line.level) {
                                    "ERROR" -> C.err
                                    "WARN" -> C.warn
                                    "INFO" -> C.blue700
                                    else -> C.tx4
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                modifier = Modifier.width(40.dp),
                            )
                            Text(
                                line.text,
                                color = if (line.level == "ERROR") C.err else C.tx2,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().height(34.dp).background(C.surface).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                if (state.running != null) "运行中 · " + fmtElapsedLong(state.running?.startedAt) else "已停止",
                color = C.tx3,
                fontSize = 10.5.sp,
            )
            state.running?.pid?.let { Text("PID " + it, color = C.tx3, fontSize = 10.5.sp) }
            Text(filtered.size.toString() + " 行", color = C.tx3, fontSize = 10.5.sp)
            Spacer(Modifier.weight(1f))
            Text("自动滚动", color = C.tx3, fontSize = 10.5.sp)
            ToggleSwitch(state.consoleAutoScroll, { model.setConsoleAutoScroll(it) })
            StatusDot(if (state.running != null) C.ok else C.tx4, size = 5.dp)
            Text(if (state.running != null) "实时" else "静态", color = if (state.running != null) C.ok else C.tx3, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun ConsoleTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) C.blue700 else C.tx3,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) C.blue50 else Color.Transparent)
            .pointerInput(label) { detectTapGestures { onClick() } }
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

fun playTimeLabel(seconds: Long): String = fmtPlayTime(seconds)

fun elapsedLabel(startedAt: Long?): String = fmtElapsed(startedAt)
