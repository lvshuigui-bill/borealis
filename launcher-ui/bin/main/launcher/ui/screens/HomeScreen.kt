package launcher.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.model.DetailTab
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.LauncherModel

@Composable
fun HomeScreen(state: State, model: LauncherModel) {
    Box(Modifier.fillMaxSize().background(C.bg)) {
        HomeWallpaper()
        val inst = state.selected
        if (inst == null) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("还没有实例", color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("创建一个实例开始游戏", color = C.tx3, fontSize = T.s13)
                Spacer(Modifier.height(18.dp))
                Btn("新建实例", { model.openWizard() }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Add, height = 42.dp)
            }
            return@Box
        }

        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.62f))
            BlockIcon(inst.icon, 72.dp, radius = 20.dp)
            Spacer(Modifier.height(14.dp))
            Text(inst.name, color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(inst.versionId, color = C.accSoft, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
                Text("·", color = C.tx4, fontSize = T.s13)
                Text(inst.loaderLabel, color = C.info, fontSize = T.s13)
                Text("·", color = C.tx4, fontSize = T.s13)
                val java = state.requiredJava
                if (java != null) {
                    Text("Java $java", color = C.tx2, fontSize = T.s13)
                    if (state.javaInstall != null) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = C.ok, modifier = Modifier.size(13.dp))
                        Text("就绪", color = C.ok, fontSize = T.s13)
                    } else {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = C.warn, modifier = Modifier.size(13.dp))
                        Text("未安装", color = C.warn, fontSize = T.s13)
                    }
                    Text("·", color = C.tx4, fontSize = T.s13)
                }
                Text("文件", color = C.tx2, fontSize = T.s13)
                if (state.installed) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = C.ok, modifier = Modifier.size(13.dp))
                    Text("校验通过", color = C.ok, fontSize = T.s13)
                } else {
                    Icon(Icons.Outlined.ErrorOutline, null, tint = C.warn, modifier = Modifier.size(13.dp))
                    Text("未下载", color = C.warn, fontSize = T.s13)
                }
            }
            Spacer(Modifier.height(5.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    "上次游玩 ${fmtDate(inst.lastPlayed)} · ${state.worldCounts[inst.id] ?: 0} 个世界 · 磁盘 ${fmtBytes(state.instanceSizes[inst.id] ?: 0L)}",
                    color = C.tx2,
                    fontSize = T.s12,
                )
                if (state.running?.instanceId == inst.id) {
                    Text("·", color = C.tx4, fontSize = T.s12)
                    RunningElapsed(state.running?.startedAt)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val updates = state.mods.filter { it.updateVersion != null }
                    if (updates.isNotEmpty() && !state.trayOpen) {
                        ModUpdatePill(updates, onManage = { model.openInstance(inst.id, DetailTab.MODS) })
                    }
                    if (state.mods.isEmpty() && state.installed && !state.trayOpen) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(C.elev.copy(alpha = .92f))
                                .border(1.dp, C.strokeInput, RoundedCornerShape(10.dp))
                                .clickable { model.openPage(Page.STORE) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.PlayCircle, null, tint = C.acc, modifier = Modifier.size(15.dp))
                            Text("还没有模组，去下载中心看看", color = C.tx2, fontSize = T.s115)
                            Icon(Icons.Outlined.ChevronRight, null, tint = C.tx4, modifier = Modifier.size(13.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("实例详情", { model.openInstance(inst.id) }, height = 34.dp, kind = BtnKind.SECONDARY, icon = Icons.Outlined.Folder)
                    Btn("启动游戏", { model.launch() }, height = 34.dp, kind = BtnKind.PRIMARY, icon = Icons.Outlined.PlayCircle)
                }
            }
        }
    }
}

