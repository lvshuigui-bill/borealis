package launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.WindowScope
import launcher.ui.design.Avatar
import launcher.ui.design.BlockIcon
import launcher.ui.design.C
import launcher.ui.design.CubeMark
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.KeyCap
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.SearchField
import launcher.ui.design.StatusDot
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.Chip
import launcher.ui.design.fmtBytes
import launcher.ui.model.*
import launcher.ui.model.AccountType
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.screens.DetailScreen
import launcher.ui.screens.HomeScreen
import launcher.ui.screens.InstancesScreen
import launcher.ui.screens.SettingsScreen
import launcher.ui.screens.StoreDialog
import launcher.ui.screens.StoreScreen
import launcher.ui.screens.WizardScreen
import java.awt.Frame
import java.time.LocalDate

private val TightTypography = Typography().copy(
    bodyLarge = Typography().bodyLarge.copy(lineHeight = 0.sp),
)

private val AppScheme = lightColorScheme(
    primary = C.blue,
    onPrimary = Color.White,
    background = C.canvas,
    onBackground = C.tx1,
    surface = C.surface,
    onSurface = C.tx1,
    outline = C.line2,
)

@Composable
fun WindowScope.LauncherApp(model: LauncherModel, onClose: () -> Unit) {
    val state by model.state.collectAsState()
    var commandOpen by remember { mutableStateOf(false) }
    val rootFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }
    LaunchedEffect(commandOpen) { if (!commandOpen) runCatching { rootFocus.requestFocus() } }

    val baseDensity = LocalDensity.current
    val density = Density(baseDensity.density, baseDensity.fontScale * state.settings.fontScale.coerceIn(0.9f, 1.35f))
    CompositionLocalProvider(LocalDensity provides density) {
        MaterialTheme(colorScheme = AppScheme, typography = TightTypography) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .background(C.canvas)
                    .focusRequester(rootFocus)
                    .focusable()
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when {
                            e.isCtrlPressed && e.key == Key.K -> { commandOpen = !commandOpen; true }
                            e.isCtrlPressed && e.key == Key.N -> { model.openWizard(); true }
                            e.key == Key.Escape -> {
                                if (commandOpen) commandOpen = false
                                model.closeMenus()
                                true
                            }
                            else -> false
                        }
                    },
            ) {
                val compact = maxWidth < 1120.dp
                Row(Modifier.fillMaxSize()) {
                    Sidebar(state, model, compact, onCommand = { commandOpen = true })
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        WindowTitleBar(onClose)
                        TopBar(state, model, compact, onCommand = { commandOpen = true })
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            PageHost(state, model)
                            if (state.trayOpen) {
                                DownloadTray(state, model, Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 12.dp))
                            }
                            if (state.consoleExpanded) {
                                ConsolePanel(state, model, Modifier.align(Alignment.BottomCenter))
                            }
                        }
                        LaunchDock(state, model, compact)
                    }
                }
                if (state.toast != null) Toast(state.toast ?: "", Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
                if (state.error != null && state.crash == null) {
                    ErrorBar(state.error ?: "", { model.dismissError() }, Modifier.align(Alignment.TopCenter).padding(top = 92.dp))
                }
                GlobalDialogs(state, model)
                state.store.selectedItem?.let { item -> StoreDialog(item, model.storeTarget(), model) }
                if (commandOpen) CommandPalette(state, model, onClose = { commandOpen = false })
                ResizeHandles()
            }
        }
    }
}

@Composable
private fun PageHost(state: State, model: LauncherModel) {
    when (state.page) {
        Page.HOME -> HomeScreen(state, model)
        Page.INSTANCES -> InstancesScreen(state, model)
        Page.STORE -> StoreScreen(state, model)
        Page.SETTINGS -> SettingsScreen(state, model)
        Page.DETAIL -> DetailScreen(state, model)
        Page.WIZARD -> WizardScreen(state, model)
    }
}

// ---------------------------------------------------------------------------
// 自绘窗口标题栏（28dp，窗口按钮独占右上角）
// ---------------------------------------------------------------------------

