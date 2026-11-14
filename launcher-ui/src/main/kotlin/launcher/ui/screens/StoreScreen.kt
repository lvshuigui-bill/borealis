package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.core.JavaVersions
import launcher.ui.LauncherModel
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.DialogFooter
import launcher.ui.design.DialogHeader
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.Modal
import launcher.ui.design.RemoteImage
import launcher.ui.design.SearchField
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.T
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDownloads
import launcher.ui.design.relativeFromIso
import launcher.ui.model.ContentTab
import launcher.ui.model.DetailTab
import launcher.ui.model.Loader
import launcher.ui.model.StoreItem
import launcher.ui.model.StoreSource
import launcher.ui.model.StoreSort
import launcher.ui.model.State
import launcher.ui.model.VersionFilter

private data class StoreTab(val tab: ContentTab, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val storeTabs = listOf(
    StoreTab(ContentTab.MODS, Icons.Outlined.Extension),
    StoreTab(ContentTab.SHADERS, Icons.Outlined.Star),
    StoreTab(ContentTab.RESOURCEPACKS, Icons.Outlined.BrokenImage),
    StoreTab(ContentTab.WORLDS, Icons.Outlined.Storage),
    StoreTab(ContentTab.MODPACKS, Icons.Outlined.Add),
    StoreTab(ContentTab.GAME_VERSIONS, Icons.Outlined.Tune),
)

@Composable
fun StoreScreen(state: State, model: LauncherModel) {
    val store = state.store
    val target = state.instances.firstOrNull { it.id == (store.targetId ?: state.selectedId) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("发现与安装", color = C.tx1, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.6).sp)
                    Chip("Modrinth 实时", Tone.OK)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (target != null) "安装到 ${target.name} · ${target.versionId} · ${target.loaderLabel}" else "先选择一个实例作为安装目标",
                    color = if (target != null) C.tx3 else C.warn,
                    fontSize = T.s12,
                )
            }
            Spacer(Modifier.weight(1f))
            if (state.instances.isNotEmpty()) {
                SelectField(
                    text = target?.name ?: "选择实例",
                    options = state.instances.map { SelectOption(it.id, it.name) },
                    onSelect = { model.setStoreTarget(it) },
                    width = 190.dp,
                    height = 32.dp,
                    leading = Icons.Outlined.Storage,
                )
            }
            Spacer(Modifier.width(8.dp))
            Segmented(
                options = StoreSource.entries.map { SegOption(it.name, it.label) },
                selected = store.source.name,
                onSelect = { model.setStoreSource(StoreSource.valueOf(it)) },
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(44.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            storeTabs.forEach { st ->
                val on = store.tab == st.tab
                Column(
                    Modifier
                        .clickable { model.setStoreTab(st.tab) }
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        Modifier.height(38.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(st.icon, null, tint = if (on) C.accSoft else C.tx3, modifier = Modifier.size(14.dp))
                        Text(
                            st.tab.label,
                            color = if (on) C.accSoft else C.tx2,
                            fontSize = T.s12,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                    Box(
                        Modifier.width(28.dp).height(2.dp).clip(RoundedCornerShape(1.dp))
                            .background(if (on) C.acc else Color.Transparent),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
        Spacer(Modifier.height(10.dp))

        when {
            store.tab == ContentTab.GAME_VERSIONS -> GameVersionsStore(state, model)
            store.tab == ContentTab.WORLDS -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Outlined.Storage, null, tint = C.tx4, modifier = Modifier.size(30.dp))
                        Text("世界下载暂不可用", color = C.tx1, fontSize = T.s14, fontWeight = FontWeight.Bold)
                        Text("Modrinth 不提供世界下载；请在实例的 saves 目录中管理本地世界。", color = C.tx3, fontSize = T.s12)
                        Btn(
                            "打开 saves 目录",
                            { state.selected?.let { model.openPath(it.gameDir.resolve("saves")) } },
                            kind = BtnKind.SECONDARY,
                            height = 32.dp,
                            icon = Icons.Outlined.Folder,
                            fontSize = 12f,
                        )
                    }
                }
            }
            else -> StoreBrowser(state, model, target)
        }
    }

    store.selectedItem?.let { item ->
        StoreItemDialog(item, target, model)
    }
}

@Composable
private fun StoreBrowser(state: State, model: LauncherModel, target: launcher.ui.model.Instance?) {
    val store = state.store
    val categories = when (store.tab) {
        ContentTab.MODS -> listOf("全部", "性能", "物品管理", "地图", "工具", "装饰", "科技", "魔法", "冒险", "库")
        ContentTab.SHADERS -> listOf("全部", "光影", "卡通", "写实")
        ContentTab.RESOURCEPACKS -> listOf("全部", "卡通", "写实")
        ContentTab.MODPACKS -> listOf("全部", "冒险", "科技", "魔法")
        else -> listOf("全部")
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SearchField(
                    value = store.query,
                    onValueChange = { model.setStoreQuery(it) },
                    placeholder = "搜索${store.tab.label}…",
                    modifier = Modifier.fillMaxWidth(),
                    height = 36.dp,
                )
            }
            SelectField(
                text = store.sort.label,
                options = StoreSort.entries.map { SelectOption(it.name, it.label) },
                onSelect = { model.setStoreSort(StoreSort.valueOf(it)) },
                width = 116.dp,
                height = 36.dp,
            )
            Row(
                Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(C.inset)
                    .border(1.dp, C.strokeInput, RoundedCornerShape(8.dp))
                    .clickable { model.setShowIncompatible(!store.showIncompatible) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                CheckBox(store.showIncompatible, { model.setShowIncompatible(it) })
                Text("显示不兼容", color = C.tx2, fontSize = T.s11)
            }
            IconBtn(Icons.Outlined.Refresh, "刷新", { model.refreshStore() }, bordered = true, size = 36.dp)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { cat ->
                val on = store.category == cat
                Text(
                    cat,
                    color = if (on) C.accSoft else C.tx3,
                    fontSize = T.s11,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (on) C.accBg else C.inset)
                        .border(1.dp, if (on) C.acc.copy(alpha = .35f) else C.strokeInput, RoundedCornerShape(7.dp))
                        .clickable { model.setStoreCategory(cat) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            if (store.hiddenIncompatible > 0 && !store.showIncompatible) {
                Text(
                    if (store.tab == ContentTab.MODPACKS) "${store.hiddenIncompatible} 个整合包需要 Forge/NeoForge（暂不支持）"
                    else "${store.hiddenIncompatible} 个结果与当前实例不兼容",
                    color = C.warn,
                    fontSize = T.s10,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (store.error != null) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(C.errBg).border(1.dp, C.err.copy(alpha = .35f), RoundedCornerShape(9.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.ErrorOutline, null, tint = C.err, modifier = Modifier.size(15.dp))
                Text(store.error, color = Color(0xFFFFB4AE), fontSize = T.s11, modifier = Modifier.weight(1f))
                if (store.source == StoreSource.CURSEFORGE) {
                    launcher.ui.design.TextAction("切换 Modrinth", { model.setStoreSource(StoreSource.MODRINTH) }, tint = C.accSoft)
                } else {
                    launcher.ui.design.TextAction("重试", { model.refreshStore() }, tint = C.accSoft)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (target != null && target.loader == Loader.VANILLA && store.tab == ContentTab.MODS) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(C.accBg.copy(alpha = .55f)).border(1.dp, C.acc.copy(alpha = .25f), RoundedCornerShape(9.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.WarningAmber, null, tint = C.warn, modifier = Modifier.size(15.dp))
                Text(
                    "当前实例是原版，无法加载 Fabric / Forge 模组。先切换加载器，或打开“显示不兼容”浏览。",
                    color = C.tx2,
                    fontSize = T.s11,
                    modifier = Modifier.weight(1f),
                )
                launcher.ui.design.TextAction(
                    "切换加载器",
                    { model.openInstance(target.id, DetailTab.VERSIONS) },
                    tint = C.accSoft,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (store.loading && store.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), color = C.acc, strokeWidth = 2.dp)
                    Text("正在从 Modrinth 搜索…", color = C.tx3, fontSize = T.s115)
                }
            }
            return@Column
        }
        if (store.items.isEmpty() && store.error == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Outlined.Search, null, tint = C.tx4, modifier = Modifier.size(28.dp))
                    Text("没有找到内容", color = C.tx1, fontSize = T.s14, fontWeight = FontWeight.Bold)
                    Text("换个关键词或分类试试。", color = C.tx3, fontSize = T.s12)
                }
            }
            return@Column
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val columns = if (maxWidth >= 940.dp) 3 else if (maxWidth >= 680.dp) 2 else 1
            val showFeatured = store.query.isBlank() && store.category == "全部" && store.featured != null &&
                store.source != launcher.ui.model.StoreSource.CURSEFORGE &&
                store.tab == ContentTab.MODPACKS
            val visible = (if (store.showIncompatible) store.items else store.items.filter { it.compatible })
                .filter { !showFeatured || it.projectId != store.featured!!.projectId }
            val rows = visible.chunked(columns)
            LazyScrollArea(Modifier.fillMaxSize()) {
                if (showFeatured) {
                    item {
                        FeaturedCard(store.featured!!, target, model)
                        Spacer(Modifier.height(10.dp))
                    }
                }
                items(rows.size) { ri ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows[ri].forEach { item ->
                            Box(Modifier.weight(1f)) { StoreCard(item, target, model) }
                        }
                        repeat(columns - rows[ri].size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (visible.isEmpty()) {
                            Text("所有结果都与当前实例不兼容，可勾选“显示不兼容”查看。", color = C.warn, fontSize = T.s11)
                        } else if (store.items.size < store.totalHits) {
                            Btn(
                                if (store.loadingMore) "加载中…" else "加载更多（${store.items.size}/${store.totalHits}）",
                                { model.loadMoreStore() },
                                kind = BtnKind.SECONDARY,
                                height = 32.dp,
                                fontSize = 11.5f,
                                enabled = !store.loadingMore,
                            )
                        } else {
                            Text("已显示全部 ${visible.size} 个结果", color = C.tx4, fontSize = T.s10)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedCard(item: StoreItem, target: launcher.ui.model.Instance?, model: LauncherModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 142.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1A2340), C.panel)))
            .border(1.dp, C.acc.copy(alpha = .25f), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RemoteImage(item.iconUrl, 84.dp, radius = 14.dp, iconSize = 28.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Chip("编辑推荐", Tone.ACC)
                Chip("整合包", Tone.INFO)
            }
            Text(item.title, color = C.tx1, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.description.ifBlank { "一键安装的整合包" }, color = C.tx3, fontSize = T.s115, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
            Text(
                "${item.author} · ${fmtDownloads(item.downloads)} 次下载 · 更新于 ${relativeFromIso(item.updated)}",
                color = C.tx4,
                fontSize = T.s10,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            if (item.gameVersions.isNotEmpty()) {
                Text(item.gameVersions.take(3).joinToString(" · "), color = C.tx3, fontSize = T.s10)
            }
            Btn(
                if (!item.compatible) "不兼容" else if (item.projectType == "modpack") "安装整合包" else "安装",
                { model.installStoreItem(item) },
                kind = if (item.compatible) BtnKind.PRIMARY else BtnKind.SECONDARY,
                height = 34.dp,
                icon = Icons.Outlined.Download,
                fontSize = 12f,
                enabled = item.compatible,
            )
            Text(if (item.compatible) "将创建新实例" else item.incompatibleReason ?: "当前不可用", color = if (item.compatible) C.tx4 else C.warn, fontSize = T.s10)
        }
    }
}

@Composable
private fun StoreCard(item: StoreItem, target: launcher.ui.model.Instance?, model: LauncherModel) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val installed = item.installedVersion != null
    val compatible = item.compatible || target == null
    // 两行描述的高度随字号缩放，避免固定 dp 把第二行切断
    val descHeight = with(androidx.compose.ui.platform.LocalDensity.current) { (16.sp * 2).toDp() }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 182.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (hovered) Brush.verticalGradient(listOf(C.elevHi, C.elev)) else SolidColor(C.panel.copy(alpha = .78f)))
            .border(1.dp, if (hovered) C.acc.copy(alpha = .3f) else Color.White.copy(alpha = .06f), RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null) { model.selectStoreItem(item) }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RemoteImage(item.iconUrl, 44.dp, radius = 10.dp, iconSize = 18.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.title, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (installed) Chip("已装", Tone.OK)
                }
                Text(item.author, color = C.tx3, fontSize = T.s10, maxLines = 1)
            }
            Icon(Icons.Outlined.Download, null, tint = C.tx4, modifier = Modifier.size(13.dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(
            item.description,
            color = C.tx3,
            fontSize = T.s11,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(descHeight),
        )
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(fmtDownloads(item.downloads), color = C.tx4, fontSize = T.s10)
            Text("·", color = C.tx4, fontSize = T.s10)
            Text(relativeFromIso(item.updated), color = C.tx4, fontSize = T.s10)
            if (item.gameVersions.isNotEmpty()) {
                Text("·", color = C.tx4, fontSize = T.s10)
                Text(item.gameVersions.take(2).joinToString(" / "), color = C.tx4, fontSize = T.s10, maxLines = 1)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!compatible) {
                Icon(Icons.Outlined.WarningAmber, null, tint = C.warn, modifier = Modifier.size(12.dp))
                Text(item.incompatibleReason ?: "不兼容", color = C.warn, fontSize = T.s10, maxLines = 1, modifier = Modifier.weight(1f))
            } else {
                Text(item.categories.take(2).joinToString(" · "), color = C.tx4, fontSize = T.s10, maxLines = 1, modifier = Modifier.weight(1f))
            }
            if (installed) {
                if (item.latestVersion != null) {
                    Btn("更新", { model.installStoreItem(item) }, kind = BtnKind.PRIMARY, height = 26.dp, fontSize = 10.5f, corner = 7.dp)
                } else {
                    Chip("已安装 ${item.installedVersion}", Tone.OK)
                }
            } else {
                Btn(
                    "安装",
                    { model.installStoreItem(item) },
                    kind = if (compatible) BtnKind.PRIMARY else BtnKind.SECONDARY,
                    height = 26.dp,
                    fontSize = 10.5f,
                    corner = 7.dp,
                    enabled = compatible,
                )
            }
        }
    }
}

@Composable
private fun StoreItemDialog(item: StoreItem, target: launcher.ui.model.Instance?, model: LauncherModel) {
    Modal(onDismiss = { model.selectStoreItem(null) }, width = 620.dp) {
        DialogHeader(item.title, "${item.author} · ${item.source}", onClose = { model.selectStoreItem(null) })
        Row(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            RemoteImage(item.iconUrl, 72.dp, radius = 14.dp, iconSize = 24.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip(item.projectType, Tone.ACC)
                    item.categories.take(3).forEach { Chip(it, Tone.DIM) }
                }
                Text(item.description.ifBlank { "暂无描述" }, color = C.tx2, fontSize = T.s12, lineHeight = 18.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            DetailLine("下载量", fmtDownloads(item.downloads))
            DetailLine("最近更新", relativeFromIso(item.updated))
            DetailLine("支持版本", item.gameVersions.take(8).joinToString(" · ").ifBlank { "未标注" })
            DetailLine(
                "安装目标",
                if (item.projectType == "modpack") "将创建独立实例（包内声明版本）"
                else target?.let { "${it.name} · ${it.versionId} · ${it.loaderLabel}" } ?: "未选择实例",
            )
            if (!item.compatible && item.incompatibleReason != null) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(C.errBg).padding(9.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.WarningAmber, null, tint = C.warn, modifier = Modifier.size(14.dp))
                    Text(item.incompatibleReason, color = C.warn, fontSize = T.s11)
                }
            }
        }
        DialogFooter {
            Spacer(Modifier.weight(1f))
            Btn("关闭", { model.selectStoreItem(null) }, kind = BtnKind.GHOST)
            Btn(
                when {
                    item.installedVersion != null && item.latestVersion != null -> "更新"
                    item.installedVersion != null -> "已安装"
                    item.projectType == "modpack" -> "安装整合包"
                    else -> "安装"
                },
                {
                    model.installStoreItem(item)
                    model.selectStoreItem(null)
                },
                kind = BtnKind.PRIMARY,
                icon = Icons.Outlined.Download,
                enabled = item.compatible && !(item.installedVersion != null && item.latestVersion == null),
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = C.tx4, fontSize = T.s11, modifier = Modifier.width(72.dp))
        Text(value, color = C.tx2, fontSize = T.s11, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun GameVersionsStore(state: State, model: LauncherModel) {
    var filter by remember { mutableStateOf(VersionFilter.RELEASE) }
    var query by remember { mutableStateOf("") }
    val versions = state.manifest
        .filter { it.type == filter.type }
        .filter { query.isBlank() || it.id.contains(query, true) }
        .take(40)
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("Mojang 官方版本清单", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
            Text("${state.manifest.size} 个版本", color = C.tx4, fontSize = T.s10)
            Spacer(Modifier.weight(1f))
            Segmented(
                options = VersionFilter.entries.map { SegOption(it.name, it.label) },
                selected = filter.name,
                onSelect = { filter = VersionFilter.valueOf(it) },
            )
            Box(Modifier.width(200.dp)) {
                SearchField(query, { query = it }, "搜索版本…", height = 34.dp, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("版本", color = C.tx4, fontSize = T.s10, modifier = Modifier.weight(1f))
            Text("类型", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(90.dp))
            Text("发布日期", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(120.dp))
            Text("所需 Java", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(120.dp))
            Text("大小", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(90.dp))
            Spacer(Modifier.width(112.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
        LazyScrollArea(Modifier.weight(1f)) {
            items(versions.size) { idx ->
                val v = versions[idx]
                val meta = state.versionMeta[v.id]
                val java = meta?.javaMajor ?: JavaVersions.fallbackMajorFor(v.id)
                Row(
                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(9.dp)).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(v.id, color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.Bold, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        if (state.installedVersions.contains(v.id)) Chip("已安装", Tone.OK)
                    }
                    Text(v.type, color = C.tx3, fontSize = T.s11, modifier = Modifier.width(90.dp))
                    Text(v.releaseTime.take(10), color = C.tx3, fontSize = T.s11, modifier = Modifier.width(120.dp))
                    Text("Java $java", color = C.tx2, fontSize = T.s11, modifier = Modifier.width(120.dp))
                    Text(meta?.clientSize?.let { fmtBytes(it) } ?: "—", color = C.tx3, fontSize = T.s11, modifier = Modifier.width(90.dp))
                    Box(Modifier.width(112.dp)) {
                        Btn("创建实例", { model.openWizardForVersion(v.id) }, kind = BtnKind.SECONDARY, height = 28.dp, fontSize = 11f)
                    }
                }
            }
        }
    }
}
