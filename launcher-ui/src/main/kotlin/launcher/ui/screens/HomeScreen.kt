package launcher.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.ProgressBar
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.model.Instance
import launcher.ui.model.LaunchState
import launcher.ui.model.Page
import launcher.ui.model.State
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(state: State, model: LauncherModel) {
    val inst = state.selected
    Box(Modifier.fillMaxSize()) {
        if (inst == null) {
            EmptyHome(state, model)
            return@Box
        }
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
            val wide = maxWidth >= 860.dp
            val compact = maxHeight < 560.dp
            Column(Modifier.fillMaxSize()) {
                HomeGreeting(state, compact)
                Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    HeroCard(inst, state, model, Modifier.weight(1f).fillMaxHeight(), compact)
                    if (wide) {
                        Column(
                            Modifier.width(if (compact) 276.dp else 292.dp).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
                        ) {
                            PulseCard(state, Modifier.fillMaxWidth(), compact)
                            StatsCard(inst, state, Modifier.weight(1f).fillMaxWidth(), compact)
                        }
                    }
                }
            }
        }
    }
}

private fun greeting(): Pair<String, String> {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..10 -> "早上好" to "新的一天，从一个方块开始。"
        in 11..13 -> "中午好" to "休息一下，去世界里走走。"
        in 14..17 -> "下午好" to "光线正好，适合继续建造。"
        in 18..22 -> "晚上好" to "夜深了，世界还亮着。"
        else -> "凌晨好" to "安静的时刻，适合独自冒险。"
    }
}

@Composable
private fun HomeGreeting(state: State, compact: Boolean = false) {
    val (hello, line) = greeting()
    val name = state.activeAccount?.name
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column {
            Text(
                "AURORA · ${java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd"))}",
                color = C.accSoft.copy(alpha = .72f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (name != null) "$hello，$name" else hello,
                    color = C.tx1,
                    fontSize = if (compact) 26.sp else 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-.5).sp,
                )
                Text(line, color = C.tx3, fontSize = if (compact) 11.sp else T.s12, modifier = Modifier.padding(bottom = 5.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        if (state.running != null) RunningPill(state.running?.startedAt)
    }
}