@Composable
private fun RunningElapsed(startedAt: Long?) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }
    val sec = ((now - (startedAt ?: now)) / 1000).coerceAtLeast(0)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(C.ok))
        Text("运行中 %02d:%02d".format(sec / 60, sec % 60), color = C.ok, fontSize = T.s12, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModUpdatePill(updates: List<launcher.ui.model.ModEntry>, onManage: () -> Unit) {
    Row(
        Modifier
            .shadow(16.dp, RoundedCornerShape(11.dp))
            .clip(RoundedCornerShape(11.dp))
            .background(C.elev.copy(alpha = .96f))
            .border(1.dp, C.strokeStrong, RoundedCornerShape(11.dp))
            .clickable(onClick = onManage)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.WarningAmber, null, tint = C.warn, modifier = Modifier.size(15.dp))
        Text(
            "${updates.size} 个模组可更新（${updates.take(2).joinToString(" · ") { it.name }}${if (updates.size > 2) " 等" else ""}）",
            color = C.tx2,
            fontSize = T.s115,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("管理", color = C.accSoft, fontSize = T.s115, fontWeight = FontWeight.SemiBold)
        Icon(Icons.Outlined.ChevronRight, null, tint = C.accSoft, modifier = Modifier.size(12.dp))
    }
}

@Composable
private fun HomeWallpaper() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 黄昏天空
        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFF09111F),
                0.38f to Color(0xFF172846),
                0.62f to Color(0xFF3E4768),
                0.72f to Color(0xFF8A6472),
                0.80f to Color(0xFF3A3044),
                1f to Color(0xFF090D14),
            ),
            size = size,
        )

        // 低垂的落日与光晕
        val sun = Offset(w * 0.70f, h * 0.69f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFD9A0).copy(alpha = .30f), Color(0xFFFFB877).copy(alpha = .10f), Color.Transparent),
                center = sun,
                radius = w * 0.22f,
            ),
            radius = w * 0.22f,
            center = sun,
        )
        drawCircle(Color(0xFFFFD39A).copy(alpha = .92f), radius = w * 0.026f, center = sun)

        // 远山：阶梯状像素山脊
        fun ridge(baseY: Float, heights: List<Float>, color: Color) {
            val path = Path()
            path.moveTo(0f, baseY)
            var x = 0f
            val step = w / heights.size
            heights.forEachIndexed { i, hh ->
                val nx = if (i == heights.lastIndex) w else x + step
                path.lineTo(x, baseY - hh)
                path.lineTo(nx, baseY - hh)
                x = nx
            }
            path.lineTo(w, baseY)
            path.lineTo(w, h)
            path.lineTo(0f, h)
            path.close()
            drawPath(path, color)
        }
        ridge(
            h * 0.735f,
            listOf(h * 0.035f, h * 0.075f, h * 0.050f, h * 0.105f, h * 0.060f, h * 0.090f, h * 0.040f, h * 0.080f, h * 0.055f, h * 0.095f, h * 0.045f, h * 0.065f),
            Color(0xFF1A2946).copy(alpha = .92f),
        )
        ridge(
            h * 0.785f,
            listOf(h * 0.020f, h * 0.045f, h * 0.030f, h * 0.060f, h * 0.025f, h * 0.050f, h * 0.035f, h * 0.055f, h * 0.022f, h * 0.040f),
            Color(0xFF111D31),
        )

        // 地平线上的方块树
        fun tree(x: Float, baseY: Float, s: Float) {
            val trunk = Color(0xFF0A1320)
            val leaves = Color(0xFF173B33)
            val leafTop = Color(0xFF1D4A3E)
            drawRect(trunk, Offset(x, baseY - h * 0.050f * s), Size(w * 0.006f * s, h * 0.052f * s))
            drawRect(leaves, Offset(x - w * 0.012f * s, baseY - h * 0.072f * s), Size(w * 0.030f * s, h * 0.024f * s))
            drawRect(leafTop, Offset(x - w * 0.008f * s, baseY - h * 0.086f * s), Size(w * 0.022f * s, h * 0.016f * s))
            drawRect(leaves, Offset(x - w * 0.005f * s, baseY - h * 0.096f * s), Size(w * 0.016f * s, h * 0.012f * s))
        }
        tree(w * 0.14f, h * 0.785f, 1.0f)
        tree(w * 0.25f, h * 0.800f, 0.8f)
        tree(w * 0.47f, h * 0.785f, 1.1f)
        tree(w * 0.58f, h * 0.800f, 0.75f)
        tree(w * 0.86f, h * 0.795f, 0.95f)

        // 近景草地
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF16243A), Color(0xFF0A0F18))),
            topLeft = Offset(0f, h * 0.79f),
            size = Size(w, h * 0.21f),
        )
        drawRect(Color(0xFF2B4A3E).copy(alpha = .55f), topLeft = Offset(0f, h * 0.79f), size = Size(w, h * 0.004f))
        var gy = h * 0.825f
        var i = 0
        while (gy < h) {
            drawRect(Color(0xFF0E1828).copy(alpha = .55f), topLeft = Offset(0f, gy), size = Size(w, 1.2f))
            gy += h * (0.030f + (i % 3) * 0.008f)
            i++
        }
        // 少量草方块高光
        listOf(0.10f to 0.84f, 0.34f to 0.89f, 0.63f to 0.86f, 0.79f to 0.92f, 0.46f to 0.95f).forEach { (px, py) ->
            drawRect(Color(0xFF2E5A45).copy(alpha = .45f), topLeft = Offset(w * px, h * py), size = Size(w * 0.030f, h * 0.010f))
        }

        // scrim：任意壁纸下保证文字可读
        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFF0A0D13).copy(alpha = .28f),
                0.55f to Color(0xFF0A0D13).copy(alpha = .40f),
                1f to Color(0xFF0A0D13).copy(alpha = .90f),
            ),
            size = size,
        )
    }
}
