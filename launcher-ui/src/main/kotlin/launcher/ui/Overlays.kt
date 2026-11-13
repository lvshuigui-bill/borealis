package launcher.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.DialogFooter
import launcher.ui.design.DialogHeader
import launcher.ui.design.IconBtn
import launcher.ui.design.Modal
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.model.State

@Composable
fun GlobalDialogs(state: State, model: LauncherModel) {
    state.crash?.let { crash ->
        Modal(onDismiss = { model.dismissCrash() }, width = 640.dp) {
            DialogHeader(
                title = "游戏启动失败",
                subtitle = "退出码 ${crash.exitCode} · 日志已保存到 ${crash.logFile.fileName}",
                onClose = { model.dismissCrash() },
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.ErrorOutline, null, tint = C.err, modifier = Modifier.size(16.dp))
                Text("stderr 尾部 / 异常堆栈", color = C.err, fontSize = T.s115, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Chip("退出码 ${crash.exitCode}", Tone.ERR)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .heightIn(max = 280.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(C.inset)
                    .border(1.dp, C.strokeInput, RoundedCornerShape(9.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(11.dp),
            ) {
                if (crash.lines.isEmpty()) {
                    Text("没有捕获到 stderr 输出，请查看完整日志文件。", color = C.tx3, fontSize = T.s11)
                }
                crash.lines.forEach { line ->
                    Text(
                        line.text,
                        color = if (line.level == "ERROR") Color(0xFFFF9B93) else C.tx2,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 16.sp,
                    )
                }
            }
            Text(
                "日志：${crash.logFile}",
                color = C.tx4,
                fontSize = T.s10,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
            DialogFooter {
                Btn("导出日志 zip", { model.exportCrashZip() }, icon = Icons.Outlined.Description)
                Btn("打开日志目录", { model.openLogFolder() }, icon = Icons.Outlined.Folder)
                Spacer(Modifier.weight(1f))
                Btn("查看完整日志", { model.viewConsoleFromCrash() }, icon = Icons.Outlined.Description, kind = BtnKind.GHOST)
                Btn("重试启动", { model.retryLaunch() }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Refresh)
            }
        }
    }

    state.renameInstance?.let { inst ->
        Modal(onDismiss = { model.closeRename() }, width = 430.dp) {
            DialogHeader("重命名实例", "只修改显示名称，实例目录保持不变", onClose = { model.closeRename() })
            Column(Modifier.padding(horizontal = 18.dp)) {
                DialogField("名称", state.editName, { model.setEditName(it) }, placeholder = "例如：生存主实例")
                Spacer(Modifier.height(8.dp))
                Text("目录：${inst.dir}", color = C.tx4, fontSize = T.s10, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DialogFooter {
                Spacer(Modifier.weight(1f))
                Btn("取消", { model.closeRename() }, kind = BtnKind.GHOST)
                Btn("保存", { model.confirmRename() }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Check)
            }
        }
    }

    state.confirmDeleteInstance?.let { inst ->
        Modal(onDismiss = { model.closeDelete() }, width = 470.dp) {
            DialogHeader("删除实例？", null, onClose = { model.closeDelete() })
            Row(
                Modifier.padding(horizontal = 18.dp).fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.WarningAmber, null, tint = C.warn, modifier = Modifier.size(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        "将删除「${inst.name}」的实例目录（模组、存档、配置、日志）。共享的 libraries / assets / versions 不会删除。",
                        color = C.tx2,
                        fontSize = T.s12,
                        lineHeight = 19.sp,
                    )
                    Text(inst.dir, color = C.tx4, fontSize = T.s10, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            DialogFooter {
                Spacer(Modifier.weight(1f))
                Btn("取消", { model.closeDelete() }, kind = BtnKind.GHOST)
                Btn("删除实例", { model.confirmDelete() }, kind = BtnKind.DANGER)
            }
        }
    }

    if (state.addAccountOpen) {
        Modal(onDismiss = { model.closeAddAccount() }, width = 430.dp) {
            DialogHeader("添加离线账号", "离线模式：使用自定义用户名启动，不连接 Mojang 账号系统", onClose = { model.closeAddAccount() })
            Column(Modifier.padding(horizontal = 18.dp)) {
                DialogField("用户名", state.editAccountName, { model.setNewAccountName(it) }, placeholder = "1–16 个字符")
                Spacer(Modifier.height(9.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(C.inset).padding(9.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Outlined.Info, null, tint = C.info, modifier = Modifier.size(14.dp))
                    Text(
                        "离线账号无法加入正版服务器。微软 OAuth 登录需要注册应用，将在后续版本提供。",
                        color = C.tx3,
                        fontSize = T.s11,
                        lineHeight = 17.sp,
                    )
                }
            }
            DialogFooter {
                Spacer(Modifier.weight(1f))
                Btn("取消", { model.closeAddAccount() }, kind = BtnKind.GHOST)
                Btn("添加", { model.addOfflineAccount() }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Check)
            }
        }
    }

    if (state.aboutOpen) {
        Modal(onDismiss = { model.closeAbout() }, width = 500.dp) {
            DialogHeader("关于 Minecraft 启动器", "v0.1 · Kotlin + Compose Multiplatform", onClose = { model.closeAbout() })
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoRow("数据目录", modelDataDir())
                InfoRow("版本清单", "Mojang piston-meta")
                InfoRow("内容来源", "Modrinth 官方 API")
                InfoRow("JRE", "Eclipse Temurin（GPLv2 + CPE）")
                Spacer(Modifier.height(4.dp))
                Text(
                    "本启动器为学习/自用项目，不包含 Mojang 官方资源；游戏资源在首次启动时按官方清单下载并逐文件 SHA-1 校验。",
                    color = C.tx3,
                    fontSize = T.s11,
                    lineHeight = 17.sp,
                )
            }
            DialogFooter {
                Spacer(Modifier.weight(1f))
                Btn("打开数据目录", { model.openDataFolder() }, icon = Icons.Outlined.Folder)
                Btn("关闭", { model.closeAbout() }, kind = BtnKind.PRIMARY)
            }
        }
    }
}

private fun modelDataDir(): String = launcher.core.LauncherPaths.dataDir().toString()

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = C.tx4, fontSize = T.s115, modifier = Modifier.width(84.dp))
        Text(value, color = C.tx2, fontSize = T.s115, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun DialogField(label: String, value: String, onValueChange: (String) -> Unit, placeholder: String = "") {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = C.tx3, fontSize = T.s11, letterSpacing = 0.6.sp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = C.tx1, fontSize = T.s125),
            cursorBrush = SolidColor(C.acc),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(C.inset)
                .border(1.dp, C.strokeInput, RoundedCornerShape(9.dp))
                .padding(horizontal = 11.dp, vertical = 10.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(placeholder, color = C.tx4, fontSize = T.s125)
                    inner()
                }
            },
        )
    }
}

@Composable
fun Toast(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .shadow(20.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(C.elev)
            .border(1.dp, C.strokeStrong, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(Icons.Outlined.Info, null, tint = C.acc, modifier = Modifier.size(15.dp))
        Text(text, color = C.tx1, fontSize = T.s12, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ErrorBar(text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .width(620.dp)
            .shadow(20.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(C.elev)
            .border(1.dp, C.err.copy(alpha = .5f), RoundedCornerShape(12.dp))
            .padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(Icons.Outlined.ErrorOutline, null, tint = C.err, modifier = Modifier.size(16.dp))
        Text(text, color = C.tx1, fontSize = T.s115, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        IconBtn(Icons.Outlined.Close, "关闭", onDismiss, size = 24.dp, tint = C.tx3, iconSize = 13.dp)
    }
}