@Composable
private fun HeroCard(inst: Instance, state: State, model: LauncherModel, modifier: Modifier = Modifier, compact: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val updates = state.mods.filter { it.updateVersion != null }
    Box(
        modifier
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0D1834), Color(0xFF091023), Color(0xFF070B16))))
            .border(1.dp, if (hovered) C.acc.copy(alpha = .3f) else Color.White.copy(alpha = .075f), RoundedCornerShape(26.dp))
            .clickable(interactionSource = interaction, indication = null) { model.openInstance(inst.id) },
    ) {
        HeroArt()
        // 左侧阅读蒙层，保证长实例名与按钮始终清晰。
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xF00A1122),
                        .46f to Color(0x990A1122),
                        .78f to Color.Transparent,
                    ),
                ),
        )
        Text(
            inst.versionId,
            color = Color.White.copy(alpha = .045f),
            fontSize = if (compact) 104.sp else 128.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-8).sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 18.dp, y = 30.dp),
        )
        OrbitVisual(
            java = state.javaInstall?.major ?: state.requiredJava,
            loader = inst.loaderLabel,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = if (compact) 14.dp else 24.dp).size(if (compact) 236.dp else 286.dp),
        )
        Column(Modifier.fillMaxSize().padding(if (compact) 22.dp else 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(C.cyan))
                Text(
                    "CURRENT INSTANCE",
                    color = C.cyanSoft.copy(alpha = .72f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.2.sp,
                )
                Spacer(Modifier.width(4.dp))
                Text("当前实例", color = C.tx4, fontSize = 9.5.sp)
            }
            Spacer(Modifier.height(if (compact) 12.dp else 22.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 18.dp)) {
                Box(
                    Modifier
                        .size(if (compact) 62.dp else 76.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = .045f))
                        .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(20.dp))
                        .padding(5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BlockIcon(inst.icon, if (compact) 52.dp else 64.dp, radius = 16.dp)
                }
                Column {
                    Text(
                        inst.name,
                        color = C.tx1,
                        fontSize = if (compact) 32.sp else 40.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(if (compact) 5.dp else 8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(inst.versionId, color = C.accSoft, fontSize = T.s12, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                        Dot()
                        Text(inst.loaderLabel, color = C.cyanSoft, fontSize = T.s12, fontWeight = FontWeight.Medium)
                        Dot()
                        Chip(if (state.installed) "文件就绪" else "文件未下载", if (state.installed) Tone.OK else Tone.WARN)
                    }
                }
            }
            Spacer(Modifier.height(if (compact) 12.dp else 18.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Meta(Icons.Outlined.Storage, fmtDate(inst.lastPlayed))
                Dot()
                Meta(Icons.Outlined.Group, "${state.worldCounts[inst.id] ?: 0} 个世界")
                Dot()
                Meta(Icons.Outlined.Layers, "${state.installedMods.size} 个模组")
                Dot()
                Meta(Icons.Outlined.Memory, fmtBytes(state.instanceSizes[inst.id] ?: 0L))
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroPrimary(state, model, compact)
                    Btn(
                        "实例详情",
                        { model.openInstance(inst.id) },
                        kind = BtnKind.SECONDARY,
                        height = if (compact) 40.dp else 44.dp,
                        icon = Icons.Outlined.Folder,
                        fontSize = 12.5f,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (updates.isNotEmpty()) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(C.warnBg)
                            .border(1.dp, C.warn.copy(alpha = .22f), RoundedCornerShape(12.dp))
                            .clickable { model.openInstance(inst.id, launcher.ui.model.DetailTab.MODS) }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = C.warn, modifier = Modifier.size(14.dp))
                        Text("${updates.size} 个模组可更新", color = C.warn, fontSize = T.s10, fontWeight = FontWeight.Medium)
                        Icon(Icons.Outlined.ChevronRight, null, tint = C.warn.copy(alpha = .7f), modifier = Modifier.size(12.dp))
                    }
                } else if (state.installedMods.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("FABRIC API", color = C.tx4, fontSize = 8.5.sp, letterSpacing = 1.4.sp)
                        Text("·", color = C.tx4, fontSize = 10.sp)
                        Text("${state.installedMods.size} MODS READY", color = C.ok.copy(alpha = .8f), fontSize = 8.5.sp, letterSpacing = 1.1.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPrimary(state: State, model: LauncherModel, compact: Boolean = false) {
    when (state.launchState) {
        LaunchState.S6_RUNNING -> Btn(
            "停止游戏",
            { model.stopGame() },
            kind = BtnKind.DANGER,
            height = if (compact) 40.dp else 44.dp,
            icon = Icons.Filled.Stop,
            fontSize = 12.5f,
        )
        LaunchState.S0_NO_ACCOUNT -> Btn(
            "登录并游玩",
            { model.openAddAccount() },
            kind = BtnKind.PRIMARY,
            height = if (compact) 40.dp else 44.dp,
            icon = Icons.Outlined.Person,
            fontSize = 12.5f,
        )
        LaunchState.S2_DOWNLOADING, LaunchState.S3_VERIFYING -> Btn(
            "准备游戏文件…",
            { model.setTrayOpen(true) },
            kind = BtnKind.PRIMARY,
            height = if (compact) 40.dp else 44.dp,
            icon = Icons.Outlined.Storage,
            fontSize = 12.5f,
        )
        LaunchState.S4_MISSING_JAVA -> Btn(
            "下载 Java ${state.requiredJava ?: ""} 并启动",
            { model.launch() },
            kind = BtnKind.PRIMARY,
            height = if (compact) 40.dp else 44.dp,
            icon = Icons.Outlined.Memory,
            fontSize = 12.5f,
        )
        LaunchState.S7_CRASHED -> Btn(
            "重试启动",
            { model.retryLaunch() },
            kind = BtnKind.DANGER,
            height = if (compact) 40.dp else 44.dp,
            icon = Icons.Filled.PlayArrow,
            fontSize = 12.5f,
        )
        else -> Btn(
            "启动游戏",
            { model.launch() },
            kind = BtnKind.PRIMARY,
            height = if (compact) 40.dp else 44.dp,
            icon = Icons.Filled.PlayArrow,
            fontSize = 12.5f,
        )
    }
}

@Composable
private fun Dot() {
    Box(Modifier.size(3.dp).clip(CircleShape).background(C.tx4.copy(alpha = .7f)))
}

@Composable
private fun Meta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null, tint = C.tx4, modifier = Modifier.size(12.dp))
        Text(text, color = C.tx3, fontSize = T.s10, maxLines = 1)
    }
}

@Composable
private fun HeroArt() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // 顶部冷光
        drawCircle(
            brush = Brush.radialGradient(
                listOf(C.acc.copy(alpha = .30f), C.acc.copy(alpha = .06f), Color.Transparent),
                center = Offset(w * .78f, h * .24f),
                radius = w * .5f,
            ),
            radius = w * .5f,
            center = Offset(w * .78f, h * .24f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(C.cyan.copy(alpha = .14f), Color.Transparent),
                center = Offset(w * .62f, h * .9f),
                radius = w * .34f,
            ),
            radius = w * .34f,
            center = Offset(w * .62f, h * .9f),
        )
        // 透视网格：地平线在 72% 高度，向下扩散。
        val horizon = h * .72f
        for (i in 0..8) {
            val t = i / 8f
            val y = horizon + (h - horizon) * t * t
            drawLine(Color.White.copy(alpha = .04f), Offset(0f, y), Offset(w, y), strokeWidth = .7f)
        }
        for (i in -7..7) {
            val xBottom = w / 2f + i * w * .11f
            drawLine(
                Color.White.copy(alpha = .035f),
                Offset(w / 2f, horizon),
                Offset(xBottom, h),
                strokeWidth = .7f,
            )
        }
        // 稀疏星点，位置固定，避免闪烁。
        val stars = listOf(
            .12f to .18f, .22f to .34f, .31f to .12f, .44f to .27f, .53f to .08f,
            .67f to .16f, .76f to .38f, .88f to .2f, .92f to .5f, .58f to .44f,
            .17f to .58f, .38f to .62f, .81f to .66f,
        )
        stars.forEachIndexed { i, (x, y) ->
            drawCircle(
                Color.White.copy(alpha = if (i % 3 == 0) .22f else .11f),
                radius = if (i % 4 == 0) 1.3f else .8f,
                center = Offset(w * x, h * y),
            )
        }
        // 左下细线，呼应“轨道”主题。
        drawArc(
            color = C.cyan.copy(alpha = .1f),
            startAngle = 188f,
            sweepAngle = 74f,
            useCenter = false,
            topLeft = Offset(w * .32f, h * .32f),
            size = Size(w * .62f, h * .72f),
            style = Stroke(width = 1f),
        )
    }
}

