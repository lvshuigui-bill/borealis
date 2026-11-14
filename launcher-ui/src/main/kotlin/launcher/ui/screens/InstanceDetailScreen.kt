package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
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
import launcher.ui.design.IconBtn
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.model.DetailTab
import launcher.ui.model.State

private fun tabIcon(tab: DetailTab): ImageVector = when (tab) {
    DetailTab.MODS -> Icons.Outlined.Layers
    DetailTab.VERSIONS -> Icons.Outlined.Label
    DetailTab.FILES -> Icons.Outlined.Storage
    DetailTab.GAME_SETTINGS -> Icons.Outlined.Tune
    DetailTab.MULTIPLAYER -> Icons.Outlined.Group
    DetailTab.NOTES -> Icons.Outlined.Description
}

@Composable
fun InstanceDetailScreen(state: State, model: LauncherModel) {
    val inst = state.selected
    if (inst == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("实例不存在", color = C.tx3, fontSize = T.s13)
        }
        return
    }
    var compactSidebar by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(78.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF101A31), Color(0xFF0B1222)),
                    ),
                )
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            IconBtn(
                Icons.Outlined.ChevronLeft,
                "返回",
                { model.backToInstances() },
                tint = C.tx2,
                size = 34.dp,
                bordered = true,
                iconSize = 17.dp,
            )
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Color.White.copy(alpha = .045f))
                    .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                BlockIcon(inst.icon, 40.dp, radius = 10.dp)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("实例 / ${inst.name}", color = C.tx4, fontSize = 9.5.sp, letterSpacing = .5.sp)
                    IconBtn(Icons.Outlined.Edit, "重命名", { model.requestRename(inst) }, size = 20.dp, tint = C.tx4, iconSize = 11.dp)
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        inst.name,
                        color = C.tx1,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(inst.versionId, color = C.accSoft, fontSize = T.s11, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                    Chip(inst.loaderLabel, if (inst.loader.name == "VANILLA") Tone.DIM else Tone.INFO)
                    if (state.running?.instanceId == inst.id) Chip("运行中", Tone.OK)
                }
            }
            Btn("重新校验", { model.reverify() }, kind = BtnKind.SECONDARY, height = 36.dp, icon = Icons.Outlined.Refresh, fontSize = 11.5f)
            IconBtn(Icons.Outlined.Folder, "打开目录", { model.openInstanceFolder(inst) }, bordered = true, size = 36.dp, iconSize = 16.dp)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, C.acc.copy(alpha = .4f), Color.Transparent))),
        )
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .width(194.dp)
                    .fillMaxHeight()
                    .onSizeChanged { compactSidebar = it.height < 420 }
                    .background(C.panel.copy(alpha = .42f))
                    .border(width = 0.dp, color = Color.Transparent)
                    .padding(horizontal = 11.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    "INSTANCE / 实例导航",
                    color = C.tx4,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.padding(start = 11.dp, bottom = 8.dp),
                )
                DetailTab.entries.forEach { tab ->
                    val on = state.detailTab == tab
                    val interaction = remember { MutableInteractionSource() }
                    val hovered by interaction.collectIsHoveredAsState()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(if (compactSidebar) 38.dp else 42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                when {
                                    on -> Brush.horizontalGradient(listOf(C.accBgStrong, C.accBg.copy(alpha = .3f)))
                                    hovered -> SolidColor(C.hover.copy(alpha = .6f))
                                    else -> SolidColor(Color.Transparent)
                                },
                            )
                            .border(1.dp, if (on) C.acc.copy(alpha = .2f) else Color.Transparent, RoundedCornerShape(11.dp))
                            .clickable(interactionSource = interaction, indication = null) { model.selectDetailTab(tab) }
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(tabIcon(tab), null, tint = if (on) C.cyanSoft else C.tx3, modifier = Modifier.size(16.dp))
                        Text(
                            tab.label,
                            color = if (on) C.tx1 else C.tx2,
                            fontSize = T.s12,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
                        when (tab) {
                            DetailTab.MODS -> if (state.mods.isNotEmpty()) {
                                Text("${state.mods.size}", color = if (on) C.accSoft else C.tx4, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                            }
                            DetailTab.FILES -> if (state.installed) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(C.ok))
                            }
                            else -> Unit
                        }
                    }
                }
                if (!compactSidebar) {
                Spacer(Modifier.weight(1f))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(C.inset.copy(alpha = .62f))
                        .border(1.dp, C.strokeInput, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text("运行环境", color = C.tx4, fontSize = 8.5.sp, letterSpacing = 1.2.sp)
                    MiniStatus("Java", state.javaInstall?.major?.let { "Java $it" } ?: "未安装", state.javaInstall != null)
                    MiniStatus("文件", if (state.installed) "已校验" else "未下载", state.installed)
                    MiniStatus("模组", "${state.installedMods.size} 个启用", true)
                }
                }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = .055f)))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (state.detailTab) {
                    DetailTab.MODS -> ModsPage(state, model)
                    DetailTab.VERSIONS -> VersionsPage(state, model)
                    DetailTab.FILES -> FilesPage(state, model)
                    DetailTab.GAME_SETTINGS -> GameSettingsPage(state, model)
                    DetailTab.MULTIPLAYER -> MultiplayerPage(state, model)
                    DetailTab.NOTES -> NotesPage(state, model)
                }
            }
        }
    }
}

@Composable
private fun MiniStatus(label: String, value: String, ok: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (ok) C.ok else C.warn))
        Text(label, color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.width(38.dp))
        Text(value, color = if (ok) C.tx2 else C.warn, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
