package launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.focusable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.Avatar
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.IconBtn
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuHeader
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.StatusDot
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.model.AccountType
import launcher.ui.model.LaunchState
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.screens.CreateWizardScreen
import launcher.ui.screens.HomeScreen
import launcher.ui.screens.InstanceDetailScreen
import launcher.ui.screens.InstancesScreen
import launcher.ui.screens.SettingsScreen
import launcher.ui.screens.StoreScreen

// m3 默认 bodyLarge 带 lineHeight=24sp：小字号 CJK 文本会被额外 leading 推低，
// 与图标/相邻文字错位。置 0 让排版回落到字体自然行高。
private val TightTypography = Typography().copy(
    bodyLarge = Typography().bodyLarge.copy(lineHeight = 0.sp),
)

private val DarkScheme = darkColorScheme(
    primary = C.acc,
    onPrimary = Color(0xFFF8FAFF),
    background = C.bg,
    onBackground = C.tx1,
    surface = C.panel,
    onSurface = C.tx1,
    surfaceVariant = C.elev,
    onSurfaceVariant = C.tx2,
    outline = C.stroke,
    error = C.err,
)

@Composable
fun LauncherApp(model: LauncherModel) {
    val state by model.state.collectAsState()
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * state.settings.fontScale.coerceIn(0.9f, 1.35f),
    )
    var commandOpen by remember { mutableStateOf(false) }
    val rootFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(colorScheme = DarkScheme, typography = TightTypography) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .background(C.bg)
                    .focusRequester(rootFocus)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.K) {
                            commandOpen = !commandOpen
                            true
                        } else if (event.type == KeyEventType.KeyDown && event.key == Key.Escape && commandOpen) {
                            commandOpen = false
                            true
                        } else false
                    },
            ) {
                val compact = maxWidth < 1150.dp
                AmbientBackground()
                Column(Modifier.fillMaxSize().padding(12.dp)) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        NavRail(state, model, compact, onCommand = { commandOpen = true })
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            TopBar(state, model, compact, onCommand = { commandOpen = true })
                            Spacer(Modifier.height(10.dp))
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .shadow(30.dp, RoundedCornerShape(26.dp), ambientColor = Color.Black.copy(alpha = .45f))
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(C.panel.copy(alpha = .94f), C.bg.copy(alpha = .97f)),
                                        ),
                                    )
                                    .border(1.dp, Color.White.copy(alpha = .055f), RoundedCornerShape(26.dp)),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .align(Alignment.TopCenter)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, C.acc.copy(alpha = .55f), C.cyan.copy(alpha = .25f), Color.Transparent),
                                            ),
                                        ),
                                )
                                PageHost(state, model)
                                val hasActiveTasks = state.tasks.any {
                                    it.status == launcher.ui.model.TaskStatus.RUNNING || it.status == launcher.ui.model.TaskStatus.VERIFYING
                                }
                                if (hasActiveTasks || state.trayOpen) {
                                    if (state.trayOpen) {
                                        DownloadTray(state, model, Modifier.align(Alignment.BottomEnd).padding(14.dp))
                                    } else {
                                        DownloadPill(state, model, Modifier.align(Alignment.BottomEnd).padding(14.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ConsoleDrawer(state, model)
                    Spacer(Modifier.height(8.dp))
                    LaunchBar(state, model, compact)
                }
                if (state.error != null && state.crash == null) {
                    ErrorBar(
                        state.error ?: "",
                        { model.dismissError() },
                        Modifier.align(Alignment.TopCenter).padding(top = 78.dp),
                    )
                }
                if (state.toast != null) {
                    Toast(state.toast ?: "", Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp))
                }
                if (commandOpen) {
                    CommandPalette(state, model, onClose = { commandOpen = false })
                }
                GlobalDialogs(state, model)
            }
        }
    }
}

@Composable
private fun PageHost(state: State, model: LauncherModel) {
    var shown by remember(state.page) { mutableStateOf(false) }
    LaunchedEffect(state.page) { shown = true }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(240), label = "pageAlpha")
    val offset by animateDpAsState(if (shown) 0.dp else 10.dp, tween(240), label = "pageOffset")
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                translationY = offset.toPx()
            },
    ) {
        when (state.page) {
            Page.HOME -> HomeScreen(state, model)
            Page.INSTANCES -> InstancesScreen(state, model)
            Page.STORE -> StoreScreen(state, model)
            Page.SETTINGS -> SettingsScreen(state, model)
            Page.DETAIL -> InstanceDetailScreen(state, model)
            Page.WIZARD -> CreateWizardScreen(state, model)
        }
    }
}

// ---------------------------------------------------------------------------
// 氛围背景
// ---------------------------------------------------------------------------

