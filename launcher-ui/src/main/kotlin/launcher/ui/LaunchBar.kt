package launcher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.graphicsLayer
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
import launcher.ui.design.StatusDot
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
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
    Row(
        Modifier
            .fillMaxWidth()
            .height(84.dp)
            .shadow(34.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(alpha = .5f))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF111B32), Color(0xFF0A101F)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = .075f), RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InstanceChip(state, model, compact)
        if (!compact) {
            Box(Modifier.width(1.dp).height(38.dp).background(Color.White.copy(alpha = .07f)))
            DockStatus(state, Modifier.weight(1f))
        } else {
            CompactDockStatus(state, Modifier.weight(1f))
        }
        if (state.tasks.isNotEmpty()) {
            DownloadChip(state, model, compact)
        }
        ConsoleChip(state, model, compact)
        PlayArea(state, model)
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
                .height(62.dp)
                .widthIn(min = if (compact) 220.dp else 290.dp, max = if (compact) 290.dp else 380.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(if (state.instanceMenuOpen) C.accBg else if (hovered) C.elev.copy(alpha = .7f) else Color.Transparent)
                .border(
                    1.dp,
                    if (state.instanceMenuOpen) C.acc.copy(alpha = .28f) else if (hovered) Color.White.copy(alpha = .08f) else Color.Transparent,
                    RoundedCornerShape(17.dp),
                )
                .clickable(interactionSource = interaction, indication = null) {
                    if (inst == null) model.openWizard() else model.toggleInstanceMenu()
                }
                .padding(start = 6.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (inst != null) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = .04f))
                        .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    BlockIcon(inst.icon, 40.dp, radius = 10.dp)
                }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            inst.name,
                            color = C.tx1,
                            fontSize = T.s13,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.running?.instanceId == inst.id) {
                            StatusDot(C.ok, glow = true)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(inst.versionId, color = C.accSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                        Text("·", color = C.tx4, fontSize = 9.sp)
                        Text(inst.loaderLabel, color = C.tx3, fontSize = 10.sp)
                        if (!compact) {
                            Text("·", color = C.tx4, fontSize = 9.sp)
                            Text(
                                if (state.installed) "文件就绪" else "待下载",
                                color = if (state.installed) C.ok.copy(alpha = .85f) else C.warn,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(13.dp))
            } else {
                Box(
                    Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(C.accBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Add, null, tint = C.accSoft, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("创建或选择实例", color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium)
                    Text("开启第一段旅程", color = C.tx4, fontSize = 9.5.sp)
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(13.dp))
            }
        }
        PopupMenu(
            expanded = state.instanceMenuOpen,
            onDismiss = { model.closeInstanceMenu() },
            alignment = Alignment.BottomStart,
            offset = IntOffset(0, -10),
            width = 344.dp,
        ) {
            MenuHeader("切换实例")
            state.instances.forEach { i ->
                val on = i.id == state.selectedId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (on) C.accBg else Color.Transparent)
                        .clickable {
                            model.selectInstance(i.id)
                            model.closeInstanceMenu()
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BlockIcon(i.icon, 32.dp, radius = 9.dp)
                    Column(Modifier.weight(1f)) {
                        Text(i.name, color = C.tx1, fontSize = T.s125, lineHeight = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Spacer(Modifier.height(1.dp))
                        Text("${i.versionId} · ${i.loaderLabel}", color = C.tx3, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1)
                    }
                    if (on) Icon(Icons.Filled.Check, null, tint = C.accSoft, modifier = Modifier.size(14.dp))
                }
            }
            MenuDivider()
            MenuItem("新建实例", { model.closeInstanceMenu(); model.openWizard() }, icon = Icons.Outlined.Add)
            MenuItem("管理全部实例", { model.closeInstanceMenu(); model.openPage(Page.INSTANCES) }, icon = Icons.Outlined.Folder)
        }
    }
}

