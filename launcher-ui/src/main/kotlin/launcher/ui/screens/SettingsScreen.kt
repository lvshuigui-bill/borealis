package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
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
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.StepperField
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.VScrollColumn
import launcher.ui.design.fmtBytes
import launcher.ui.model.State
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(state: State, model: LauncherModel) {
    VScrollColumn(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("启动器设置", color = C.tx1, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.6).sp)
            Chip("v0.1", Tone.DIM)
        }
        Spacer(Modifier.height(2.dp))
        Text("启动器级默认值；实例级设置可在实例详情的“游戏设置”中覆盖。", color = C.tx3, fontSize = T.s12)
        Spacer(Modifier.height(18.dp))

        SettingsCard("通用", Icons.Outlined.Tune) {
            SettingRow("界面字号", "所有页面文字缩放；可直接输入，或用右侧步进调整") {
                StepperField(
                    value = (state.settings.fontScale * 100f).roundToInt(),
                    onValueChange = { model.setFontScale(it / 100f) },
                )
            }
            Divider()
            SettingRow("默认内存", "新建实例时使用；已有实例不受影响") {
                SelectField(
                    text = "${state.settings.defaultMemoryMb / 1024} GB",
                    options = listOf(2048, 4096, 6144, 8192, 12288, 16384).map { SelectOption(it.toString(), "${it / 1024} GB") },
                    onSelect = { model.setDefaultMemory(it.toInt()) },
                    width = 112.dp,
                    height = 30.dp,
                )
            }
            Divider()
            SettingRow("下载并发", "同时下载的文件数；过高可能触发源限流") {
                SelectField(
                    text = "${state.settings.downloadConcurrency}",
                    options = listOf(4, 8, 12, 16).map { SelectOption(it.toString(), "$it") },
                    onSelect = { model.setDownloadConcurrency(it.toInt()) },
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
        Spacer(Modifier.height(12.dp))

        SettingsCard("Java 运行时", Icons.Outlined.Memory) {
            SettingRow("默认 Java", "自动 = 跟随游戏版本清单的 javaVersion") {
                SelectField(
                    text = state.settings.defaultJavaMajor?.let { "Java $it" } ?: "自动",
                    options = buildList {
                        add(SelectOption("auto", "自动"))
                        state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java $it")) }
                    },
                    onSelect = { model.setDefaultJava(it.toIntOrNull()) },
                    width = 160.dp,
                    height = 30.dp,
                )
            }
            Divider()
            if (state.javaList.isEmpty()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("未检测到已安装 JRE；启动时会按需下载 Temurin。", color = C.tx3, fontSize = T.s11)
                    Spacer(Modifier.weight(1f))
                    TextAction("重新检测", { model.loadJavaList() }, icon = Icons.Outlined.Refresh)
                }
            } else {
                state.javaList.forEach { java ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = C.ok, modifier = Modifier.size(14.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Java ${java.major}", color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium)
                                Chip(if (java.source.name == "POOL") "启动器池" else "系统", Tone.DIM)
                                if (state.settings.defaultJavaMajor == java.major) Chip("默认", Tone.ACC)
                            }
                            Text(
                                "${java.versionLine} · ${java.home}",
                                color = C.tx4,
                                fontSize = T.s10,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextAction("设为默认", { model.setDefaultJava(java.major) }, tint = C.accSoft)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                    TextAction("重新检测", { model.loadJavaList() }, icon = Icons.Outlined.Refresh)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        SettingsCard("账号", Icons.Outlined.Person) {
            if (state.accounts.isEmpty()) {
                Text("还没有账号，添加一个离线账号即可开始。", color = C.tx3, fontSize = T.s11)
            } else {
                state.accounts.forEach { acc ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Avatar(acc, 28.dp)
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(acc.name, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium)
                                Chip(acc.typeLabel, if (acc.type.name == "MICROSOFT") Tone.INFO else Tone.DIM)
                                if (acc.id == state.activeAccountId) Chip("当前", Tone.OK)
                            }
                            Text(acc.uuid, color = C.tx4, fontSize = T.s10, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (acc.id != state.activeAccountId) {
                            TextAction("设为当前", { model.switchAccount(acc.id) }, tint = C.accSoft)
                        }
                        IconBtn(Icons.Outlined.DeleteOutline, "删除账号", { model.removeAccount(acc.id) }, size = 26.dp, tint = C.tx4, iconSize = 13.dp)
                    }
                }
            }
            Divider()
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("添加离线账号", { model.openAddAccount() }, icon = Icons.Outlined.Add, height = 30.dp, fontSize = 11f)
                Btn(
                    "登录微软账号",
                    { model.microsoftLoginUnavailable() },
                    kind = BtnKind.SECONDARY,
                    height = 30.dp,
                    fontSize = 11f,
                    trailing = null,
                )
                Chip("即将支持", Tone.WARN)
                Spacer(Modifier.weight(1f))
                Text("离线账号无法加入正版服务器", color = C.tx4, fontSize = T.s10)
            }
        }
        Spacer(Modifier.height(12.dp))

        SettingsCard("存储", Icons.Outlined.Storage) {
            SettingRow("数据目录", "版本、资源、JRE 与实例的共享根目录") {
                Btn("打开", { model.openDataFolder() }, icon = Icons.Outlined.Folder, height = 30.dp, fontSize = 11f)
            }
            Text(
                launcher.core.LauncherPaths.dataDir().toString(),
                color = C.tx4,
                fontSize = T.s10,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Divider()
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                StatText("实例", "${state.instances.size}")
                StatText("实例占用", fmtBytes(state.instanceSizes.values.sum()))
                StatText("assets", "${state.assetCount}")
                StatText("已安装版本", "${state.installedVersions.size}")
            }
            Divider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("打开实例目录", { model.openPath(launcher.core.LauncherPaths.dataDir().resolve("instances")) }, icon = Icons.Outlined.Folder, height = 30.dp, fontSize = 11f)
                Btn("打开日志目录", { model.openLogFolder() }, icon = Icons.Outlined.Folder, height = 30.dp, fontSize = 11f)
            }
        }
        Spacer(Modifier.height(12.dp))

        SettingsCard("关于", Icons.Outlined.Info) {
            SettingRow("Minecraft 启动器 v0.1", "Kotlin 2.0 · Compose Multiplatform 1.7 · JDK 21") {
                Btn("查看详情", { model.openAbout() }, height = 30.dp, fontSize = 11f)
            }
            Text(
                "游戏资源按 Mojang 官方清单下载并逐文件 SHA-1 校验；JRE 使用 Eclipse Temurin；内容搜索来自 Modrinth 官方 API。",
                color = C.tx4,
                fontSize = T.s10,
                lineHeight = 16.sp,
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun SettingsCard(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(C.panel.copy(alpha = .72f))
            .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(C.accBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = C.accSoft, modifier = Modifier.size(14.dp))
            }
            Text(title, color = C.tx1, fontSize = T.s135, fontWeight = FontWeight.SemiBold)
        }
        content()
    }
}

@Composable
private fun SettingRow(label: String, desc: String, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium)
            Text(desc, color = C.tx4, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        control()
    }
}

@Composable
private fun StatText(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = C.tx4, fontSize = T.s10)
        Text(value, color = C.tx2, fontSize = T.s115, fontWeight = FontWeight.SemiBold)
    }
}