@Composable
private fun AmbientBackground() {
    Box(Modifier.fillMaxSize().background(C.bgDeep)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF070B16), Color(0xFF04070D), Color(0xFF03050A)),
                ),
            )
            // 细点阵：提供“仪器面板”的秩序感，但保持极低对比度。
            val step = 26.dp.toPx()
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) {
                    drawCircle(Color.White.copy(alpha = .035f), radius = .7f, center = Offset(x, y))
                    x += step
                }
                y += step
            }
            // 左上角的静态冷光。
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(C.acc.copy(alpha = .16f), C.acc.copy(alpha = .04f), Color.Transparent),
                    center = Offset(size.width * .13f, size.height * .1f),
                    radius = size.width * .55f,
                ),
                radius = size.width * .55f,
                center = Offset(size.width * .13f, size.height * .1f),
            )
        }
        // 极光作为静态氛围：软件渲染下常驻全屏动画会持续整窗重绘，得不偿失。
        val drift = .42f
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // 两条缓慢呼吸的极光带，是整套界面的色彩来源。
            val a = Offset(w * (.18f + .06f * drift), h * (.28f - .04f * drift))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(C.acc.copy(alpha = .13f), C.acc.copy(alpha = .03f), Color.Transparent),
                    center = a,
                    radius = w * .42f,
                ),
                radius = w * .42f,
                center = a,
            )
            val b = Offset(w * (.82f - .07f * drift), h * (.18f + .06f * drift))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(C.cyan.copy(alpha = .08f), C.cyan.copy(alpha = .02f), Color.Transparent),
                    center = b,
                    radius = w * .34f,
                ),
                radius = w * .34f,
                center = b,
            )
            val c = Offset(w * (.55f + .08f * drift), h * (1.02f - .04f * drift))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(C.violet.copy(alpha = .07f), Color.Transparent),
                    center = c,
                    radius = w * .36f,
                ),
                radius = w * .36f,
                center = c,
            )
            // 斜向流光，弱到只在深色里偶尔可见。
            val beam = Path().apply {
                moveTo(w * .62f, 0f)
                lineTo(w * .74f, 0f)
                lineTo(w * .34f, h)
                lineTo(w * .22f, h)
                close()
            }
            drawPath(
                beam,
                Brush.verticalGradient(
                    listOf(Color.Transparent, C.acc.copy(alpha = .022f), Color.Transparent),
                ),
            )
        }
    }
}

