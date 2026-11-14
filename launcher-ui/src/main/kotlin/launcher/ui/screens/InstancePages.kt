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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.Divider
import launcher.ui.design.Hint
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.T
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.VScrollColumn
import launcher.ui.design.fmtBytes
import launcher.ui.model.DetailTab
import launcher.ui.model.Loader
import launcher.ui.model.State

// ---------------------------------------------------------------------------
// 游戏文件
// ---------------------------------------------------------------------------

@Composable
fun FilesPage(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    VScrollColumn(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("游戏文件", color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
            if (state.installed) Chip("✓ 校验通过", Tone.OK) else Chip("文件未就绪", Tone.WARN)
            Spacer(Modifier.weight(1f))
            Btn("重新校验", { model.reverify() }, height = 32.dp, icon = Icons.Outlined.Refresh, fontSize = 12f)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("实例大小", fmtBytes(state.instanceSizes[inst.id] ?: 0L), "模组 / 存档 / 配置 / 日志", Icons.Outlined.Storage, Modifier.weight(1f))
            StatCard("模组", "${state.mods.size}", "启用 ${state.mods.count { it.enabled }} · 禁用 ${state.mods.count { !it.enabled }}", Icons.Outlined.Description, Modifier.weight(1f))
            StatCard("世界", "${state.worldCounts[inst.id] ?: 0}", "saves 目录中的存档", Icons.Outlined.Group, Modifier.weight(1f))
            StatCard("Java", state.javaInstall?.major?.let { "Java $it" } ?: "未安装", state.javaInstall?.source?.name ?: "点击启动自动补装", Icons.Outlined.Memory, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        SectionCard("运行环境") {
            InfoLine("游戏版本", inst.versionId)
            InfoLine("加载器", if (inst.loader == Loader.VANILLA) "原版" else "${inst.loader.label} ${inst.loaderVersion ?: ""}")
            InfoLine("所需 Java", state.requiredJava?.let { "Java $it" } ?: "—")
            InfoLine("当前 Java", state.javaInstall?.let { "Java ${it.major} · ${it.versionLine}" } ?: "未检测到，启动时按需下载")
            InfoLine("Java 路径", state.javaInstall?.home?.toString() ?: "—", mono = true)
            InfoLine("资源文件", "${state.assetCount} 个 assets 对象（共享）")
        }
        Spacer(Modifier.height(12.dp))
        SectionCard("目录") {
            InfoLine("实例目录", inst.dir, mono = true)
            DirectoryRow("mods", inst.gameDir.resolve("mods")) { model.openPath(it) }
            DirectoryRow("saves", inst.gameDir.resolve("saves")) { model.openPath(it) }
            DirectoryRow("resourcepacks", inst.gameDir.resolve("resourcepacks")) { model.openPath(it) }
            DirectoryRow("shaderpacks", inst.gameDir.resolve("shaderpacks")) { model.openPath(it) }
            DirectoryRow("logs", inst.gameDir.resolve("logs")) { model.openPath(it) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("打开实例目录", { model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
            Btn("打开数据目录", { model.openDataFolder() }, icon = Icons.Outlined.Folder)
            Btn("打开启动器日志", { model.openLogFolder() }, icon = Icons.Outlined.Description)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(C.inset).padding(11.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Outlined.Info, null, tint = C.info, modifier = Modifier.size(14.dp))
            Text(
                "libraries / assets / versions 在实例间共享；“重新校验”会按 Mojang 清单逐文件重算 SHA-1，已通过的文件会跳过。",
                color = C.tx3,
                fontSize = T.s11,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier
            .height(108.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(C.panel.copy(alpha = .7f))
            .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = C.tx4, modifier = Modifier.size(13.dp))
            Text(title, color = C.tx3, fontSize = T.s10, letterSpacing = 0.6.sp)
        }
        Text(value, color = C.tx1, fontSize = T.s15, fontWeight = FontWeight.Bold)
        Text(sub, color = C.tx4, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(C.panel.copy(alpha = .7f))
            .border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(title, color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun InfoLine(label: String, value: String, mono: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = C.tx4, fontSize = T.s11, modifier = Modifier.width(94.dp))
        Text(
            value,
            color = C.tx2,
            fontSize = T.s11,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DirectoryRow(name: String, path: java.nio.file.Path, onOpen: (java.nio.file.Path) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).clickable { onOpen(path) }.padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(Icons.Outlined.Folder, null, tint = C.tx4, modifier = Modifier.size(13.dp))
        Text(name, color = C.tx2, fontSize = T.s11, fontFamily = FontFamily.Monospace, modifier = Modifier.width(110.dp))
        Text(path.toString(), color = C.tx4, fontSize = T.s10, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------------
// 游戏设置
// ---------------------------------------------------------------------------

@Composable
fun GameSettingsPage(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var memory by remember(inst.id, inst.memoryMb) { mutableIntStateOf(inst.memoryMb) }
    var jvm by remember(inst.id, inst.jvmArgs) { mutableStateOf(inst.jvmArgs) }
    var java by remember(inst.id, inst.javaMajor) { mutableStateOf(inst.javaMajor?.toString() ?: "auto") }
    var fabricApi by remember(inst.id, inst.fabricApi) { mutableStateOf(inst.fabricApi) }

    VScrollColumn(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
        Text("游戏设置", color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
        Spacer(Modifier.height(3.dp))
        Text("修改后在下一次启动时生效；实例级配置不会影响其他实例。", color = C.tx3, fontSize = T.s115)
        Spacer(Modifier.height(14.dp))

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.panel).border(1.dp, C.strokeInput, RoundedCornerShape(12.dp)).padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("内存分配", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Chip("$memory MB", Tone.ACC)
            }
            Slider(
                value = memory.toFloat(),
                onValueChange = { memory = (it / 256).toInt() * 256 },
                valueRange = 1024f..16384f,
                colors = SliderDefaults.colors(
                    thumbColor = C.acc,
                    activeTrackColor = C.accStrong,
                    inactiveTrackColor = C.strokeStrong,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(2048, 4096, 6144, 8192, 12288).forEach { mb ->
                    val on = memory == mb
                    Text(
                        "${mb / 1024} GB",
                        color = if (on) C.accSoft else C.tx3,
                        fontSize = T.s10,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (on) C.accBg else C.inset)
                            .clickable { memory = mb }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("建议 4–8 GB；过大反而增加 GC 停顿", color = C.tx4, fontSize = T.s10)
            }
        }
        Spacer(Modifier.height(12.dp))

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.panel).border(1.dp, C.strokeInput, RoundedCornerShape(12.dp)).padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Java", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("运行时", color = C.tx4, fontSize = T.s11, modifier = Modifier.width(94.dp))
                SelectField(
                    text = if (java == "auto") "自动（跟随版本 ${state.requiredJava ?: "?"}）" else "Java $java",
                    options = buildList {
                        add(SelectOption("auto", "自动（跟随版本）"))
                        state.javaList.map { it.major }.distinct().sorted().forEach { m ->
                            add(SelectOption(m.toString(), "Java $m"))
                        }
                    },
                    onSelect = { java = it },
                    width = 230.dp,
                    height = 32.dp,
                )
                if (state.javaList.isEmpty()) {
                    Text("未检测到已安装 JRE，启动时按需下载", color = C.warn, fontSize = T.s10)
                }
            }
            Text("JVM 参数（每行一个，或空格分隔）", color = C.tx4, fontSize = T.s11)
            BasicTextField(
                value = jvm,
                onValueChange = { jvm = it },
                textStyle = TextStyle(color = C.tx1, fontSize = T.s115, fontFamily = FontFamily.Monospace),
                cursorBrush = SolidColor(C.acc),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(C.inset)
                    .border(1.dp, C.strokeInput, RoundedCornerShape(9.dp))
                    .padding(10.dp),
                decorationBox = { inner ->
                    Box {
                        if (jvm.isEmpty()) {
                            Text("-XX:+UseG1GC -XX:MaxGCPauseMillis=50", color = C.tx4, fontSize = T.s115, fontFamily = FontFamily.Monospace)
                        }
                        inner()
                    }
                },
            )
            if (inst.loader == Loader.FABRIC) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleSwitch(fabricApi, { fabricApi = it })
                    Text("安装游戏文件时附带 Fabric API", color = C.tx2, fontSize = T.s11)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(
                "保存设置",
                {
                    model.updateInstanceSettings(
                        memoryMb = memory,
                        jvmArgs = jvm,
                        javaMajor = java.toIntOrNull(),
                        clearJava = java == "auto",
                    )
                    if (inst.loader == Loader.FABRIC) model.setFabricApi(fabricApi)
                    model.toast("设置已保存，下次启动生效")
                },
                kind = BtnKind.PRIMARY,
                icon = Icons.Outlined.Save,
            )
            Btn(
                "恢复默认",
                {
                    memory = 4096
                    jvm = ""
                    java = "auto"
                    fabricApi = true
                },
                kind = BtnKind.GHOST,
            )
            Spacer(Modifier.weight(1f))
            Btn("打开实例目录", { model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
        }
        Spacer(Modifier.height(14.dp))
        Hint(Icons.Outlined.Info, "内存与 JVM 参数写入启动命令；若 Java 版本不匹配，启动时会按清单 javaVersion 自动补装。")
    }
}

// ---------------------------------------------------------------------------
// 联机
// ---------------------------------------------------------------------------

@Composable
fun MultiplayerPage(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    VScrollColumn(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
        Text("联机", color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
        Spacer(Modifier.height(3.dp))
        Text("当前版本使用离线账号，无法通过 Mojang 会话服务加入正版服务器。", color = C.tx3, fontSize = T.s115)
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.panel).border(1.dp, C.strokeInput, RoundedCornerShape(12.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Info, null, tint = C.warn, modifier = Modifier.size(16.dp))
                Text("离线模式", color = C.warn, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "离线账号使用用户名 + 离线 UUID 启动，适用于单人游戏、局域网联机和离线服务器。正版验证服务器会拒绝离线会话。",
                color = C.tx2,
                fontSize = T.s115,
                lineHeight = 18.sp,
            )
            Divider()
            Text("服务器列表", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
            Text("servers.dat 位于实例目录：${inst.gameDir.resolve("servers.dat")}", color = C.tx4, fontSize = T.s10, fontFamily = FontFamily.Monospace)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("打开实例目录", { model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
                Btn("打开 saves 目录", { model.openPath(inst.gameDir.resolve("saves")) }, icon = Icons.Outlined.Folder)
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.panel).border(1.dp, C.strokeInput, RoundedCornerShape(12.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("局域网联机", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
            Text(
                "在游戏内选择“对局域网开放”，同一网络下的其他玩家可通过“直接连接”输入房主的局域网地址加入。离线模式双方需使用一致的模组。",
                color = C.tx3,
                fontSize = T.s115,
                lineHeight = 18.sp,
            )
            Text("当前实例：${inst.name} · ${inst.versionId} · ${inst.loaderLabel}", color = C.tx4, fontSize = T.s10)
        }
    }
}

// ---------------------------------------------------------------------------
// 备注
// ---------------------------------------------------------------------------

@Composable
fun NotesPage(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var text by remember(inst.id, inst.notes) { mutableStateOf(inst.notes) }
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("备注", color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
            Text("${text.length} 字符", color = C.tx4, fontSize = T.s10)
            Spacer(Modifier.weight(1f))
            Btn(
                "保存备注",
                {
                    model.setNotes(text)
                    model.toast("备注已保存")
                },
                kind = BtnKind.PRIMARY,
                height = 32.dp,
                icon = Icons.Outlined.Save,
                fontSize = 12f,
            )
        }
        Spacer(Modifier.height(10.dp))
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = TextStyle(color = C.tx1, fontSize = T.s125, lineHeight = 20.sp),
            cursorBrush = SolidColor(C.acc),
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(C.panel)
                .border(1.dp, C.strokeInput, RoundedCornerShape(12.dp))
                .padding(14.dp),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) {
                        Text(
                            "记录这个实例的玩法、模组搭配、注意事项…\n\n例如：\n- 主要模组：Sodium / Iris / Lithium\n- 存档备份：每周日\n- 启动参数：-XX:+UseG1GC",
                            color = C.tx4,
                            fontSize = T.s125,
                            lineHeight = 20.sp,
                        )
                    }
                    inner()
                }
            },
        )
    }
}
