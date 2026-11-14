package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.Avatar
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.VScrollColumn
import launcher.ui.design.fmtBytes
import launcher.ui.model.*

private enum class SettingsTab(val label: String) {
    GENERAL("通用"),
    JAVA("Java 与性能"),
    DOWNLOAD("下载与网络"),
    APPEARANCE("外观"),
    ACCOUNT("账号"),
    ABOUT("关于"),
}

@Composable
fun SettingsScreen(state: State, model: LauncherModel) {
    var tab by remember { mutableStateOf(SettingsTab.GENERAL) }
    Row(
        Modifier.fillMaxSize().padding(horizontal = D.pageH, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(Modifier.width(176.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsTab.entries.forEach { t ->
                val on = tab == t
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(D.r7))
                        .background(if (on) C.blue50 else Color.Transparent)
                        .pointerInput(t) { detectTapGestures { tab = t } }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Icon(
                        when (t) {
                            SettingsTab.GENERAL -> Icons.Outlined.Settings
                            SettingsTab.JAVA -> Icons.Outlined.Memory
                            SettingsTab.DOWNLOAD -> Icons.Outlined.Download
                            SettingsTab.APPEARANCE -> Icons.Outlined.Palette
                            SettingsTab.ACCOUNT -> Icons.Outlined.Person
                            SettingsTab.ABOUT -> Icons.Outlined.Info
                        },
                        null,
                        tint = if (on) C.blue else C.tx3,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(t.label, color = if (on) C.blue700 else C.tx2, fontSize = 12.5.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("v0.4.0 · Compose Desktop", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.padding(start = 10.dp))
        }
        SurfaceCard(Modifier.weight(1f).fillMaxHeight(), padding = 4.dp) {
            VScrollColumn(Modifier.fillMaxSize()) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                    when (tab) {
                        SettingsTab.GENERAL -> GeneralPanel(state, model)
                        SettingsTab.JAVA -> JavaPanel(state, model)
                        SettingsTab.DOWNLOAD -> DownloadPanel(state, model)
                        SettingsTab.APPEARANCE -> AppearancePanel(state, model)
                        SettingsTab.ACCOUNT -> AccountPanel(state, model)
                        SettingsTab.ABOUT -> AboutPanel(state, model)
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, desc: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Text(title, color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(desc, color = C.tx3, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun SettingRow(label: String, desc: String, control: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .drawBottomLine(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(desc, color = C.tx3, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        control()
    }
}

private fun Modifier.drawBottomLine(): Modifier = this.drawBehind {
    drawLine(
        C.surface3,
        androidx.compose.ui.geometry.Offset(0f, size.height),
        androidx.compose.ui.geometry.Offset(size.width, size.height),
        1.dp.toPx(),
    )
}

@Composable
private fun GeneralPanel(state: State, model: LauncherModel) {
    Group("启动与窗口", "打开启动器时的默认行为") {
        SettingRow("默认实例", "工作台与启动坞优先展示这个实例") {
            if (state.instances.isEmpty()) {
                Text("还没有实例", color = C.tx3, fontSize = 11.5.sp)
            } else {
                SelectField(
                    text = state.selected?.name ?: state.instances.first().name,
                    options = state.instances.map { SelectOption(it.id, it.name) },
                    onSelect = { model.selectInstance(it) },
                    width = 190.dp,
                    height = 30.dp,
                )
            }
        }
        SettingRow("启动器启动时", "打开后落在哪个页面") {
            SelectField("工作台", listOf(SelectOption("home", "工作台")), {}, width = 150.dp, height = 30.dp)
        }
        SettingRow("关闭窗口时", "退出前会保存配置与实例状态") {
            SelectField("退出启动器", listOf(SelectOption("quit", "退出启动器")), {}, width = 150.dp, height = 30.dp)
        }
    }
    Group("通用", "这些选项会立即生效并持久化") {
        SettingRow("默认内存", "新建实例时使用，已有实例不受影响") {
            SelectField(
                text = (state.settings.defaultMemoryMb / 1024).toString() + " GB",
                options = listOf(2048, 4096, 6144, 8192, 12288, 16384).map { SelectOption(it.toString(), (it / 1024).toString() + " GB") },
                onSelect = { model.setDefaultMemory(it.toInt()) },
                width = 120.dp,
                height = 30.dp,
            )
        }
        SettingRow("向导显示快照版本", "创建实例时版本列表默认包含快照") {
            ToggleSwitch(state.settings.showSnapshotsInWizard, { model.setShowSnapshots(it) })
        }
        SettingRow("控制台自动跟随", "新日志到达时自动滚动到底部") {
            ToggleSwitch(state.settings.autoScrollConsole, { model.setAutoScroll(it) })
        }
    }
}

@Composable
private fun JavaPanel(state: State, model: LauncherModel) {
    Group("Java 运行时", "启动器会优先使用本地 JRE 池，其次系统 Java") {
        SettingRow("默认 Java", "自动表示跟随版本清单的 javaVersion") {
            SelectField(
                text = state.settings.defaultJavaMajor?.let { "Java " + it } ?: "自动（跟随版本清单）",
                options = buildList {
                    add(SelectOption("auto", "自动（跟随版本清单）"))
                    state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java " + it)) }
                },
                onSelect = { model.setDefaultJava(it.toIntOrNull()) },
                width = 250.dp,
                height = 30.dp,
            )
        }
        SettingRow("重新检测", "扫描 JRE 池、JAVA_HOME 与系统安装目录") {
            Btn("重新检测", { model.loadJavaList() }, kind = BtnKind.SECONDARY, height = 30.dp, fontSize = 11.5f, icon = Icons.Outlined.Refresh)
        }
    }
    Group("已检测到的 Java", "共 " + state.javaList.size + " 个运行时") {
        if (state.javaList.isEmpty()) {
            Text("未检测到 Java。启动时会按需下载 Temurin JRE。", color = C.tx3, fontSize = 11.5.sp, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            state.javaList.forEach { java ->
                Row(Modifier.fillMaxWidth().height(52.dp).drawBottomLine(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(D.r8)).background(C.surface3), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Memory, null, tint = C.tx3, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Java " + java.major, color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(java.versionLine, color = C.tx3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Chip(if (java.source.name == "POOL") "已托管" else "系统", if (java.source.name == "POOL") Tone.BLUE else Tone.GRAY)
                    if (state.settings.defaultJavaMajor == java.major) {
                        Spacer(Modifier.width(6.dp))
                        Chip("默认", Tone.OK)
                    } else {
                        TextAction("设为默认", { model.setDefaultJava(java.major) })
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadPanel(state: State, model: LauncherModel) {
    Group("下载与网络", "下载会逐文件校验 SHA-1，失败自动重试") {
        SettingRow("并发下载数", "同时进行的文件下载任务数") {
            Stepper(state.settings.downloadConcurrency, 1, 32) { model.setDownloadConcurrency(it) }
        }
        SettingRow("下载源", "当前版本使用 Mojang 官方源与 Modrinth") {
            SelectField("自动选择", listOf(SelectOption("auto", "自动选择")), {}, width = 150.dp, height = 30.dp)
        }
        SettingRow("下载完成通知", "任务完成后显示启动器内提示") {
            ToggleSwitch(true, {}, enabled = false)
        }
    }
    Group("存储位置", "游戏文件、实例与日志都在同一个数据目录") {
        SettingRow("数据目录", "~/.mc-launcher") {
            Btn("打开目录", { model.openDataFolder() }, kind = BtnKind.SECONDARY, height = 30.dp, fontSize = 11.5f)
        }
        SettingRow("已占用", state.instances.size.toString() + " 个实例") {
            Text(fmtBytes(state.instanceSizes.values.sum()), color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AppearancePanel(state: State, model: LauncherModel) {
    Group("外观", "界面密度只影响字号，不改变信息层级") {
        SettingRow("界面字号", "100% 为设计基准") {
            Segmented(
                listOf(90, 100, 110, 120, 135).map { SegOption(it.toString(), it.toString() + "%") },
                (state.settings.fontScale * 100).toInt().toString(),
                { model.setFontScale(it.toInt() / 100f) },
                height = 30.dp,
            )
        }
        SettingRow("主题", "v4 默认浅色；深色将沿用 v3 视觉") {
            Segmented(
                listOf(SegOption("light", "浅色"), SegOption("dark", "深色"), SegOption("system", "跟随系统")),
                "light",
                { if (it != "light") model.toast("深色主题将在后续版本提供") },
                height = 30.dp,
            )
        }
        SettingRow("圆角与阴影", "由 v4 设计令牌统一控制") {
            Text("14 / 6px", color = C.tx3, fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun AccountPanel(state: State, model: LauncherModel) {
    Group("账号", "离线账号只在本机生效，可随时切换") {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("共 " + state.accounts.size + " 个账号", color = C.tx3, fontSize = 11.5.sp)
            Spacer(Modifier.weight(1f))
            Btn("添加离线账号", { model.openAddAccount() }, kind = BtnKind.PRIMARY, height = 30.dp, fontSize = 11.5f, icon = Icons.Outlined.Add)
        }
        if (state.accounts.isEmpty()) {
            Text("还没有账号。添加一个离线账号即可开始游戏。", color = C.tx3, fontSize = 11.5.sp, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            state.accounts.forEach { account ->
                Row(Modifier.fillMaxWidth().height(54.dp).drawBottomLine(), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(account, 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(account.name, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        Text(account.typeLabel + "账号", color = C.tx3, fontSize = 10.5.sp)
                    }
                    if (account.id == state.activeAccountId) {
                        Chip("当前", Tone.BLUE)
                    } else {
                        TextAction("切换", { model.switchAccount(account.id) })
                    }
                    TextAction("移除", { model.removeAccount(account.id) }, tint = C.err)
                }
            }
        }
    }
}

@Composable
private fun AboutPanel(state: State, model: LauncherModel) {
    Group("关于 Aurora", "Kotlin + Compose Desktop 构建的 Minecraft 启动器") {
        Row(Modifier.fillMaxWidth().height(48.dp).drawBottomLine(), verticalAlignment = Alignment.CenterVertically) {
            Text("版本", color = C.tx2, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("v0.4.0", color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth().height(48.dp).drawBottomLine(), verticalAlignment = Alignment.CenterVertically) {
            Text("实例数量", color = C.tx2, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(state.instances.size.toString(), color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth().height(48.dp).drawBottomLine(), verticalAlignment = Alignment.CenterVertically) {
            Text("磁盘占用", color = C.tx2, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(fmtBytes(state.instanceSizes.values.sum()), color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth().height(48.dp).drawBottomLine(), verticalAlignment = Alignment.CenterVertically) {
            Text("数据目录", color = C.tx2, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("~/.mc-launcher", color = C.tx1, fontSize = 11.5.sp)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("打开数据目录", { model.openDataFolder() }, kind = BtnKind.SECONDARY, height = 34.dp)
            Btn("关于启动器", { model.openAbout() }, kind = BtnKind.SECONDARY, height = 34.dp)
        }
    }
}

@Composable
private fun Stepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(D.r8))
            .background(C.surface)
            .border(1.dp, C.line2, RoundedCornerShape(D.r8)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(28.dp).fillMaxHeight().pointerInput(value) { detectTapGestures { if (value > min) onChange(value - 1) } },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Remove, null, tint = if (value > min) C.tx2 else C.tx4, modifier = Modifier.size(12.dp))
        }
        Box(
            Modifier.width(52.dp).fillMaxHeight().background(C.surface3).border(1.dp, C.line, RoundedCornerShape(0.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(value.toString(), color = C.tx1, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier.width(28.dp).fillMaxHeight().pointerInput(value) { detectTapGestures { if (value < max) onChange(value + 1) } },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, null, tint = if (value < max) C.tx2 else C.tx4, modifier = Modifier.size(12.dp))
        }
    }
}