@Composable
private fun OrbitVisual(java: Int?, loader: String, modifier: Modifier = Modifier) {
    // 轨道保持静态：在软件渲染下，任何常驻动画都会触发整窗重绘。
    val spin = 38f
    val pulse = 1f
    Box(modifier.graphicsLayer { alpha = .98f }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(C.acc.copy(alpha = .18f * pulse), Color.Transparent),
                    center = c,
                    radius = r,
                ),
                radius = r,
                center = c,
            )
            listOf(.44f, .61f, .79f).forEachIndexed { i, f ->
                drawCircle(
                    color = Color.White.copy(alpha = .08f + i * .012f),
                    radius = r * f,
                    center = c,
                    style = Stroke(width = 1f),
                )
            }
            drawArc(
                color = C.cyan.copy(alpha = .6f),
                startAngle = spin,
                sweepAngle = 58f,
                useCenter = false,
                topLeft = Offset(c.x - r * .79f, c.y - r * .79f),
                size = Size(r * 1.58f, r * 1.58f),
                style = Stroke(width = 1.6f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
            drawArc(
                color = C.acc.copy(alpha = .55f),
                startAngle = -spin * 1.4f,
                sweepAngle = 34f,
                useCenter = false,
                topLeft = Offset(c.x - r * .61f, c.y - r * .61f),
                size = Size(r * 1.22f, r * 1.22f),
                style = Stroke(width = 1.4f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
            val a = Math.toRadians(spin.toDouble())
            drawCircle(
                color = C.cyan,
                radius = 2.6f,
                center = Offset(c.x + cos(a).toFloat() * r * .79f, c.y + sin(a).toFloat() * r * .79f),
            )
        }
        Box(
            Modifier
                .size(88.dp)
                .shadow(34.dp, CircleShape, ambientColor = C.acc.copy(alpha = .55f), spotColor = C.acc.copy(alpha = .55f))
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF1C2A4E), Color(0xFF0B1222)),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = .14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (loader == "原版") "V" else "F",
                color = C.tx1,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
        FloatChip("JAVA ${java ?: "—"}", Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = 20.dp))
        FloatChip(loader.uppercase(), Modifier.align(Alignment.BottomStart).offset(x = 4.dp, y = (-16).dp), C.cyan)
    }
}