@Composable
private fun CompactDockStatus(state: State, modifier: Modifier = Modifier) {
    val (title, _, color) = dockStatusOf(state)
    Row(
        modifier.padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusDot(color)
        Text(title, color = color.copy(alpha = .92f), fontSize = T.s11, fontWeight = FontWeight.Medium, maxLines = 1)
        if (state.launchState == LaunchState.S2_DOWNLOADING) {
            Text(
                "${((state.busy?.percent ?: 0f) * 100).toInt()}%",
                color = C.cyan.copy(alpha = .8f),
                fontSize = T.s10,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

private fun dockStatusOf(state: State): Triple<String, String, Color> =
    when (state.launchState) {
        LaunchState.S6_RUNNING -> Triple("游戏运行中", "实时日志与控制台已就绪", C.ok)
        LaunchState.S2_DOWNLOADING -> Triple(
            "正在准备文件",
            state.progress?.let { "${it.finished}/${it.total} · ${(state.busy?.percent ?: 0f).let { p -> (p * 100).toInt() }}%" } ?: "连接 Mojang 资源站",
            C.cyan,
        )
        LaunchState.S3_VERIFYING -> Triple("正在校验文件", "逐文件比对 SHA-1", C.cyan)
        LaunchState.S4_MISSING_JAVA -> Triple("缺少 Java 运行时", "启动时将自动下载 Temurin", C.warn)
        LaunchState.S7_CRASHED -> Triple("上次异常退出", "查看日志或重试启动", C.err)
        LaunchState.S0_NO_ACCOUNT -> Triple("尚未登录", "添加离线账号即可开始", C.warn)
        LaunchState.S1_NO_INSTANCE -> Triple("等待一个世界", "创建实例后即可启动", C.tx3)
        else -> Triple(
            "准备就绪",
            buildString {
                append("Java ${state.javaInstall?.major ?: state.requiredJava ?: "—"}")
                state.selected?.let { append("  ·  ${it.loaderLabel}") }
                append("  ·  ${state.installedMods.size} 个模组")
            },
            C.ok,
        )
    }

@Composable
private fun DockStatus(state: State, modifier: Modifier = Modifier) {
    val (title, sub, color) = dockStatusOf(state)
    Row(modifier.padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        SignalBars(color, active = state.launchState == LaunchState.S6_RUNNING || state.launchState == LaunchState.S2_DOWNLOADING)
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = color.copy(alpha = .95f), fontSize = T.s10, fontWeight = FontWeight.SemiBold, letterSpacing = .3.sp)
                Text("·", color = C.tx4, fontSize = 9.sp)
                Text(
                    when (state.launchState) {
                        LaunchState.S5_READY -> "READY"
                        LaunchState.S6_RUNNING -> "LIVE"
                        else -> "SYSTEM"
                    },
                    color = C.tx4,
                    fontSize = 8.sp,
                    letterSpacing = 1.2.sp,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(sub, color = C.tx4, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SignalBars(color: Color, active: Boolean) {
    if (!active) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
            listOf(.45f, .95f, .65f).forEach { base ->
                Box(
                    Modifier
                        .width(3.dp)
                        .height((6 + 14 * base * .5f).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color.copy(alpha = .35f)),
                )
            }
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "signal")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "signalT",
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
        listOf(.45f, .95f, .65f).forEachIndexed { i, base ->
            val f = base * (.55f + .45f * if (i % 2 == 0) t else 1f - t)
            Box(
                Modifier
                    .width(3.dp)
                    .height((6 + 14 * f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color.copy(alpha = .85f)),
            )
        }
    }
}

@Composable
private fun DownloadChip(state: State, model: LauncherModel, compact: Boolean) {
    val p = state.tasks.count { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
    val progress = state.tasks.mapNotNull { it.progress }.average().takeIf { !it.isNaN() }?.toFloat()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hovered) C.elev else C.panelSoft.copy(alpha = .62f))
            .border(1.dp, C.strokeInput, RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null) { model.setTrayOpen(true) }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Outlined.Download, null, tint = C.acc, modifier = Modifier.size(15.dp))
        if (!compact) {
            Text(if (p > 0) "$p 项任务" else "任务", color = C.tx2, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
        if (progress != null) {
            Box(Modifier.width(38.dp)) { ProgressBar(progress, height = 3.dp) }
        }
    }
}

@Composable
private fun ConsoleChip(state: State, model: LauncherModel, compact: Boolean) {
    val count = state.lines.size
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (state.consoleExpanded) C.accBg else if (hovered) C.elev else C.panelSoft.copy(alpha = .62f))
            .border(1.dp, if (state.consoleExpanded) C.acc.copy(alpha = .3f) else C.strokeInput, RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null) { model.toggleConsole() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Terminal, null, tint = if (state.consoleExpanded) C.accSoft else C.tx3, modifier = Modifier.size(15.dp))
        if (!compact) {
            Text("控制台", color = if (state.consoleExpanded) C.accSoft else C.tx3, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
        if (count > 0) {
            Text("$count", color = C.tx4, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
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
                Modifier.width(198.dp),
                BtnKind.PRIMARY,
                50.dp,
                icon = if (ls == LaunchState.S2_DOWNLOADING) Icons.Outlined.Download else Icons.Outlined.Check,
                progress = p,
            )
            IconBtn(
                Icons.Outlined.Close,
                "取消",
                { model.cancelOperation() },
                bordered = true,
                tint = C.err,
                size = 42.dp,
                iconSize = 16.dp,
            )
        } else {
            when (ls) {
                LaunchState.S0_NO_ACCOUNT -> Btn(
                    "登录并游玩",
                    { model.openAddAccount() },
                    Modifier.width(198.dp),
                    BtnKind.PRIMARY,
                    50.dp,
                    icon = Icons.Outlined.Person,
                )
                LaunchState.S1_NO_INSTANCE -> Btn(
                    "开始游戏",
                    { model.launch() },
                    Modifier.width(198.dp),
                    BtnKind.PRIMARY,
                    50.dp,
                    icon = Icons.Filled.PlayArrow,
                )
                LaunchState.S4_MISSING_JAVA -> Btn(
                    "下载 Java ${state.requiredJava ?: "?"} 并启动",
                    { model.launch() },
                    Modifier.width(198.dp),
                    BtnKind.PRIMARY,
                    50.dp,
                    icon = Icons.Outlined.Memory,
                )
                LaunchState.S6_RUNNING -> RunningButton(state, Modifier.width(198.dp))
                LaunchState.S7_CRASHED -> Btn(
                    "重试启动",
                    { model.retryLaunch() },
                    Modifier.width(198.dp),
                    BtnKind.DANGER,
                    50.dp,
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
        size = 46.dp,
        iconSize = 18.dp,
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
        50.dp,
        icon = Icons.Filled.PlayArrow,
    )
}

@Composable
private fun ReadyPlayButton(state: State, model: LauncherModel) {
    val shape = RoundedCornerShape(15.dp)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        if (hovered) 1.015f else 1f,
        animationSpec = spring(dampingRatio = .72f, stiffness = 480f),
        label = "playScale",
    )
    Box(Modifier.width(206.dp).height(50.dp)) {
        Row(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(shape)
                .background(Brush.linearGradient(if (hovered) listOf(Color(0xFFA4B7FF), Color(0xFF4A66FF)) else listOf(C.gradStart, C.gradEnd)))
                .border(1.dp, Color.White.copy(alpha = .2f), shape)
                .shadow(24.dp, shape, ambientColor = C.accStrong.copy(alpha = .55f), spotColor = C.accStrong.copy(alpha = .55f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(interactionSource = interaction, indication = null) { model.launch() }
                    .padding(start = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = .18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text("启动游戏", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, letterSpacing = .2.sp)
                    Text("LAUNCH", color = Color.White.copy(alpha = .6f), fontSize = 7.5.sp, letterSpacing = 1.4.sp)
                }
            }
            Box(Modifier.width(1.dp).height(22.dp).background(Color.White.copy(alpha = .16f)))
            Box(
                Modifier
                    .width(34.dp)
                    .fillMaxHeight()
                    .clickable { model.togglePlayMenu() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.ExpandMore, null, tint = Color.White.copy(alpha = .9f), modifier = Modifier.size(14.dp))
            }
        }
        PopupMenu(
            expanded = state.playMenuOpen,
            onDismiss = { model.closePlayMenu() },
            alignment = Alignment.TopEnd,
            offset = IntOffset(0, -252),
            width = 252.dp,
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
    if (!state.consoleExpanded) {
        val last = state.lines.lastOrNull()
        Row(
            Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(C.panel.copy(alpha = .48f))
                .border(1.dp, Color.White.copy(alpha = .055f), RoundedCornerShape(12.dp))
                .clickable { model.setConsoleExpanded(true) }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Terminal, null, tint = C.accSoft.copy(alpha = .75f), modifier = Modifier.size(13.dp))
            Text("控制台", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            if (last != null) {
                Text(
                    last.text,
                    color = if (last.level == "ERROR") C.err else C.tx4,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text("启动游戏后，stdout / stderr 会实时显示在这里", color = C.tx4, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1)
            }
            Text("${state.lines.size} 行", color = C.tx4, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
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
            .clip(RoundedCornerShape(16.dp))
            .background(C.inset)
            .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(16.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().height(42.dp).background(C.panel.copy(alpha = .8f)).padding(horizontal = 12.dp),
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
                ToggleSwitch(
                    checked = state.consoleAutoScroll,
                    onCheckedChange = { model.setConsoleAutoScroll(it) },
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
