package launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.Avatar
import launcher.ui.design.C
import launcher.ui.design.Divider
import launcher.ui.design.D
import launcher.ui.design.IconBtn
import launcher.ui.design.KeyCap
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.StatusDot
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.model.AccountType
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.screens.DetailScreen
import launcher.ui.screens.HomeScreen
import launcher.ui.screens.InstancesScreen
import launcher.ui.screens.SettingsScreen
import launcher.ui.screens.StoreScreen
import launcher.ui.screens.WizardScreen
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
fun LauncherApp(model: LauncherModel) {
    val state by model.state.collectAsState()
    val base = LocalDensity.current
    val density = Density(base.density, base.fontScale * state.settings.fontScale.coerceIn(0.9f, 1.35f))
    var commandOpen by remember { mutableStateOf(false) }
    val rootFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }
    LaunchedEffect(commandOpen) { if (!commandOpen) runCatching { rootFocus.requestFocus() } }

    CompositionLocalProvider(LocalDensity provides density) {
        MaterialTheme(colorScheme = AppScheme, typography = TightTypography) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .background(C.canvas)
                    .focusRequester(rootFocus)
                    .focusable()
                    .onPreviewKeyEvent { e ->
                        if (e.type == KeyEventType.KeyDown && e.isCtrlPressed && e.key == Key.K) {
                            commandOpen = !commandOpen; true
                        } else if (e.type == KeyEventType.KeyDown && e.key == Key.Escape && commandOpen) {
                            commandOpen = false; true
                        } else false
                    },
            ) {
                val compact = maxWidth < 1150.dp
                Row(Modifier.fillMaxSize()) {
                    NavRail(state, model, compact, onCommand = { commandOpen = true })
                    Column(Modifier.weight(1f).fillMaxHeight().background(C.canvas)) {
                        TopBar(state, model, compact, onCommand = { commandOpen = true })
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            PageHost(state, model)
                            val active = state.tasks.any {
                                it.status == launcher.ui.model.TaskStatus.RUNNING || it.status == launcher.ui.model.TaskStatus.VERIFYING
                            }
                            if (active || state.trayOpen) {
                                if (state.trayOpen) DownloadTray(state, model, Modifier.align(Alignment.BottomEnd).padding(14.dp))
                                else Box(Modifier)
                            }
                        }
                        ConsoleDrawer(state, model)
                        LaunchBar(state, model, compact)
                    }
                }
                if (state.toast != null) Toast(state.toast ?: "", Modifier.align(Alignment.BottomCenter).padding(bottom = 110.dp))
                if (state.error != null && state.crash == null) {
                    ErrorBar(state.error ?: "", { model.dismissError() }, Modifier.align(Alignment.TopCenter).padding(top = 70.dp))
                }
                GlobalDialogs(state, model)
                if (commandOpen) CommandPalette(state, model, onClose = { commandOpen = false })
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
// 侧栏
// ---------------------------------------------------------------------------

private data class NavEntry(val page: Page, val label: String, val icon: ImageVector)

