package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.ProgressBar
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.design.fmtPlayTime
import launcher.ui.model.*
import launcher.ui.model.Instance
import launcher.ui.model.LaunchState
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.TaskStatus

@Composable
fun HomeScreen(state: State, model: LauncherModel) {
    val inst = state.selected
    if (inst == null) {
        EmptyHome(model)
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 900.dp
        Column(
            Modifier.fillMaxSize().padding(horizontal = D.pageH, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HeroCard(inst, state, model, Modifier.fillMaxWidth().height(304.dp), wide)
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RecentCard(state, model, Modifier.weight(1f).fillMaxHeight())
                DownloadCard(state, model, Modifier.weight(1f).fillMaxHeight())
                if (wide) EnvCard(inst, state, model, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun HeroCard(inst: Instance, state: State, model: LauncherModel, modifier: Modifier = Modifier, wide: Boolean) {
    var more by remember { mutableStateOf(false) }
    SurfaceCard(modifier, padding = 0.dp) {
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawBehind {
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFEDF3FF), Color(0x00EDF3FF)),
                                center = Offset(size.width * 1.02f, -size.height * .28f),
                                radius = 620.dp.toPx(),
                            ),
                        )
                    }
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("最近游玩", color = C.tx3, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .3.sp)
                    Spacer(Modifier.weight(1f))
                    if (state.installed) Chip("文件就绪", Tone.OK, dot = true) else Chip("文件未下载", Tone.WARN, dot = true)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    BlockIcon(inst.icon, 66.dp, radius = 14.dp)
                    Column(Modifier.weight(1f)) {
                        Text(inst.name, color = C.tx1, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(inst.versionId, color = C.tx2, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            MetaDot()
                            Text(inst.loaderLabel + (inst.loaderVersion?.let { " " + it } ?: ""), color = C.tx2, fontSize = 12.5.sp)
                            MetaDot()
                            Text(state.javaInstall?.let { "Java " + it.major } ?: "Java 未检测", color = C.tx2, fontSize = 12.5.sp)
                            MetaDot()
                            Text(state.installedMods.size.toString() + " 个模组", color = C.tx3, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(D.r10)).background(C.surface2).border(1.dp, C.line, RoundedCornerShape(D.r10)).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeroStat(Icons.Outlined.Shield, if (state.installed) "已校验" else "未下载", if (state.installed) "启动前复验" else "启动时补全", Modifier.weight(1f))
                    StaticBar()
                    HeroStat(Icons.Outlined.Memory, state.javaInstall?.let { "Java " + it.major } ?: "Java —", if (state.javaInstall != null) "已就绪" else "未检测", Modifier.weight(1f))
                    StaticBar()
                    HeroStat(Icons.Outlined.Schedule, fmtDate(inst.lastPlayed), if (inst.playSeconds > 0) fmtPlayTime(inst.playSeconds) else "首次游玩", Modifier.weight(1f))
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroPrimary(state, model)
                    Btn("实例详情", { model.openInstance(inst.id) }, kind = BtnKind.SECONDARY, height = 40.dp, icon = Icons.Outlined.Folder)
                    Box {
                        IconBtn(Icons.Outlined.ExpandMore, "更多操作", { more = true }, bordered = true, size = 40.dp)
                        PopupMenu(expanded = more, onDismiss = { more = false }, offset = IntOffset(0, -196), width = 190.dp) {
                            MenuItem("打开游戏目录", { more = false; model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
                            MenuItem("复制启动命令", { more = false; model.copyLaunchCommand() }, icon = Icons.Outlined.Storage)
                            MenuDivider()
                            MenuItem("重新校验文件", { more = false; model.reverify() }, icon = Icons.Outlined.CheckCircle)
                        }
                    }
                }
            }
            if (wide) {
                Column(
                    Modifier
                        .width(320.dp)
                        .fillMaxHeight()
                        .background(C.surface2)
                        .drawBehind {
                            drawLine(C.line, Offset(0f, 0f), Offset(0f, size.height), 1.dp.toPx())
                        }
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                ) {
                    Text("游玩摘要", color = C.tx2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(11.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SummaryCell(if (inst.playSeconds > 0) fmtPlayTime(inst.playSeconds) else "—", "累计游玩", Modifier.weight(1f))
                        SummaryCell((state.worldCounts[inst.id] ?: 0).toString(), "世界", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SummaryCell(state.installedMods.size.toString(), "模组", Modifier.weight(1f))
                        SummaryCell(fmtBytes(state.instanceSizes[inst.id] ?: 0L), "磁盘", Modifier.weight(1f))
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.fillMaxWidth().drawBehind { drawLine(C.line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }.padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(Icons.Outlined.Folder, null, tint = C.tx3, modifier = Modifier.size(13.dp))
                        Text(
                            if (inst.lastPlayed != null) "上次游玩 " + fmtDate(inst.lastPlayed) + " · 存档完整" else "创建后还没有启动记录",
                            color = C.tx3,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStat(icon: ImageVector, main: String, sub: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Icon(icon, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        Text(main, color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("· " + sub, color = C.tx3, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StaticBar() {
    Box(Modifier.width(1.dp).height(16.dp).background(C.line))
}

@Composable
private fun MetaDot() {
    Box(Modifier.size(3.dp).clip(RoundedCornerShape(2.dp)).background(C.line3))
}

@Composable
private fun HeroPrimary(state: State, model: LauncherModel) {
    when (state.launchState) {
        LaunchState.S6_RUNNING -> Btn("停止游戏", { model.stopGame() }, kind = BtnKind.DANGER, height = 40.dp, icon = Icons.Filled.Stop)
        LaunchState.S0_NO_ACCOUNT -> Btn("登录并游玩", { model.openAddAccount() }, kind = BtnKind.PRIMARY, height = 40.dp, icon = Icons.Outlined.Person)
        LaunchState.S2_DOWNLOADING, LaunchState.S3_VERIFYING -> Btn("准备游戏文件…", { model.setTrayOpen(true) }, kind = BtnKind.PROGRESS, height = 40.dp, icon = Icons.Outlined.Download, progress = state.busy?.percent)
        LaunchState.S4_MISSING_JAVA -> Btn("下载 Java 并启动", { model.launch() }, kind = BtnKind.PRIMARY, height = 40.dp, icon = Icons.Outlined.Memory)
        LaunchState.S7_CRASHED -> Btn("重试启动", { model.retryLaunch() }, kind = BtnKind.DANGER_SOFT, height = 40.dp, icon = Icons.Filled.PlayArrow)
        else -> Btn("启动游戏", { model.launch() }, kind = BtnKind.PRIMARY, height = 40.dp, icon = Icons.Filled.PlayArrow)
    }
}

@Composable
private fun SummaryCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(D.r10)).background(C.surface).border(1.dp, C.line, RoundedCornerShape(D.r10)).padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(value, color = C.tx1, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, color = C.tx3, fontSize = 10.5.sp)
    }
}

@Composable
private fun RecentCard(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    SurfaceCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("最近实例", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextAction("全部", { model.openPage(Page.INSTANCES) })
        }
        Spacer(Modifier.height(8.dp))
        state.instances.sortedByDescending { it.lastPlayed ?: 0L }.take(4).forEach { i ->
            val on = i.id == state.selectedId
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(D.r8))
                    .background(if (on) C.blue50 else Color.Transparent)
                    .pointerInput(i.id) { detectTapGestures { model.selectInstance(i.id) } }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                BlockIcon(i.icon, 26.dp, radius = 7.dp)
                Column(Modifier.weight(1f)) {
                    Text(i.name, color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(i.versionId + " · " + i.loaderLabel, color = C.tx3, fontSize = 10.5.sp, maxLines = 1)
                }
                Text(fmtDate(i.lastPlayed), color = C.tx4, fontSize = 10.5.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Divider(Modifier.padding(vertical = 10.dp), color = C.surface3)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(state.instances.size.toString() + " 个实例 · " + fmtBytes(state.instanceSizes.values.sum()), color = C.tx3, fontSize = 11.5.sp)
            Spacer(Modifier.weight(1f))
            TextAction("管理实例", { model.openPage(Page.INSTANCES) })
        }
    }
}

@Composable
private fun DownloadCard(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    SurfaceCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("下载", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (state.tasks.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Chip(state.tasks.size.toString(), Tone.BLUE)
            }
            Spacer(Modifier.weight(1f))
            TextAction("查看全部", { model.setTrayOpen(true) })
        }
        Spacer(Modifier.height(11.dp))
        val active = state.tasks.filter { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
        val shown = if (active.isEmpty()) state.tasks else active
        if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Outlined.Download, null, tint = C.tx4, modifier = Modifier.size(18.dp))
                    Text("暂无下载任务", color = C.tx3, fontSize = 11.sp)
                }
            }
        } else {
            shown.take(2).forEach { task ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(D.r9)).background(C.surface2).border(1.dp, C.line, RoundedCornerShape(D.r9)).padding(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(task.title, color = C.tx1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            if (task.progress != null && task.status != TaskStatus.RUNNING) (task.progress * 100).toInt().toString() + "%" else if (task.status == TaskStatus.RUNNING) (task.progress?.let { (it * 100).toInt().toString() + "%" } ?: "下载中") else "排队中",
                            color = C.tx3,
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    ProgressBar(task.progress ?: 0f, height = 4.dp)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(task.subtitle, color = C.tx3, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(if (task.progress != null) (task.progress * 100).toInt().toString() + "%" else "—", color = C.tx3, fontSize = 10.5.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        Divider(Modifier.padding(vertical = 10.dp), color = C.surface3)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "并发 " + state.settings.downloadConcurrency + " · 目标 " + (state.selected?.name ?: "—"),
                color = C.tx3,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextAction("下载设置", { model.openPage(Page.SETTINGS) })
        }
    }
}

@Composable
private fun EnvCard(inst: Instance, state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    SurfaceCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("运行环境", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextAction("管理", { model.openPage(Page.SETTINGS) })
        }
        Spacer(Modifier.height(8.dp))
        EnvRow(
            Icons.Outlined.Memory,
            "Java 运行时",
            state.javaInstall?.let { "Java " + it.major + " · " + (if (it.source == launcher.jre.JavaInstall.Source.POOL) "已托管" else "系统") } ?: "未检测",
        )
        EnvRow(Icons.Outlined.Storage, "分配内存", (inst.memoryMb / 1024).toString() + " GB")
        EnvRow(Icons.Outlined.Folder, "实例磁盘", fmtBytes(state.instanceSizes[inst.id] ?: 0L))
        EnvRow(Icons.Outlined.Shield, "文件完整性", if (state.installed) "全部校验通过" else "待下载", if (state.installed) C.ok else C.warn)
        EnvRow(Icons.Outlined.CheckCircle, "上次校验", "启动前自动校验", C.tx3)
        Spacer(Modifier.weight(1f))
        Divider(Modifier.padding(vertical = 10.dp), color = C.surface3)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("~/.mc-launcher", color = C.tx3, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
            TextAction("打开目录", { model.openInstanceFolder(inst) })
        }
    }
}

@Composable
private fun EnvRow(icon: ImageVector, key: String, value: String, valueColor: Color = C.tx1) {
    Row(
        Modifier.fillMaxWidth().height(38.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(icon, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        Text(key, color = C.tx2, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = valueColor, fontSize = 12.sp, fontWeight = if (valueColor == C.tx1) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Divider(color = C.surface3)
}

@Composable
private fun EmptyHome(model: LauncherModel) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(D.r14)).background(C.surface3), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Add, null, tint = C.tx3, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("还没有实例", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("创建第一个世界，启动器会处理下载与校验", color = C.tx3, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))
            Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 40.dp, icon = Icons.Outlined.Add)
        }
    }
}
