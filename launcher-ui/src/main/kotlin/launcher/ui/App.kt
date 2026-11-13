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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.Avatar
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.IconBtn
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuHeader
import launcher.ui.design.MenuItem
import launcher.ui.design.MenuSurface
import launcher.ui.design.PopupMenu
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.model.AccountType
import launcher.ui.model.DetailTab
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
    onPrimary = Color(0xFF0A1020),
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
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(colorScheme = DarkScheme, typography = TightTypography) {
            BoxWithConstraints(Modifier.fillMaxSize().background(C.bg)) {
            val compact = maxWidth < 1040.dp
            Column(Modifier.fillMaxSize()) {
                TopBar(state, model)
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    NavRail(state, model, compact)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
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
                ConsoleDrawer(state, model)
                LaunchBar(state, model, compact)
            }
            if (state.error != null && state.crash == null) {
                ErrorBar(
                    state.error ?: "",
                    { model.dismissError() },
                    Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
                )
            }
            if (state.toast != null) {
                Toast(state.toast ?: "", Modifier.align(Alignment.BottomCenter).padding(bottom = 68.dp))
            }
                GlobalDialogs(state, model)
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
        Page.DETAIL -> InstanceDetailScreen(state, model)
        Page.WIZARD -> CreateWizardScreen(state, model)
    }
}

// ---------------------------------------------------------------------------
// 顶栏
// ---------------------------------------------------------------------------

@Composable
private fun TopBar(state: State, model: LauncherModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(C.panel)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Brush.linearGradient(listOf(C.accLight, C.accStrong))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.ViewInAr, null, tint = Color(0xFF0A1020), modifier = Modifier.size(14.dp))
        }
        Text("Minecraft 启动器", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
        Spacer(Modifier.weight(1f))
        AccountChip(state, model)
        IconBtn(
            Icons.Outlined.Settings,
            "设置",
            { model.openPage(Page.SETTINGS) },
            bordered = true,
            tint = C.tx3,
            iconSize = 15.dp,
        )
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.stroke))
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
                .clip(RoundedCornerShape(9.dp))
                .background(C.elev)
                .border(
                    1.dp,
                    if (state.accountMenuOpen) C.acc.copy(alpha = .65f) else if (hovered) C.strokeStrong else C.strokeInput,
                    RoundedCornerShape(9.dp),
                )
                .clickable(interactionSource = interaction, indication = null) { model.toggleAccountMenu() }
                .padding(start = 6.dp, end = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (acc != null) {
                Avatar(acc, 20.dp)
                Text(acc.name, color = C.tx1, fontSize = T.s12, maxLines = 1)
                Chip(acc.typeLabel, if (acc.type == AccountType.MICROSOFT) Tone.INFO else Tone.DIM)
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(12.dp))
            } else {
                Box(
                    Modifier.size(20.dp).clip(CircleShape).background(C.inset),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Person, null, tint = C.tx3, modifier = Modifier.size(13.dp))
                }
                Text("登录", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.Medium)
                Icon(Icons.Outlined.ExpandMore, null, tint = C.tx3, modifier = Modifier.size(12.dp))
            }
        }
        PopupMenu(
            expanded = state.accountMenuOpen,
            onDismiss = { model.closeAccountMenu() },
            alignment = Alignment.TopEnd,
            offset = IntOffset(0, 36),
            width = 300.dp,
        ) {
            MenuHeader("账号")
            state.accounts.forEach { a ->
                val active = a.id == state.activeAccountId
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) C.accBg else Color.Transparent)
                        .clickable { model.switchAccount(a.id) }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Avatar(a, 26.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(a.name, color = C.tx1, fontSize = T.s125, lineHeight = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Spacer(Modifier.height(1.dp))
                        Text(a.typeLabel, color = C.tx4, fontSize = T.s10, lineHeight = 14.sp, maxLines = 1)
                    }
                    if (active) Icon(Icons.Filled.Check, null, tint = C.acc, modifier = Modifier.size(14.dp))
                    IconBtn(
                        Icons.Outlined.Logout,
                        "移除账号",
                        { model.removeAccount(a.id) },
                        size = 22.dp,
                        tint = C.tx4,
                        iconSize = 12.dp,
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
    "实例" to listOf(
        NavEntry(Page.HOME, "首页", Icons.Outlined.Home),
        NavEntry(Page.INSTANCES, "实例列表", Icons.Outlined.GridView),
    ),
    "内容" to listOf(
        NavEntry(Page.STORE, "下载中心", Icons.Outlined.Download),
    ),
    "系统" to listOf(
        NavEntry(Page.SETTINGS, "设置", Icons.Outlined.Settings),
    ),
)

@Composable
private fun NavRail(state: State, model: LauncherModel, compact: Boolean) {
    Column(
        Modifier
            .width(if (compact) 64.dp else 200.dp)
            .fillMaxHeight()
            .background(C.panel)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        navGroups.forEach { (group, entries) ->
            if (!compact) {
                Text(
                    group,
                    color = C.tx3,
                    fontSize = T.s10,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(start = 12.dp, top = 9.dp, bottom = 3.dp),
                )
            } else {
                Spacer(Modifier.height(6.dp))
            }
            entries.forEach { entry ->
                val on = state.page == entry.page ||
                    (entry.page == Page.INSTANCES && state.page == Page.DETAIL) ||
                    (entry.page == Page.INSTANCES && state.page == Page.WIZARD)
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            when {
                                on -> C.accBg
                                hovered -> C.hover.copy(alpha = .55f)
                                else -> Color.Transparent
                            },
                        )
                        .clickable(interactionSource = interaction, indication = null) { model.openPage(entry.page) }
                        .padding(horizontal = if (compact) 0.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        entry.icon,
                        entry.label,
                        tint = if (on) C.accSoft else C.tx2,
                        modifier = Modifier.size(17.dp),
                    )
                    if (!compact) {
                        Text(
                            entry.label,
                            color = if (on) Color(0xFFC9D6FF) else C.tx2,
                            fontSize = T.s13,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (!compact) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(C.ok.copy(alpha = .8f)))
                Text("v0.1", color = C.tx3, fontSize = T.s11)
            } else {
                Text("v0.1", color = C.tx3, fontSize = T.s10)
            }
        }
    }
    Box(Modifier.width(1.dp).fillMaxHeight().background(C.strokeSoft))
}

// ---------------------------------------------------------------------------
// 页面通用头部
// ---------------------------------------------------------------------------

@Composable
fun PageTitle(title: String, badge: String? = null, subtitle: String? = null) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = C.tx1, fontSize = T.s15, fontWeight = FontWeight.Bold)
            if (badge != null) Chip(badge, Tone.DIM)
        }
        if (subtitle != null) {
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = C.tx3, fontSize = T.s115)
        }
    }
}

@Composable
fun ScreenPadding(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)) { content() }
}