@Composable
private fun AuroraMark(size: Int = 36) {
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * .3f).dp))
            .background(Brush.linearGradient(listOf(Color(0xFF9CB2FF), Color(0xFF3D5BFF), Color(0xFF2237C8))))
            .border(1.dp, Color.White.copy(alpha = .18f), RoundedCornerShape((size * .3f).dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.dp.toPx() * .25f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(Color.White.copy(alpha = .92f), radius = r * .26f, center = c)
            drawArc(
                color = Color.White.copy(alpha = .9f),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2, r * 2),
                style = Stroke(width = 1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFF9DF1FF).copy(alpha = .95f),
                startAngle = 15f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(c.x - r * .58f, c.y - r * .58f),
                size = Size(r * 1.16f, r * 1.16f),
                style = Stroke(width = 1.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 顶栏
// ---------------------------------------------------------------------------

private fun pageMeta(page: Page): Pair<String, String> = when (page) {
    Page.HOME -> "工作台" to "OVERVIEW"
    Page.INSTANCES -> "实例库" to "LIBRARY"
    Page.STORE -> "内容工坊" to "CONTENT"
    Page.SETTINGS -> "偏好设置" to "PREFERENCES"
    Page.DETAIL -> "实例详情" to "INSTANCE"
    Page.WIZARD -> "新世界" to "NEW WORLD"
}

@Composable
private fun TopBar(state: State, model: LauncherModel, compact: Boolean, onCommand: () -> Unit) {
    val (title, kicker) = pageMeta(state.page)
    Row(
        Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.padding(start = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(C.cyan))
                Text(kicker, color = C.accSoft.copy(alpha = .78f), fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.2.sp)
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(title, color = C.tx1, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.2).sp)
                if (state.page == Page.HOME) {
                    Text(
                        "让每次进入世界，都像一次启程",
                        color = C.tx3,
                        fontSize = T.s115,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        CommandTrigger(compact, onCommand)
        if (!compact) {
            StatusPill(state)
        }
        AccountChip(state, model)
        IconBtn(
            Icons.Outlined.Settings,
            "设置",
            { model.openPage(Page.SETTINGS) },
            bordered = true,
            tint = if (state.page == Page.SETTINGS) C.accSoft else C.tx3,
            iconSize = 16.dp,
            size = 38.dp,
        )
    }
}

@Composable
private fun CommandTrigger(compact: Boolean, onCommand: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .width(if (compact) 42.dp else 244.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hovered) C.elev else C.panelSoft.copy(alpha = .72f))
            .border(1.dp, if (hovered) C.strokeStrong else C.strokeInput, RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onCommand)
            .padding(horizontal = if (compact) 0.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Search, null, tint = if (hovered) C.accSoft else C.tx3, modifier = Modifier.size(15.dp))
        if (!compact) {
            Text("搜索实例、页面或命令", color = C.tx3, fontSize = T.s11, modifier = Modifier.weight(1f), maxLines = 1)
            KeyCap("Ctrl")
            KeyCap("K")
        }
    }
}

@Composable
private fun KeyCap(text: String) {
    Text(
        text,
        color = C.tx4,
        fontSize = 9.sp,
        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(C.inset)
            .border(1.dp, C.strokeInput, RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun StatusPill(state: State) {
    val (text, color) = when (state.launchState) {
        LaunchState.S6_RUNNING -> "游戏运行中" to C.ok
        LaunchState.S2_DOWNLOADING, LaunchState.S3_VERIFYING -> "正在准备文件" to C.cyan
        LaunchState.S7_CRASHED -> "上次异常退出" to C.err
        LaunchState.S4_MISSING_JAVA -> "缺少 Java" to C.warn
        LaunchState.S0_NO_ACCOUNT -> "未登录" to C.warn
        else -> "准备就绪" to C.ok
    }
    Row(
        Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(C.panelSoft.copy(alpha = .65f))
            .border(1.dp, color.copy(alpha = .16f), RoundedCornerShape(50))
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        StatusDot(color, glow = state.launchState == LaunchState.S6_RUNNING)
        Text(text, color = color.copy(alpha = .92f), fontSize = T.s10, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AccountChip(state: State, model: LauncherModel) {
    val acc = state.activeAccount
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box {
        Row(
            Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (state.accountMenuOpen) C.accBg else C.panelSoft.copy(alpha = .78f))
                .border(
                    1.dp,
                    if (state.accountMenuOpen) C.acc.copy(alpha = .5f) else if (hovered) C.strokeStrong else C.strokeInput,
                    RoundedCornerShape(14.dp),
                )
                .clickable(interactionSource = interaction, indication = null) { model.toggleAccountMenu() }
                .padding(start = 6.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (acc != null) {
                Box {
                    Avatar(acc, 28.dp)
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(C.ok)
                            .border(2.dp, C.panelSoft, CircleShape),
                    )
                }
                Column(verticalArrangement = Arrangement.Center) {
                    Text(acc.name, color = C.tx1, fontSize = T.s12, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(acc.typeLabel + "账号", color = C.tx3, fontSize = 8.5.sp, lineHeight = 10.sp, maxLines = 1)
                }
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(13.dp))
            } else {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(C.inset),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Person, null, tint = C.tx3, modifier = Modifier.size(15.dp))
                }
                Text("登录", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.Medium)
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(13.dp))
            }
        }
        PopupMenu(
            expanded = state.accountMenuOpen,
            onDismiss = { model.closeAccountMenu() },
            alignment = Alignment.TopEnd,
            offset = IntOffset(0, 46),
            width = 310.dp,
        ) {
            MenuHeader("账号")
            state.accounts.forEach { a ->
                val active = a.id == state.activeAccountId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) C.accBg else Color.Transparent)
                        .clickable { model.switchAccount(a.id) }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Avatar(a, 30.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(a.name, color = C.tx1, fontSize = T.s125, lineHeight = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Spacer(Modifier.height(1.dp))
                        Text(a.typeLabel, color = C.tx4, fontSize = T.s10, lineHeight = 14.sp, maxLines = 1)
                    }
                    if (active) Icon(Icons.Filled.Check, null, tint = C.accSoft, modifier = Modifier.size(14.dp))
                    IconBtn(
                        Icons.Outlined.Logout,
                        "移除账号",
                        { model.removeAccount(a.id) },
                        size = 24.dp,
                        tint = C.tx4,
                        iconSize = 13.dp,
                    )
                }
            }
            if (state.accounts.isEmpty()) {
                Text("还没有账号", color = C.tx3, fontSize = T.s12, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
            }
            MenuDivider()
            MenuItem("添加离线账号", { model.openAddAccount() }, icon = Icons.Outlined.PersonAdd)
            MenuItem(
                "微软账号登录",
                { model.microsoftLoginUnavailable() },
                icon = Icons.Outlined.Person,
                trailing = { Chip("即将支持", Tone.DIM) },
            )
            MenuDivider()
            MenuItem("账号与设置", { model.closeAccountMenu(); model.openPage(Page.SETTINGS) }, icon = Icons.Outlined.Settings)
            if (state.activeAccount != null) {
                MenuItem("登出", { model.logout() }, icon = Icons.Outlined.Logout, danger = true)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 左侧导航
// ---------------------------------------------------------------------------

private data class NavEntry(val page: Page, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val navGroups = listOf(
    "世界" to listOf(
        NavEntry(Page.HOME, "工作台", Icons.Outlined.Home),
        NavEntry(Page.INSTANCES, "实例库", Icons.Outlined.GridView),
    ),
    "探索" to listOf(
        NavEntry(Page.STORE, "内容工坊", Icons.Outlined.Download),
    ),
    "系统" to listOf(
        NavEntry(Page.SETTINGS, "偏好设置", Icons.Outlined.Settings),
    ),
)

@Composable
private fun NavRail(state: State, model: LauncherModel, compact: Boolean, onCommand: () -> Unit) {
    Column(
        Modifier
            .width(if (compact) 76.dp else 218.dp)
            .fillMaxHeight()
            .shadow(30.dp, RoundedCornerShape(26.dp), ambientColor = Color.Black.copy(alpha = .4f))
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1224), Color(0xFF080D19)),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(26.dp))
            .padding(horizontal = if (compact) 10.dp else 13.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = if (compact) 0.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(10.dp),
        ) {
            AuroraMark(36)
            if (!compact) {
                Column {
                    Text("AURORA", color = C.tx1, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.4.sp)
                    Text("MINECRAFT LAUNCHER", color = C.tx4, fontSize = 7.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        navGroups.forEach { (group, entries) ->
            if (!compact) {
                Text(
                    group,
                    color = C.tx4.copy(alpha = .86f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(start = 12.dp, top = 11.dp, bottom = 4.dp),
                )
            } else {
                Spacer(Modifier.height(10.dp))
            }
            entries.forEach { entry ->
                val on = state.page == entry.page ||
                    (entry.page == Page.INSTANCES && (state.page == Page.DETAIL || state.page == Page.WIZARD))
                NavItem(entry, on, compact) { model.openPage(entry.page) }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (compact) {
            IconBtn(Icons.Outlined.Add, "新建实例", { model.openWizard() }, size = 42.dp, bordered = true, tint = C.accSoft)
        } else {
            Btn(
                "新建实例",
                { model.openWizard() },
                Modifier.fillMaxWidth(),
                BtnKind.PRIMARY,
                38.dp,
                icon = Icons.Outlined.Add,
                fontSize = 12f,
            )
        }
        Spacer(Modifier.weight(1f))
        if (!compact) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(C.inset.copy(alpha = .72f))
                    .border(1.dp, C.strokeInput, RoundedCornerShape(11.dp))
                    .clickable(onClick = onCommand)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Keyboard, null, tint = C.accSoft, modifier = Modifier.size(14.dp))
                Text("快速命令", color = C.tx3, fontSize = T.s10, modifier = Modifier.weight(1f))
                KeyCap("Ctrl K")
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (compact) 0.dp else 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(7.dp),
        ) {
            StatusDot(C.ok.copy(alpha = .8f))
            if (!compact) {
                Text("v0.1 · Aurora", color = C.tx4, fontSize = 9.5.sp, letterSpacing = .4.sp)
            }
        }
    }
}

@Composable
private fun NavItem(entry: NavEntry, on: Boolean, compact: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg by animateColorAsState(
        when {
            on -> C.accBgStrong
            hovered -> C.hover.copy(alpha = .72f)
            else -> Color.Transparent
        },
        label = "navBg",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) Brush.horizontalGradient(listOf(bg, C.accBg.copy(alpha = .35f))) else SolidColor(bg))
            .border(1.dp, if (on) C.acc.copy(alpha = .22f) else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (compact) 0.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (on) C.acc.copy(alpha = .16f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                entry.icon,
                entry.label,
                tint = if (on) C.cyanSoft else if (hovered) C.tx1 else C.tx3,
                modifier = Modifier.size(17.dp),
            )
        }
        if (!compact) {
            Text(
                entry.label,
                color = if (on) C.tx1 else C.tx2,
                fontSize = T.s125,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
            )
            Spacer(Modifier.weight(1f))
            if (on) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(C.cyan))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 页面通用头部（保留给后续页面复用）
// ---------------------------------------------------------------------------

@Composable
fun PageTitle(title: String, badge: String? = null, subtitle: String? = null) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = C.tx1, fontSize = T.page, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
            if (badge != null) Chip(badge, Tone.DIM)
        }
        if (subtitle != null) {
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = C.tx3, fontSize = T.s12)
        }
    }
}

@Composable
fun ScreenPadding(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp)) { content() }
}
