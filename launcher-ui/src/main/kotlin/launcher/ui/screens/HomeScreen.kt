package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.IconBtn
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.PopupMenu
import launcher.ui.design.ProgressBar
import launcher.ui.design.StatusDot
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.model.Instance
import launcher.ui.model.LaunchState
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.TaskStatus

// v4 工作台：全宽主卡 + 最近实例 / 下载 / 运行环境三列。启动始终是唯一主动作。
@Composable
fun HomeScreen(state: State, model: LauncherModel) {
    val inst = state.selected
    if (inst == null) {
        EmptyHome(state, model)
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxWidth < 900.dp
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HeroCard(inst, state, model, Modifier.fillMaxWidth().height(if (compact) 268.dp else 300.dp), compact)
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RecentCard(state, model, Modifier.weight(1f).fillMaxHeight())
                DownloadCard(state, model, Modifier.weight(1f).fillMaxHeight())
                EnvCard(inst, state, model, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun HeroCard(inst: Instance, state: State, model: LauncherModel, modifier: Modifier = Modifier, compact: Boolean) {
    var moreOpen by remember { mutableStateOf(false) }
    Row(
        modifier
            .clip(RoundedCornerShape(D.r16))
            .background(C.panel)
            .border(1.dp, C.line, RoundedCornerShape(D.r16)),
    ) {
        Column(Modifier.weight(1f).fillMaxHeight().padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("最近游玩", color = C.tx3, fontSize = T.s11, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Chip(if (state.installed) "文件就绪" else "文件未下载", if (state.installed) Tone.OK else Tone.WARN)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BlockIcon(inst.icon, if (compact) 56.dp else 64.dp, radius = 14.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        inst.name,
                        color = C.tx1,
                        fontSize = if (compact) 23.sp else 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-.4).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(inst.versionId, color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
                        Dot()
                        Text(inst.loaderLabel, color = C.tx2, fontSize = T.s12)
                        if (inst.loaderVersion != null) {
                            Dot()
                            Text(inst.loaderVersion, color = C.tx3, fontSize = T.s11)
                        }
                        Dot()
                        Text(state.installedMods.size.toString() + " 个模组", color = C.tx3, fontSize = T.s11)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(D.r12)).background(C.inset).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroStat(
                    Icons.Outlined.CheckCircle,
                    if (state.installed) "已校验" else "未下载",
                    if (state.installed) "今日" else "启动时补全",
                    Modifier.weight(1f),
                )
                VBar()
                HeroStat(
                    Icons.Outlined.Memory,
                    "Java " + (state.javaInstall?.major ?: state.requiredJava ?: "—").toString(),
                    if (state.javaInstall != null) "已就绪" else "未检测",
                    Modifier.weight(1f),
                )
                VBar()
                HeroStat(
                    Icons.Outlined.DateRange,
                    fmtDate(inst.lastPlayed),
                    if (inst.playSeconds > 0) "累计 " + playTime(inst.playSeconds) else "首次游玩",
                    Modifier.weight(1f),
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroPrimary(state, model)
                Btn(
                    "实例详情",
                    { model.openInstance(inst.id) },
                    kind = BtnKind.SECONDARY,
                    height = 44.dp,
                    icon = Icons.Outlined.Folder,
                )
                Box {
                    IconBtn(
                        Icons.Outlined.ExpandMore,
                        "更多操作",
                        { moreOpen = true },
                        bordered = true,
                        size = 44.dp,
                    )
                    PopupMenu(expanded = moreOpen, onDismiss = { moreOpen = false }, offset = androidx.compose.ui.unit.IntOffset(0, -196), width = 200.dp) {
                        MenuItem("打开游戏目录", { moreOpen = false; model.openInstanceFolder(inst) }, icon = Icons.Outlined.Folder)
                        MenuItem("复制启动命令", { moreOpen = false; model.copyLaunchCommand() }, icon = Icons.Outlined.Storage)
                        MenuDivider()
                        MenuItem("重新校验文件", { moreOpen = false; model.reverify() }, icon = Icons.Outlined.CheckCircle)
                    }
                }
            }
        }
        if (!compact) {
            Column(
                Modifier.width(320.dp).fillMaxHeight().background(C.panelSoft).padding(18.dp),
            ) {
                Text("游玩摘要", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(11.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryCell(if (inst.playSeconds > 0) playTime(inst.playSeconds) else "—", "累计游玩", Modifier.weight(1f))
                    SummaryCell((state.worldCounts[inst.id] ?: 0).toString(), "世界", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryCell(state.installedMods.size.toString(), "模组", Modifier.weight(1f))
                    SummaryCell(fmtBytes(state.instanceSizes[inst.id] ?: 0L), "磁盘", Modifier.weight(1f))
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Outlined.DateRange, null, tint = C.tx3, modifier = Modifier.size(13.dp))
                    Text(
                        "上次游玩 " + fmtDate(inst.lastPlayed),
                        color = C.tx3,
                        fontSize = T.s11,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(D.r10))
            .background(C.panel)
            .border(1.dp, C.line, RoundedCornerShape(D.r10))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(value, color = C.tx1, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(label, color = C.tx3, fontSize = 10.5.sp)
    }
}

@Composable
private fun HeroStat(icon: ImageVector, main: String, sub: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = C.tx3, modifier = Modifier.size(14.dp))
        Text(main, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(sub, color = C.tx3, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun VBar() {
    Box(Modifier.width(1.dp).height(16.dp).background(C.line))
}

@Composable
private fun Dot() {
    Box(Modifier.size(3.dp).clip(CircleShape).background(C.line3))
}

@Composable
private fun HeroPrimary(state: State, model: LauncherModel) {
    when (state.launchState) {
        LaunchState.S6_RUNNING -> Btn("停止游戏", { model.stopGame() }, kind = BtnKind.DANGER, height = 44.dp, icon = Icons.Filled.Stop)
        LaunchState.S0_NO_ACCOUNT -> Btn("登录并游玩", { model.openAddAccount() }, kind = BtnKind.PRIMARY, height = 44.dp, icon = Icons.Outlined.Person)
        LaunchState.S2_DOWNLOADING, LaunchState.S3_VERIFYING -> Btn(
            "准备游戏文件…",
            { model.setTrayOpen(true) },
            kind = BtnKind.PRIMARY,
            height = 44.dp,
            icon = Icons.Outlined.Storage,
        )
        LaunchState.S4_MISSING_JAVA -> Btn(
            "下载 Java " + (state.requiredJava ?: "").toString() + " 并启动",
            { model.launch() },
            kind = BtnKind.PRIMARY,
            height = 44.dp,
            icon = Icons.Outlined.Memory,
        )
        LaunchState.S7_CRASHED -> Btn("重试启动", { model.retryLaunch() }, kind = BtnKind.DANGER, height = 44.dp, icon = Icons.Filled.PlayArrow)
        else -> Btn("启动游戏", { model.launch() }, kind = BtnKind.PRIMARY, height = 44.dp, icon = Icons.Filled.PlayArrow)
    }
}

@Composable
private fun RecentCard(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    SurfaceCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("最近实例", color = C.tx1, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextAction("全部", { model.openPage(Page.INSTANCES) }, tint = C.acc)
        }
        Spacer(Modifier.height(8.dp))
        state.instances.sortedByDescending { it.lastPlayed ?: 0L }.take(4).forEach { i ->
            val on = i.id == state.selectedId
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(D.r8))
                    .background(if (on) C.accBg else Color.Transparent)
                    .clickable { model.selectInstance(i.id) }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                BlockIcon(i.icon, 24.dp, radius = 6.dp)
                Column(Modifier.weight(1f)) {
                    Text(i.name, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(i.versionId + " · " + i.loaderLabel, color = C.tx3, fontSize = 10.sp, maxLines = 1)
                }
                Text(fmtDate(i.lastPlayed), color = C.tx4, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.surface3))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                state.instances.size.toString() + " 个实例 · " + fmtBytes(state.instanceSizes.values.sum()),
                color = C.tx3,
                fontSize = T.s11,
            )
            Spacer(Modifier.weight(1f))
            TextAction("管理实例", { model.openPage(Page.INSTANCES) }, tint = C.acc)
        }
    }
}

@Composable
private fun DownloadCard(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    SurfaceCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("下载", color = C.tx1, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            if (state.tasks.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Chip(state.tasks.size.toString(), Tone.ACC)
            }
            Spacer(Modifier.weight(1f))
            TextAction("查看全部", { model.setTrayOpen(true) }, tint = C.acc)
        }
        Spacer(Modifier.height(12.dp))
        val active = state.tasks.filter { it.status == TaskStatus.RUNNING || it.status == TaskStatus.VERIFYING }
        val shown = if (active.isEmpty()) state.tasks else active
        if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("暂无下载任务", color = C.tx3, fontSize = T.s11)
            }
        } else {
            shown.take(2).forEach { task ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(D.r10)).background(C.inset).padding(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(task.title, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            if (task.progress != null) (task.progress * 100).toInt().toString() + "%" else "排队中",
                            color = C.tx3,
                            fontSize = 10.sp,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ProgressBar(task.progress ?: 0f, height = 4.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(task.subtitle, color = C.tx3, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.surface3))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "并发 " + state.settings.downloadConcurrency + " · 目标 " + (state.selected?.name ?: "—"),
                color = C.tx3,
                fontSize = T.s11,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextAction("下载设置", { model.openPage(Page.SETTINGS) }, tint = C.acc)
        }
    }
}

@Composable
private fun EnvCard(inst: Instance, state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    SurfaceCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("运行环境", color = C.tx1, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextAction("管理", { model.openPage(Page.SETTINGS) }, tint = C.acc)
        }
        Spacer(Modifier.height(6.dp))
        EnvRow(Icons.Outlined.Memory, "Java 运行时", state.javaInstall?.let { "Java " + it.major } ?: "未检测")
        EnvRow(Icons.Outlined.Storage, "分配内存", (inst.memoryMb / 1024).toString() + " GB")
        EnvRow(Icons.Outlined.Folder, "实例磁盘", fmtBytes(state.instanceSizes[inst.id] ?: 0L))
        EnvRow(
            Icons.Outlined.CheckCircle,
            "文件完整性",
            if (state.installed) "全部校验通过" else "待下载",
            if (state.installed) C.ok else C.warn,
        )
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.surface3))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("~/.mc-launcher", color = C.tx3, fontSize = T.s11, modifier = Modifier.weight(1f))
            TextAction("打开目录", { model.openInstanceFolder(inst) }, tint = C.acc)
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
        Text(key, color = C.tx2, fontSize = T.s12, modifier = Modifier.weight(1f))
        Text(value, color = valueColor, fontSize = T.s12, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(C.surface3))
}

@Composable
private fun EmptyHome(state: State, model: LauncherModel) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(C.inset),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Add, null, tint = C.tx3, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("还没有实例", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("创建第一个世界，或从整合包导入", color = C.tx3, fontSize = T.s12)
            Spacer(Modifier.height(16.dp))
            Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, height = 40.dp, icon = Icons.Outlined.Add)
        }
    }
}

private fun playTime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return when {
        h > 0 -> h.toString() + "h " + m.toString() + "m"
        m > 0 -> m.toString() + "m"
        else -> seconds.toString() + "s"
    }
}