private val navGroups = listOf(
    "浏览" to listOf(
        NavEntry(Page.HOME, "工作台", Icons.Outlined.Home),
        NavEntry(Page.INSTANCES, "实例库", Icons.Outlined.GridView),
    ),
    "内容" to listOf(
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
            .width(if (compact) 72.dp else 212.dp)
            .fillMaxHeight()
            .background(C.surface)
            .border(width = 1.dp, color = C.line)
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(34.dp).padding(horizontal = if (compact) 0.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(9.dp),
        ) {
            CubeMark(28)
            if (!compact) {
                Text("Minecraft", color = C.tx1, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("v4", color = C.tx3, fontSize = 10.5.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        navGroups.forEach { (group, entries) ->
            if (!compact) {
                Text(
                    group,
                    color = C.tx4,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 5.dp),
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
            entries.forEach { entry ->
                val on = state.page == entry.page ||
                    (entry.page == Page.INSTANCES && (state.page == Page.DETAIL || state.page == Page.WIZARD))
                NavItem(entry, on, compact) { model.openPage(entry.page) }
            }
            if (group == "系统" && !compact) {
                NavAction("控制台", Icons.Outlined.Terminal) { model.toggleConsole() }
            }
        }
        Spacer(Modifier.weight(1f))
        if (!compact) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(D.r8))
                    .background(C.surface3)
                    .clickable(onClick = onCommand)
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(Icons.Outlined.Keyboard, null, tint = C.tx3, modifier = Modifier.size(13.dp))
                Text("命令面板", color = C.tx3, fontSize = T.s10, modifier = Modifier.weight(1f))
                KeyCap("Ctrl K")
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (compact) 0.dp else 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(6.dp),
        ) {
            StatusDot(C.ok)
            if (!compact) Text("运行正常 · v0.4.0", color = C.tx4, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun NavItem(entry: NavEntry, on: Boolean, compact: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(
                when {
                    on -> C.blue50
                    hovered -> C.surface3
                    else -> Color.Transparent
                },
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (compact) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(10.dp),
    ) {
        Icon(entry.icon, entry.label, tint = if (on) C.blue else C.tx3, modifier = Modifier.size(16.dp))
        if (!compact) {
            Text(
                entry.label,
                color = if (on) C.blue700 else C.tx2,
                fontSize = T.s125,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun NavAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(if (hovered) C.surface3 else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, label, tint = C.tx3, modifier = Modifier.size(16.dp))
        Text(label, color = C.tx2, fontSize = T.s125)
    }
}

@Composable
private fun CubeMark(size: Int) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * .32f).dp)).background(C.blue),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size((size * .58f).dp)) {
            val w = this.size.width
            val h = this.size.height
            val top = Path().apply { moveTo(w / 2f, 0f); lineTo(w, h * .25f); lineTo(w / 2f, h * .5f); lineTo(0f, h * .25f); close() }
            val left = Path().apply { moveTo(0f, h * .25f); lineTo(w / 2f, h * .5f); lineTo(w / 2f, h); lineTo(0f, h * .75f); close() }
            val right = Path().apply { moveTo(w, h * .25f); lineTo(w / 2f, h * .5f); lineTo(w / 2f, h); lineTo(w, h * .75f); close() }
            drawPath(top, Color.White)
            drawPath(left, Color.White.copy(alpha = .78f))
            drawPath(right, Color.White.copy(alpha = .55f))
        }
    }
}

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
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(pageTitle(state.page), color = C.tx1, fontSize = T.s15, fontWeight = FontWeight.SemiBold)
        if (state.page == Page.HOME) Text(todayLabel(), color = C.tx3, fontSize = T.s12, maxLines = 1)
        Spacer(Modifier.weight(1f))
        CommandTrigger(compact, onCommand)
        AccountChip(state, model)
        if (!compact) {
            IconBtn(
                Icons.Outlined.Settings,
                "设置",
                { model.openPage(Page.SETTINGS) },
                bordered = true,
                tint = if (state.page == Page.SETTINGS) C.blue else C.tx3,
                size = 32.dp,
            )
        }
    }
}

@Composable
private fun CommandTrigger(compact: Boolean, onCommand: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .width(if (compact) 36.dp else 210.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(C.surface)
            .border(1.dp, if (hovered) C.line3 else C.line, RoundedCornerShape(D.r8))
            .clickable(interactionSource = interaction, indication = null, onClick = onCommand)
            .padding(horizontal = if (compact) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Outlined.Search, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        if (!compact) {
            Text("搜索实例、页面或命令", color = C.tx3, fontSize = T.s11, modifier = Modifier.weight(1f), maxLines = 1)
            KeyCap("Ctrl K")
        }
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
                .clip(RoundedCornerShape(18.dp))
                .background(if (state.accountMenuOpen) C.blue50 else C.surface)
                .border(1.dp, if (state.accountMenuOpen) C.blueLine else C.line, RoundedCornerShape(18.dp))
                .clickable(interactionSource = interaction, indication = null) { model.toggleAccountMenu() }
                .padding(start = 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (acc != null) {
                Avatar(acc, 24.dp)
                Text(acc.name, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(acc.typeLabel, color = C.tx3, fontSize = T.s10)
            } else {
                Box(Modifier.size(24.dp).clip(CircleShape).background(C.surface3), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Person, null, tint = C.tx3, modifier = Modifier.size(14.dp))
                }
                Text("登录", color = C.tx2, fontSize = T.s12)
            }
            Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(13.dp))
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
                        .height(46.dp)
                        .clip(RoundedCornerShape(D.r8))
                        .background(if (active) C.blue50 else Color.Transparent)
                        .clickable { model.switchAccount(a.id) }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Avatar(a, 28.dp)
                    Column(Modifier.weight(1f)) {
                        Text(a.name, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(a.typeLabel + "账号", color = C.tx3, fontSize = T.s10, maxLines = 1)
                    }
                    if (active) Icon(Icons.Filled.Check, null, tint = C.blue, modifier = Modifier.size(14.dp))
                    IconBtn(Icons.Outlined.Logout, "移除账号", { model.removeAccount(a.id) }, size = 22.dp, iconSize = 12.dp)
                }
            }
            if (state.accounts.isEmpty()) {
                Text("还没有账号", color = C.tx3, fontSize = T.s12, modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp))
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
        if (q.isBlank()) commands else commands.filter { it.title.contains(q, true) || it.subtitle.contains(q, true) || it.group.contains(q, true) }
    }.take(20)
    LaunchedEffect(query) { index = 0 }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x5C000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .padding(top = 80.dp)
                .width(600.dp)
                .shadow(24.dp, RoundedCornerShape(D.r14), ambientColor = Color(0x1A161A22), spotColor = Color(0x1A161A22))
                .clip(RoundedCornerShape(D.r14))
                .background(C.surface)
                .border(1.dp, C.line, RoundedCornerShape(D.r14))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Search, null, tint = C.tx3, modifier = Modifier.size(17.dp))
                androidx.compose.foundation.text.BasicTextField(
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
                    Text("没有找到匹配的命令", color = C.tx3, fontSize = T.s12)
                }
            } else {
                Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(5.dp)) {
                    var lastGroup = ""
                    filtered.forEachIndexed { i, item ->
                        if (item.group != lastGroup) {
                            lastGroup = item.group
                            Text(item.group, color = C.tx4, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 9.dp, top = 7.dp, bottom = 3.dp))
                        }
                        val on = i == index
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(D.r8))
                                .background(if (on) C.blue50 else Color.Transparent)
                                .clickable { item.action(); onClose() }
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Box(Modifier.size(28.dp).clip(RoundedCornerShape(D.r8)).background(if (on) C.surface else C.surface3), contentAlignment = Alignment.Center) {
                                Icon(item.icon, null, tint = if (on) C.blue else C.tx3, modifier = Modifier.size(14.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(item.title, color = if (on) C.blue700 else C.tx1, fontSize = T.s125, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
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

