package launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.DialogHeader
import launcher.ui.design.Modal
import launcher.ui.design.SearchField
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.model.*
import launcher.ui.model.State

@Composable
fun Toast(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .shadow(16.dp, RoundedCornerShape(D.r10), ambientColor = C.shadowPop, spotColor = C.shadowPop)
            .clip(RoundedCornerShape(D.r10))
            .background(C.surface)
            .border(1.dp, C.line, RoundedCornerShape(D.r10))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(C.ok))
        Text(text, color = C.tx2, fontSize = 11.5.sp)
    }
}

@Composable
fun ErrorBar(text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .width(560.dp)
            .shadow(16.dp, RoundedCornerShape(D.r10), ambientColor = C.shadowPop, spotColor = C.shadowPop)
            .clip(RoundedCornerShape(D.r10))
            .background(C.surface)
            .border(1.dp, Color(0xFFF2C9C9), RoundedCornerShape(D.r10))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.WarningAmber, null, tint = C.err, modifier = Modifier.size(16.dp))
        Text(text, color = C.err, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Btn("关闭", onDismiss, kind = BtnKind.GHOST, height = 28.dp, fontSize = 11f)
    }
}

@Composable
fun GlobalDialogs(state: State, model: LauncherModel) {
    state.renameInstance?.let {
        Modal(onDismiss = { model.closeRename() }, width = 420.dp) {
            DialogHeader("重命名实例", "只改变显示名称，不影响游戏目录", onClose = { model.closeRename() })
            Column(Modifier.padding(horizontal = 22.dp)) {
                SearchField(state.editName, { model.setEditName(it) }, "实例名称", Modifier.fillMaxWidth(), height = 38.dp)
            }
            Row(Modifier.fillMaxWidth().padding(22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.weight(1f))
                Btn("取消", { model.closeRename() }, kind = BtnKind.SECONDARY)
                Btn("保存", { model.confirmRename() }, kind = BtnKind.PRIMARY)
            }
        }
    }
    state.confirmDeleteInstance?.let { inst ->
        Modal(onDismiss = { model.closeDelete() }, width = 420.dp) {
            DialogHeader("删除实例", "此操作不可撤销：" + inst.name)
            Text(
                "游戏目录与模组文件会一并删除，共享的游戏版本文件不受影响。",
                color = C.tx3,
                fontSize = 11.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 22.dp),
            )
            Row(Modifier.fillMaxWidth().padding(22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.weight(1f))
                Btn("取消", { model.closeDelete() }, kind = BtnKind.SECONDARY)
                Btn("删除", { model.confirmDelete() }, kind = BtnKind.DANGER, icon = Icons.Outlined.DeleteOutline)
            }
        }
    }
    if (state.addAccountOpen) {
        Modal(onDismiss = { model.closeAddAccount() }, width = 420.dp) {
            DialogHeader("添加离线账号", "离线账号只在本机生效，可随时切换", onClose = { model.closeAddAccount() })
            Column(Modifier.padding(horizontal = 22.dp)) {
                SearchField(state.editAccountName, { model.setNewAccountName(it) }, "玩家名（3–16 个字符）", Modifier.fillMaxWidth(), height = 38.dp)
            }
            Row(Modifier.fillMaxWidth().padding(22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(Modifier.weight(1f))
                Btn("取消", { model.closeAddAccount() }, kind = BtnKind.SECONDARY)
                Btn("添加", { model.addOfflineAccount() }, kind = BtnKind.PRIMARY)
            }
        }
    }
    if (state.aboutOpen) {
        Modal(onDismiss = { model.closeAbout() }, width = 460.dp) {
            DialogHeader("关于 Aurora", "Minecraft 启动器 · v0.4.0", onClose = { model.closeAbout() })
            Column(Modifier.padding(horizontal = 22.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "使用 Kotlin + Compose Desktop 构建，支持原版与 Fabric 实例、Modrinth 内容安装与离线账号。",
                    color = C.tx2,
                    fontSize = 11.5.sp,
                    lineHeight = 18.sp,
                )
                Text("数据目录：~/.mc-launcher", color = C.tx3, fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth().padding(22.dp)) {
                Spacer(Modifier.weight(1f))
                Btn("打开数据目录", { model.openDataFolder() }, kind = BtnKind.SECONDARY)
                Btn("关闭", { model.closeAbout() }, kind = BtnKind.PRIMARY)
            }
        }
    }
    state.crash?.let { crash ->
        Modal(onDismiss = { model.dismissCrash() }, width = 560.dp) {
            DialogHeader("启动失败", "退出码 " + crash.exitCode + " · 查看日志定位原因")
            Column(Modifier.padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("游戏进程退出", Tone.ERR, dot = true)
                    Chip("exit " + crash.exitCode, Tone.GRAY)
                }
                Text(
                    "启动器已保留完整日志。可以先查看控制台，或导出崩溃包用于排查。",
                    color = C.tx3,
                    fontSize = 11.5.sp,
                    lineHeight = 18.sp,
                )
            }
            Row(Modifier.fillMaxWidth().padding(22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("打开日志目录", { model.openLogFolder() }, kind = BtnKind.SECONDARY)
                Spacer(Modifier.weight(1f))
                Btn("查看控制台", { model.viewConsoleFromCrash() }, kind = BtnKind.SECONDARY, icon = Icons.Outlined.Terminal)
                Btn("重新启动", { model.retryLaunch() }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Refresh)
            }
        }
    }
}