@Composable
private fun WindowScope.WindowTitleBar(onClose: () -> Unit) {
    val win = window
    val frame = win as? javax.swing.JFrame
    var maximized by remember { mutableStateOf((frame?.extendedState ?: 0) and Frame.MAXIMIZED_BOTH != 0) }
    fun toggleMaximize() {
        val f = frame ?: return
        f.extendedState = if (f.extendedState and Frame.MAXIMIZED_BOTH != 0) Frame.NORMAL else Frame.MAXIMIZED_BOTH
        maximized = f.extendedState and Frame.MAXIMIZED_BOTH != 0
    }
    WindowDraggableArea(
        Modifier
            .fillMaxWidth()
            .height(D.titlebar)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { toggleMaximize() })
            },
    ) {
        Row(
            Modifier.fillMaxSize().padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            TitleBarButton(Icons.Outlined.Remove, "最小化") { frame?.extendedState = Frame.ICONIFIED }
            TitleBarButton(if (maximized) Icons.Outlined.CropSquare else Icons.Outlined.CropSquare, "最大化") { toggleMaximize() }
            TitleBarButton(Icons.Outlined.Close, "关闭", danger = true, onClick = onClose)
        }
    }
}

@Composable
private fun TitleBarButton(icon: ImageVector, description: String, danger: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        Modifier
            .size(width = 32.dp, height = 24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered) (if (danger) C.errBg else C.surface3) else Color.Transparent)
            .pointerInput(Unit) { detectTapGestures { onClick() } },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            description,
            tint = if (danger && hovered) C.err else C.tx3,
            modifier = Modifier.size(13.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// 窗口边缘缩放
// ---------------------------------------------------------------------------

private enum class ResizeEdge { TOP, BOTTOM, LEFT, RIGHT, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

@Composable
private fun WindowScope.ResizeHandles() {
    val win = window
    Box(Modifier.fillMaxSize()) {
        ResizeHandle(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(4.dp), win, ResizeEdge.TOP)
        ResizeHandle(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp), win, ResizeEdge.BOTTOM)
        ResizeHandle(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(4.dp), win, ResizeEdge.LEFT)
        ResizeHandle(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(4.dp), win, ResizeEdge.RIGHT)
        ResizeHandle(Modifier.align(Alignment.TopStart).size(10.dp), win, ResizeEdge.TOP_LEFT)
        ResizeHandle(Modifier.align(Alignment.TopEnd).size(10.dp), win, ResizeEdge.TOP_RIGHT)
        ResizeHandle(Modifier.align(Alignment.BottomStart).size(10.dp), win, ResizeEdge.BOTTOM_LEFT)
        ResizeHandle(Modifier.align(Alignment.BottomEnd).size(10.dp), win, ResizeEdge.BOTTOM_RIGHT)
    }
}

@Composable
private fun ResizeHandle(modifier: Modifier, win: java.awt.Window, edge: ResizeEdge) {
    Box(
        modifier.pointerInput(edge) {
            detectDragGestures { change, drag ->
                change.consume()
                val minW = 1080
                val minH = 700
                val b = win.bounds
                var x = b.x
                var y = b.y
                var w = b.width
                var h = b.height
                val dx = drag.x.toInt()
                val dy = drag.y.toInt()
                when (edge) {
                    ResizeEdge.LEFT, ResizeEdge.TOP_LEFT, ResizeEdge.BOTTOM_LEFT -> {
                        val nw = (w - dx).coerceAtLeast(minW)
                        x = x + (w - nw)
                        w = nw
                    }
                    ResizeEdge.RIGHT, ResizeEdge.TOP_RIGHT, ResizeEdge.BOTTOM_RIGHT -> w = (w + dx).coerceAtLeast(minW)
                    else -> {}
                }
                when (edge) {
                    ResizeEdge.TOP, ResizeEdge.TOP_LEFT, ResizeEdge.TOP_RIGHT -> {
                        val nh = (h - dy).coerceAtLeast(minH)
                        y = y + (h - nh)
                        h = nh
                    }
                    ResizeEdge.BOTTOM, ResizeEdge.BOTTOM_LEFT, ResizeEdge.BOTTOM_RIGHT -> h = (h + dy).coerceAtLeast(minH)
                    else -> {}
                }
                win.setBounds(x, y, w, h)
            }
        },
    )
}

// ---------------------------------------------------------------------------
// 侧栏
// ---------------------------------------------------------------------------

private data class NavEntry(val page: Page, val label: String, val icon: ImageVector)

private val navGroups = listOf(
    "浏览" to listOf(
        NavEntry(Page.HOME, "工作台", Icons.Outlined.Home),
        NavEntry(Page.INSTANCES, "实例库", Icons.Outlined.GridView),
        NavEntry(Page.STORE, "内容工坊", Icons.Outlined.Download),
    ),
)

@Composable
private fun Sidebar(state: State, model: LauncherModel, compact: Boolean, onCommand: () -> Unit) {
    Column(
        Modifier
            .width(if (compact) 72.dp else D.sidebar)
            .fillMaxHeight()
            .background(C.surface)
            .drawBehind {
                drawLine(C.line, Offset(size.width - 0.5f.dp.toPx(), 0f), Offset(size.width - 0.5f.dp.toPx(), size.height), 1.dp.toPx())
            }
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(34.dp).padding(horizontal = if (compact) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(9.dp),
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(C.blue)
                    .shadow(4.dp, RoundedCornerShape(9.dp), ambientColor = Color(0x472F6BFF), spotColor = Color(0x472F6BFF)),
                contentAlignment = Alignment.Center,
            ) {
                CubeMark(16.dp)
            }
            if (!compact) {
                Text("Minecraft", color = C.tx1, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("v4", color = C.tx3, fontSize = 10.5.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        navGroups.forEach { (group, entries) ->
            if (!compact) NavGroupLabel(group)
            entries.forEach { entry ->
                val active = state.page == entry.page ||
                    (entry.page == Page.INSTANCES && (state.page == Page.DETAIL || state.page == Page.WIZARD))
                NavItem(
                    icon = entry.icon,
                    label = entry.label,
                    active = active,
                    compact = compact,
                    badge = if (entry.page == Page.INSTANCES && state.instances.isNotEmpty()) state.instances.size.toString() else null,
                    onClick = { model.openPage(entry.page) },
                )
            }
        }
        if (!compact) NavGroupLabel("系统") else Spacer(Modifier.height(14.dp))
        NavItem(
            icon = Icons.Outlined.Terminal,
            label = "控制台",
            active = state.consoleExpanded,
            compact = compact,
            onClick = { model.toggleConsole() },
        )
        NavItem(
            icon = Icons.Outlined.Settings,
            label = "偏好设置",
            active = state.page == Page.SETTINGS,
            compact = compact,
            onClick = { model.openPage(Page.SETTINGS) },
        )
        Spacer(Modifier.weight(1f))
        if (!compact) {
            val paletteInteraction = remember { MutableInteractionSource() }
            val paletteHovered by paletteInteraction.collectIsHoveredAsState()
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(D.r8))
                    .background(if (paletteHovered) C.surface3 else C.surface2)
                    .clickable(interactionSource = paletteInteraction, indication = null, onClick = onCommand)
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(Icons.Outlined.Bolt, null, tint = C.tx3, modifier = Modifier.size(13.dp))
                Text("命令面板", color = C.tx3, fontSize = 11.sp, modifier = Modifier.weight(1f))
                KeyCap("Ctrl K")
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (compact) 0.dp else 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(6.dp),
        ) {
            StatusDot(C.ok, size = 5.dp)
            if (!compact) Text("运行正常 · v0.4.0", color = C.tx4, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun NavGroupLabel(text: String) {
    Text(
        text,
        color = C.tx4,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(start = 10.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    compact: Boolean,
    badge: String? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(
                when {
                    active -> C.blue50
                    hovered -> C.surface3
                    else -> Color.Transparent
                },
            )
            .clickableNoIndication(interaction, onClick)
            .padding(horizontal = if (compact) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, label, tint = if (active) C.blue else C.tx3, modifier = Modifier.size(16.dp))
        if (!compact) {
            Text(
                label,
                color = if (active) C.blue700 else C.tx2,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            )
            if (badge != null) {
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .height(18.dp)
                        .widthIn(min = 18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) C.blue else C.surface3)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(badge, color = if (active) Color.White else C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun Modifier.clickableNoIndication(interaction: MutableInteractionSource, onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = interaction, indication = null, onClick = onClick)

// ---------------------------------------------------------------------------
// 顶栏
// ---------------------------------------------------------------------------

private fun pageTitle(page: Page): String = when (page) {
    Page.HOME -> "工作台"
    Page.INSTANCES -> "实例库"
    Page.STORE -> "内容工坊"
    Page.SETTINGS -> "偏好设置"
    Page.DETAIL -> "实例详情"
    Page.WIZARD -> "新建实例"
}

private fun todayLabel(): String {
    val d = LocalDate.now()
    val w = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[d.dayOfWeek.value - 1]
    return d.year.toString() + " 年 " + d.monthValue + " 月 " + d.dayOfMonth + " 日 · " + w
}

@Composable
private fun TopBar(state: State, model: LauncherModel, compact: Boolean, onCommand: () -> Unit) {
    val target = state.instances.firstOrNull { it.id == (state.store.targetId ?: state.selectedId) }
    val subtitle = when (state.page) {
        Page.HOME -> todayLabel()
        Page.INSTANCES -> state.instances.size.toString() + " 个实例 · 共占用 " + fmtBytes(state.instanceSizes.values.sum())
        Page.STORE -> "来源 " + state.store.source.label + " · 目标实例：" + (target?.name ?: "未选择")
        Page.SETTINGS -> "仅影响本机，立即生效"
        else -> null
    }
    Row(
        Modifier.fillMaxWidth().height(D.topbar).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state.page) {
            Page.DETAIL -> {
                IconBtn(Icons.Outlined.ArrowBack, "返回实例库", { model.backToInstances() }, bordered = true, size = 32.dp, tint = C.tx2, iconSize = 14.dp)
                Breadcrumb("实例库", state.selected?.name ?: "实例") { model.backToInstances() }
            }
            Page.WIZARD -> {
                IconBtn(Icons.Outlined.ArrowBack, "返回实例库", { model.closeWizard() }, bordered = true, size = 32.dp, tint = C.tx2, iconSize = 14.dp)
                Breadcrumb("实例库", "新建实例") { model.closeWizard() }
            }
            else -> {
                Text(pageTitle(state.page), color = C.tx1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) {
                    Text(subtitle, color = C.tx3, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (!compact && (state.page == Page.HOME || state.page == Page.INSTANCES || state.page == Page.SETTINGS)) {
            SearchTrigger(onCommand)
        }
        AccountChip(state, model)
    }
}

@Composable
private fun Breadcrumb(root: String, current: String, onRoot: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            root,
            color = C.tx3,
            fontSize = 13.sp,
            modifier = Modifier.pointerInput(Unit) { detectTapGestures { onRoot() } },
        )
        Text("/", color = C.tx4, fontSize = 13.sp)
        Text(current, color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchTrigger(onCommand: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .width(232.dp)
            .height(32.dp)
            .shadow(2.dp, RoundedCornerShape(D.r8), ambientColor = C.shadow, spotColor = C.shadow)
            .clip(RoundedCornerShape(D.r8))
            .background(if (hovered) C.surface2 else C.surface)
            .clickableNoIndication(interaction, onCommand)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Outlined.Search, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        Text("搜索实例、模组、设置", color = C.tx3, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        KeyCap("Ctrl K")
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
                .height(32.dp)
                .shadow(2.dp, RoundedCornerShape(18.dp), ambientColor = C.shadow, spotColor = C.shadow)
                .clip(RoundedCornerShape(18.dp))
                .background(if (state.accountMenuOpen || hovered) C.surface2 else C.surface)
                .clickableNoIndication(interaction) { model.toggleAccountMenu() }
                .padding(start = 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (acc != null) {
                Avatar(acc, 24.dp)
                Text(acc.name, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(acc.typeLabel, color = C.tx3, fontSize = 11.sp)
            } else {
                Box(Modifier.size(24.dp).clip(CircleShape).background(C.surface3), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Person, null, tint = C.tx3, modifier = Modifier.size(14.dp))
                }
                Text("登录", color = C.tx2, fontSize = 12.5.sp)
            }
            Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(12.dp))
        }
        PopupMenu(
            expanded = state.accountMenuOpen,
            onDismiss = { model.closeAccountMenu() },
            offset = androidx.compose.ui.unit.IntOffset(0, 36),
            width = 300.dp,
        ) {
            state.accounts.forEach { a ->
                val active = a.id == state.activeAccountId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(D.r8))
                        .background(if (active) C.blue50 else Color.Transparent)
                        .pointerInput(a.id) { detectTapGestures { model.switchAccount(a.id) } }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Avatar(a, 28.dp)
                    Column(Modifier.weight(1f)) {
                        Text(a.name, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(a.typeLabel + "账号", color = C.tx3, fontSize = 10.sp, maxLines = 1)
                    }
                    if (active) Icon(Icons.Filled.Check, null, tint = C.blue, modifier = Modifier.size(14.dp))
                    IconBtn(Icons.Outlined.Logout, "移除账号", { model.removeAccount(a.id) }, size = 22.dp, iconSize = 12.dp)
                }
            }
            if (state.accounts.isEmpty()) {
                Text("还没有账号", color = C.tx3, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp))
            }
            MenuDivider()
            MenuItem("添加离线账号", { model.closeAccountMenu(); model.openAddAccount() }, icon = Icons.Outlined.PersonAdd)
            MenuItem("微软账号登录", { model.microsoftLoginUnavailable() }, icon = Icons.Outlined.Person, enabled = false)
            MenuDivider()
            MenuItem("账号与设置", { model.closeAccountMenu(); model.openPage(Page.SETTINGS) }, icon = Icons.Outlined.Settings)
            if (state.activeAccount != null) {
                MenuItem("登出", { model.logout() }, icon = Icons.Outlined.Logout, danger = true)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 命令面板
// ---------------------------------------------------------------------------

private data class CommandItem(
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val action: () -> Unit,
)

@Composable
fun CommandPalette(state: State, model: LauncherModel, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var index by remember { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val commands = remember(state.page, state.instances, state.running) {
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
                add(CommandItem("启动 " + inst.name, inst.versionId + " · " + inst.loaderLabel, "实例", Icons.Filled.PlayArrow) { model.launch() })
                add(CommandItem("打开 " + inst.name, "进入实例详情与管理页", "实例", Icons.Outlined.Folder) { model.openInstance(inst.id) })
                add(CommandItem("打开实例目录", inst.dir, "工具", Icons.Outlined.Folder) { model.openInstanceFolder(inst) })
            }
            if (state.running != null) {
                add(CommandItem("停止游戏", "优雅结束当前游戏进程", "实例", Icons.Outlined.StopCircle) { model.stopGame() })
            }
        }
    }
    val filtered = remember(query, commands) {
        val q = query.trim()
        if (q.isBlank()) commands else commands.filter {
            it.title.contains(q, true) || it.subtitle.contains(q, true) || it.group.contains(q, true)
        }
    }.take(20)
    LaunchedEffect(query) { index = 0 }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x3D161A22))
            .pointerInput(Unit) { detectTapGestures { onClose() } },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .padding(top = 84.dp)
                .width(600.dp)
                .shadow(36.dp, RoundedCornerShape(D.r14), ambientColor = C.shadowPop, spotColor = C.shadowPop)
                .clip(RoundedCornerShape(D.r14))
                .background(C.surface)
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Search, null, tint = C.tx3, modifier = Modifier.size(17.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = C.tx1, fontSize = 14.sp),
                    cursorBrush = SolidColor(C.blue),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focus)
                        .onPreviewKeyEvent { e ->
                            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (e.key) {
                                Key.DirectionDown -> { if (filtered.isNotEmpty()) index = (index + 1) % filtered.size; true }
                                Key.DirectionUp -> { if (filtered.isNotEmpty()) index = (index - 1 + filtered.size) % filtered.size; true }
                                Key.Enter, Key.NumPadEnter -> { filtered.getOrNull(index)?.action?.invoke(); onClose(); true }
                                Key.Escape -> { onClose(); true }
                                else -> false
                            }
                        },
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) Text("输入页面、实例或操作…", color = C.tx4, fontSize = 14.sp)
                            inner()
                        }
                    },
                )
                KeyCap("Esc")
            }
            Divider()
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text("没有找到匹配的命令", color = C.tx3, fontSize = 12.sp)
                }
            } else {
                Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(5.dp)) {
                    var lastGroup = ""
                    filtered.forEachIndexed { i, item ->
                        if (item.group != lastGroup) {
                            lastGroup = item.group
                            Text(
                                item.group,
                                color = C.tx4,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 9.dp, top = 7.dp, bottom = 3.dp),
                            )
                        }
                        val on = i == index
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(D.r8))
                                .background(if (on) C.blue50 else Color.Transparent)
                                .pointerInput(item.title) { detectTapGestures { item.action(); onClose() } }
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Box(
                                Modifier.size(28.dp).clip(RoundedCornerShape(D.r8)).background(if (on) C.surface else C.surface3),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(item.icon, null, tint = if (on) C.blue else C.tx3, modifier = Modifier.size(14.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    color = if (on) C.blue700 else C.tx1,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                                Text(item.subtitle, color = C.tx3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (on) Text("↵", color = C.blue, fontSize = 12.sp)
                        }
                    }
                }
            }
            Divider()
            Row(
                Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("↑↓ 选择", color = C.tx4, fontSize = 10.sp)
                Text("↵ 执行", color = C.tx4, fontSize = 10.sp)
                Spacer(Modifier.weight(1f))
                Text("Ctrl K 随时呼出", color = C.tx4, fontSize = 10.sp)
            }
        }
    }
}
