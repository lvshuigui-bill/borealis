package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.design.Avatar
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.SearchField
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.VScrollColumn
import launcher.ui.design.fmtBytes
import launcher.ui.model.State
import kotlin.math.roundToInt

private enum class SetTab(val label: String) { GENERAL("通用"), JAVA("Java 与性能"), ACCOUNT("账号"), ABOUT("关于") }

@Composable
fun SettingsScreen(state: State, model: LauncherModel) {
    var tab by remember { mutableStateOf(SetTab.GENERAL) }
    Row(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(Modifier.width(170.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SetTab.entries.forEach { t ->
                val on = tab == t
                Row(
                    Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(D.r8))
                        .background(if (on) C.blue50 else Color.Transparent)
                        .clickable { tab = t }.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Icon(
                        when (t) {
                            SetTab.GENERAL -> Icons.Outlined.Settings
                            SetTab.JAVA -> Icons.Outlined.Memory
                            SetTab.ACCOUNT -> Icons.Outlined.Person
                            else -> Icons.Outlined.Info
                        },
                        null,
                        tint = if (on) C.blue else C.tx3,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(t.label, color = if (on) C.blue700 else C.tx2, fontSize = T.s125, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("v0.4.0 · Compose Desktop", color = C.tx4, fontSize = 9.5.sp)
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            VScrollColumn(Modifier.fillMaxSize()) {
                when (tab) {
                    SetTab.GENERAL -> GeneralPanel(state, model)
                    SetTab.JAVA -> JavaPanel(state, model)
                    SetTab.ACCOUNT -> AccountPanel(state, model)
                    else -> AboutPanel(state, model)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun GeneralPanel(state: State, model: LauncherModel) {
    SurfaceCard(Modifier.fillMaxWidth()) {
        Text("通用", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
        Text("启动器级默认值，实例级设置可在实例详情中覆盖", color = C.tx3, fontSize = T.s11)
        Spacer(Modifier.height(10.dp))
        SettingRow("界面字号", "缩放所有页面文字；100% 为设计基准") {
            SelectField(
                (state.settings.fontScale * 100).roundToInt().toString() + "%",
                listOf(90, 100, 110, 120, 135).map { SelectOption(it.toString(), it.toString() + "%") },
                { model.setFontScale(it.toInt() / 100f) },
                width = 100.dp,
                height = 30.dp,
            )
        }
        Divider()
        SettingRow("默认内存", "新建实例时使用；已有实例不受影响") {
            SelectField(
                (state.settings.defaultMemoryMb / 1024).toString() + " GB",
                listOf(2048, 4096, 6144, 8192, 12288, 16384).map { SelectOption(it.toString(), (it / 1024).toString() + " GB") },
                { model.setDefaultMemory(it.toInt()) },
                width = 110.dp,
                height = 30.dp,
            )
        }
        Divider()
        SettingRow("下载并发", "同时下载的文件数；过高可能触发源限流") {
            SelectField(
                state.settings.downloadConcurrency.toString(),
                listOf(4, 8, 12, 16).map { SelectOption(it.toString(), it.toString()) },
                { model.setDownloadConcurrency(it.toInt()) },
                width = 90.dp,
                height = 30.dp,
            )
        }
        Divider()
        SettingRow("控制台自动跟随", "新日志到达时自动滚动到底部") {
            ToggleSwitch(state.settings.autoScrollConsole, { model.setAutoScroll(it) })
        }
        Divider()
        SettingRow("向导显示快照版本", "创建实例时版本列表默认包含快照") {
            ToggleSwitch(state.settings.showSnapshotsInWizard, { model.setShowSnapshots(it) })
        }
    }
}

@Composable
private fun JavaPanel(state: State, model: LauncherModel) {
    SurfaceCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Java 运行时", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextAction("重新检测", { model.loadJavaList() }, icon = Icons.Outlined.Refresh)
        }
        Text("默认 Java", color = C.tx2, fontSize = T.s12, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(6.dp))
        SelectField(
            state.settings.defaultJavaMajor?.let { "Java " + it } ?: "自动（跟随版本清单）",
            buildList {
                add(SelectOption("auto", "自动（跟随版本清单）"))
                state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java " + it)) }
            },
            { model.setDefaultJava(it.toIntOrNull()) },
            width = 240.dp,
            height = 32.dp,
        )
        Spacer(Modifier.height(14.dp))
        Divider()
        Spacer(Modifier.height(10.dp))
        if (state.javaList.isEmpty()) {
            Text("未检测到已安装 JRE；启动时会按需下载 Temurin。", color = C.tx3, fontSize = T.s11)
        } else {
            state.javaList.forEach { j ->
                Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(D.r8)).background(C.surface3), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Memory, null, tint = C.tx3, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Java " + j.major, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium)
                        Text(j.versionLine, color = C.tx3, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (state.settings.defaultJavaMajor == j.major) Chip("默认", Tone.BLUE)
                    else TextAction("设为默认", { model.setDefaultJava(j.major) })
                }
                Divider(color = C.surface3)
            }
        }
    }
}

@Composable
private fun AccountPanel(state: State, model: LauncherModel) {
    SurfaceCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("账号", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Btn("添加离线账号", { model.openAddAccount() }, kind = BtnKind.PRIMARY, height = 30.dp, icon = Icons.Outlined.Add)
        }
        Spacer(Modifier.height(10.dp))
        if (state.accounts.isEmpty()) {
            Text("还没有账号。离线账号无需联网即可开始游戏。", color = C.tx3, fontSize = T.s12)
        } else {
            state.accounts.forEach { a ->
                Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(a, 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Medium)
                        Text(a.typeLabel + "账号", color = C.tx3, fontSize = T.s10)
                    }
                    if (a.id == state.activeAccountId) Chip("当前", Tone.BLUE)
                    else TextAction("切换", { model.switchAccount(a.id) })
                    TextAction("移除", { model.removeAccount(a.id) }, tint = C.err)
                }
                Divider(color = C.surface3)
            }
        }
    }
}

@Composable
private fun AboutPanel(state: State, model: LauncherModel) {
    SurfaceCard(Modifier.fillMaxWidth()) {
        Text("关于", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        AboutRow("版本", "v0.4.0")
        AboutRow("数据目录", "~/.mc-launcher")
        AboutRow("实例数量", state.instances.size.toString())
        AboutRow("磁盘占用", fmtBytes(state.instanceSizes.values.sum()))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("打开数据目录", { model.openDataFolder() }, kind = BtnKind.SECONDARY, height = 34.dp)
            Btn("关于启动器", { model.openAbout() }, kind = BtnKind.SECONDARY, height = 34.dp)
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.tx2, fontSize = T.s12, modifier = Modifier.weight(1f))
        Text(value, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium)
    }
    Divider(color = C.surface3)
}

@Composable
private fun SettingRow(label: String, desc: String, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Medium)
            Text(desc, color = C.tx3, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        control()
    }
}

@Composable
private fun Divider(color: Color = C.line) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}
