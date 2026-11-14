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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.core.JavaVersions
import launcher.ui.LauncherModel
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.SearchField
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.model.Loader
import launcher.ui.model.State
import launcher.ui.model.VersionFilter

@Composable
fun VersionsPage(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var query by remember { mutableStateOf("") }
    val versions = state.manifest
        .filter { it.type == state.versionFilter.type }
        .filter { query.isBlank() || it.id.contains(query, true) }
        .take(30)
    val latestRelease = state.manifest.firstOrNull { it.type == "release" }?.id

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("加载器", color = C.tx1, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.2).sp)
            Text("一个实例一种，互斥", color = C.tx4, fontSize = T.s11)
            Spacer(Modifier.weight(1f))
            if (inst.loader == Loader.FABRIC) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fabric 版本", color = C.tx4, fontSize = T.s11)
                    SelectField(
                        text = inst.loaderVersion ?: state.loaderVersions.firstOrNull() ?: "加载中…",
                        options = (if (state.loaderVersions.isEmpty()) listOf(inst.loaderVersion ?: "加载中…") else state.loaderVersions)
                            .map { SelectOption(it, it) },
                        onSelect = { model.setLoaderVersion(it) },
                        width = 126.dp,
                        height = 30.dp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CheckBox(inst.fabricApi, { model.setFabricApi(it) })
                    Text("附带 Fabric API", color = C.tx2, fontSize = T.s11)
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LoaderTile(
                loader = Loader.VANILLA,
                icon = "grass",
                current = inst.loader,
                installedVersion = null,
                onClick = { model.setLoader(Loader.VANILLA) },
            )
            LoaderTile(
                loader = Loader.FABRIC,
                icon = "fabric",
                current = inst.loader,
                installedVersion = if (inst.loader == Loader.FABRIC) inst.loaderVersion else null,
                onClick = { model.setLoader(Loader.FABRIC) },
            )
            LoaderTile(Loader.FORGE, "anvil", inst.loader, null) { model.setLoader(Loader.FORGE) }
            LoaderTile(Loader.NEOFORGE, "blast", inst.loader, null) { model.setLoader(Loader.NEOFORGE) }
            LoaderTile(Loader.OPTIFINE, "glass", inst.loader, null) { model.setLoader(Loader.OPTIFINE) }
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("游戏版本", color = C.tx1, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.2).sp)
            if (state.versionsLoading) {
                CircularProgressIndicator(modifier = Modifier.size(13.dp), color = C.acc, strokeWidth = 1.5.dp)
            }
            Spacer(Modifier.weight(1f))
            Segmented(
                options = VersionFilter.entries.map { SegOption(it.name, it.label) },
                selected = state.versionFilter.name,
                onSelect = { model.setVersionFilter(VersionFilter.valueOf(it)) },
            )
            Box(Modifier.width(190.dp)) {
                SearchField(query, { query = it }, "搜索版本…", height = 32.dp, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("版本", color = C.tx4, fontSize = T.s10, modifier = Modifier.weight(1f))
            Text("发布日期", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(120.dp))
            Text("所需 Java", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(130.dp))
            Text("大小", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(90.dp))
            Text("操作", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(132.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
        if (versions.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (state.manifest.isEmpty()) "版本清单加载中…" else "没有匹配的版本",
                    color = C.tx3,
                    fontSize = T.s12,
                )
            }
        } else {
            LazyScrollArea(Modifier.weight(1f)) {
                items(versions.size) { idx ->
                    val v = versions[idx]
                    val meta = state.versionMeta[v.id]
                    val required = meta?.javaMajor ?: JavaVersions.fallbackMajorFor(v.id)
                    val javaReady = state.javaList.any { it.major == required } ||
                        (v.id == inst.versionId && state.javaInstall != null)
                    val installed = state.installedVersions.contains(v.id)
                    val current = v.id == inst.versionId
                    VersionRow(
                        id = v.id,
                        date = v.releaseTime.take(10),
                        java = required,
                        javaReady = javaReady,
                        size = meta?.clientSize ?: 0L,
                        latest = v.id == latestRelease,
                        current = current,
                        installed = installed,
                        onClickSwitch = { model.switchVersion(v.id) },
                        onClickDownload = { model.downloadAndSwitch(v.id) },
                        onClickDownloadCurrent = { model.install() },
                    )
                }
            }
        }
    }
}