@Composable
private fun FloatChip(text: String, modifier: Modifier = Modifier, color: Color = C.accSoft) {
    Text(
        text,
        color = color,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC080D19))
            .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
private fun PulseCard(state: State, modifier: Modifier = Modifier, compact: Boolean = false) {
    val java = state.javaInstall?.major
    val checks = listOf(
        CheckRow(Icons.Outlined.Person, "账号", state.activeAccount?.name ?: "未登录", state.activeAccount != null),
        CheckRow(Icons.Outlined.Memory, "Java", if (java != null) "Java $java" else state.requiredJava?.let { "Java $it 待安装" } ?: "未检测", java != null),
        CheckRow(Icons.Outlined.Storage, "游戏文件", if (state.installed) "SHA-1 校验通过" else "尚未下载", state.installed),
        CheckRow(Icons.Outlined.Layers, "模组", "${state.installedMods.size} 个已启用", true),
    )
    val ready = checks.count { it.ok }
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(C.panelSoft.copy(alpha = .82f))
            .border(1.dp, Color.White.copy(alpha = .065f), RoundedCornerShape(22.dp))
            .padding(if (compact) 14.dp else 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("系统脉搏", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Chip(if (ready == checks.size) "全部就绪" else "$ready / ${checks.size}", if (ready == checks.size) Tone.OK else Tone.WARN)
        }
        Spacer(Modifier.height(if (compact) 5.dp else 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            ReadinessRing(ready.toFloat() / checks.size, if (compact) 38.dp else 48.dp)
            Column {
                Text("${(ready * 100 / checks.size)}%", color = C.tx1, fontSize = if (compact) 18.sp else 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.6).sp)
                Text("启动就绪度", color = C.tx4, fontSize = 9.5.sp, letterSpacing = .4.sp)
            }
        }
        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
        checks.forEach { check ->
            Row(Modifier.fillMaxWidth().height(if (compact) 19.dp else 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(check.icon, null, tint = C.tx4, modifier = Modifier.size(13.dp))
                Text(check.label, color = C.tx3, fontSize = T.s10, modifier = Modifier.width(if (compact) 58.dp else 64.dp))
                Text(check.value, color = if (check.ok) C.tx2 else C.warn, fontSize = T.s10, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.size(5.dp).clip(CircleShape).background(if (check.ok) C.ok else C.warn))
            }
        }
    }
}

private data class CheckRow(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    val value: String,
    val ok: Boolean,
)

@Composable
private fun ReadinessRing(progress: Float, ringSize: androidx.compose.ui.unit.Dp = 48.dp) {
    Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 4.dp.toPx()
            drawArc(
                color = C.strokeInput,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(C.accStrong, C.cyan, C.accStrong)),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun StatsCard(inst: Instance, state: State, modifier: Modifier = Modifier, compact: Boolean = false) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(C.panelSoft.copy(alpha = .82f))
            .border(1.dp, Color.White.copy(alpha = .065f), RoundedCornerShape(22.dp))
            .padding(if (compact) 10.dp else 16.dp),
    ) {
        if (!compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("游玩档案", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Outlined.Description, null, tint = C.tx4, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.height(10.dp))
        } else {
            Spacer(Modifier.height(2.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            StatCell("累计时长", fmtPlaySeconds(inst.playSeconds), Modifier.weight(1f), compact)
            StatCell("世界", "${state.worldCounts[inst.id] ?: 0}", Modifier.weight(1f), compact)
        }
        Spacer(Modifier.height(if (compact) 5.dp else 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            StatCell("磁盘占用", fmtBytes(state.instanceSizes[inst.id] ?: 0L), Modifier.weight(1f), compact)
            StatCell("模组", "${state.mods.size}", Modifier.weight(1f), compact)
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = .035f))
            .border(1.dp, Color.White.copy(alpha = .045f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 7.dp),
    ) {
        Text(value, color = C.tx1, fontSize = if (compact) 15.sp else 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, color = C.tx4, fontSize = 9.sp, maxLines = 1)
    }
}

private fun fmtPlaySeconds(seconds: Long): String = when {
    seconds >= 3600 -> "%.1f h".format(seconds / 3600f)
    seconds >= 60 -> "${seconds / 60}m ${seconds % 60}s"
    seconds > 0 -> "${seconds}s"
    else -> "—"
}

@Composable
private fun RunningPill(startedAt: Long?) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }
    val sec = ((now - (startedAt ?: now)) / 1000).coerceAtLeast(0)
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(C.okBg)
            .border(1.dp, C.ok.copy(alpha = .25f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(C.ok).shadow(8.dp, CircleShape, ambientColor = C.ok, spotColor = C.ok))
        Text("游戏运行中 %02d:%02d".format(sec / 60, sec % 60), color = C.ok, fontSize = T.s10, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun EmptyHome(state: State, model: LauncherModel) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(C.acc.copy(alpha = .14f), Color.Transparent),
                    center = Offset(size.width * .5f, size.height * .42f),
                    radius = size.width * .42f,
                ),
                radius = size.width * .42f,
                center = Offset(size.width * .5f, size.height * .42f),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 520.dp)) {
            Box(
                Modifier
                    .size(96.dp)
                    .shadow(40.dp, CircleShape, ambientColor = C.acc.copy(alpha = .5f), spotColor = C.acc.copy(alpha = .5f))
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF182848), Color(0xFF0A1020))))
                    .border(1.dp, Color.White.copy(alpha = .12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, null, tint = C.accSoft, modifier = Modifier.size(38.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("你的第一个世界", color = C.tx1, fontSize = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.8).sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "选择一个游戏版本与加载器，Aurora 会处理下载、校验、Java 与启动。",
                color = C.tx3,
                fontSize = T.s13,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Btn(
                    if (state.activeAccount == null) "先添加账号" else "创建实例",
                    { if (state.activeAccount == null) model.openAddAccount() else model.openWizard() },
                    kind = BtnKind.PRIMARY,
                    height = 46.dp,
                    icon = Icons.Outlined.Add,
                )
                Btn("浏览内容工坊", { model.openPage(Page.STORE) }, kind = BtnKind.SECONDARY, height = 46.dp, icon = Icons.Outlined.Storage)
            }
        }
    }
}
