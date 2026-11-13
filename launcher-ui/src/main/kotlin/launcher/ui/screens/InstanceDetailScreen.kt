package launcher.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().height(54.dp).background(C.panel).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconBtn(Icons.Outlined.ChevronLeft, "返回", { model.backToInstances() }, tint = C.tx2)
            BlockIcon(inst.icon, 34.dp, radius = 9.dp)
            Text(inst.name, color = C.tx1, fontSize = T.s14, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconBtn(Icons.Outlined.Edit, "重命名", { model.requestRename(inst) }, size = 24.dp, tint = C.tx4, iconSize = 12.dp)
            Text(inst.versionId, color = C.accSoft, fontSize = T.s125, fontWeight = FontWeight.Medium)
            Chip(inst.loaderLabel, if (inst.loader.name == "VANILLA") Tone.DIM else Tone.INFO)
            Spacer(Modifier.weight(1f))
            Btn("重新校验", { model.reverify() }, kind = BtnKind.SECONDARY, height = 32.dp, icon = Icons.Outlined.Refresh, fontSize = 12f)
            IconBtn(Icons.Outlined.Folder, "打开目录", { model.openInstanceFolder(inst) }, bordered = true)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.stroke))
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .width(170.dp)
                    .fillMaxHeight()
                    .background(C.panel)
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                DetailTab.entries.forEach { tab ->
                    val on = state.detailTab == tab
                    val interaction = remember { MutableInteractionSource() }
                    val hovered by interaction.collectIsHoveredAsState()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) C.accBg else if (hovered) C.hover.copy(alpha = .5f) else Color.Transparent)
                            .clickable(interactionSource = interaction, indication = null) { model.selectDetailTab(tab) }
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(tabIcon(tab), null, tint = if (on) C.accSoft else C.tx2, modifier = Modifier.size(15.dp))
                        Text(
                            tab.label,
                            color = if (on) Color(0xFFC9D6FF) else C.tx2,
                            fontSize = T.s125,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
                        when (tab) {
                            DetailTab.MODS -> if (state.mods.isNotEmpty()) {
                                Text("${state.mods.size}", color = if (on) C.accSoft else C.tx4, fontSize = T.s10)
                            }
                            DetailTab.FILES -> if (state.installed) {
                                Text("✓", color = C.ok, fontSize = T.s11)
                            }
                            else -> Unit
                        }
                    }
                }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(C.strokeSoft))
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