@Composable
private fun LoaderTile(
    loader: Loader,
    icon: String,
    current: Loader,
    installedVersion: String?,
    onClick: () -> Unit,
) {
    val on = current == loader
    val supported = loader.supported
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Column(
        Modifier
            .width(108.dp)
            .height(128.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (on) Brush.verticalGradient(listOf(C.accBgStrong, C.accBg.copy(alpha = .3f))) else SolidColor(if (hovered && supported) C.elev else C.panel.copy(alpha = .7f)))
            .border(
                1.dp,
                if (on) C.acc.copy(alpha = .6f) else C.strokeInput,
                RoundedCornerShape(16.dp),
            )
            .then(
                if (on) Modifier.shadow(18.dp, RoundedCornerShape(16.dp), ambientColor = C.accStrong.copy(alpha = .25f), spotColor = C.accStrong.copy(alpha = .25f))
                else Modifier
            )
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BlockIcon(icon, 38.dp, radius = 10.dp)
        Spacer(Modifier.height(5.dp))
        Text(
            loader.label,
            color = if (supported) C.tx1 else C.tx4,
            fontSize = T.s12,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            when {
                !supported -> "暂不支持"
                on && loader == Loader.VANILLA -> "✓ 官方版本"
                on -> "✓ 已装"
                else -> "可用"
            },
            color = when {
                !supported -> C.tx4
                on -> C.ok
                else -> C.tx3
            },
            fontSize = T.s10,
            lineHeight = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VersionRow(
    id: String,
    date: String,
    java: Int,
    javaReady: Boolean,
    size: Long,
    latest: Boolean,
    current: Boolean,
    installed: Boolean,
    onClickSwitch: () -> Unit,
    onClickDownload: () -> Unit,
    onClickDownloadCurrent: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(46.dp)
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (current) C.accBg.copy(alpha = .6f) else if (hovered) C.elev.copy(alpha = .6f) else Color.Transparent)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(id, color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            if (latest) Chip("最新", Tone.OK)
            if (current) Chip("当前", Tone.ACC)
            if (installed && !current) Chip("已安装", Tone.DIM)
        }
        Text(date, color = if (current) C.tx2 else C.tx3, fontSize = T.s11, modifier = Modifier.width(120.dp))
        Row(Modifier.width(130.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Java $java", color = if (current) C.tx1 else C.tx2, fontSize = T.s11)
            if (javaReady) {
                Icon(Icons.Outlined.CheckCircle, null, tint = C.ok, modifier = Modifier.size(12.dp))
                Text("已装", color = C.ok, fontSize = T.s10)
            } else {
                Icon(Icons.Outlined.ErrorOutline, null, tint = C.warn, modifier = Modifier.size(12.dp))
                Text("未装", color = C.warn, fontSize = T.s10)
            }
        }
        Text(if (size > 0) fmtBytes(size) else "—", color = if (current) C.tx2 else C.tx3, fontSize = T.s11, modifier = Modifier.width(90.dp))
        Box(Modifier.width(132.dp)) {
            when {
                current && installed -> Chip("当前使用", Tone.ACC)
                current -> Btn("下载文件", onClickDownloadCurrent, kind = BtnKind.PRIMARY, height = 28.dp, fontSize = 11f)
                installed -> Btn("切换", onClickSwitch, kind = BtnKind.SECONDARY, height = 28.dp, fontSize = 11f)
                else -> Btn("下载并切换", onClickDownload, kind = BtnKind.PRIMARY, height = 28.dp, fontSize = 11f)
            }
        }
    }
}
