package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.LauncherModel
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.DialogHeader
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.Modal
import launcher.ui.design.ProgressBar
import launcher.ui.design.RemoteImage
import launcher.ui.design.SearchField
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.Tone
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.fmtDownloads
import launcher.ui.model.ContentTab
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.StoreItem
import launcher.ui.model.StoreSort
import launcher.ui.model.StoreSource
import launcher.ui.model.Loader

private val storeTabs = listOf(
    ContentTab.MODS,
    ContentTab.SHADERS,
    ContentTab.RESOURCEPACKS,
    ContentTab.WORLDS,
    ContentTab.MODPACKS,
    ContentTab.GAME_VERSIONS,
)

private val categoryChoices = listOf("全部", "优化", "科技", "魔法", "冒险", "农业", "装饰", "库")

@Composable
fun StoreScreen(state: State, model: LauncherModel) {
    val store = state.store
    val target = state.instances.firstOrNull { it.id == (store.targetId ?: state.selectedId) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (target != null) "安装到 " + target.name + " · " + target.versionId + " · " + target.loaderLabel else "先选择一个实例作为安装目标",
                color = if (target != null) C.tx2 else C.warn,
                fontSize = T.s12,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            if (state.instances.isNotEmpty()) {
                SelectField(
                    target?.name ?: "选择实例",
                    state.instances.map { SelectOption(it.id, it.name) },
                    { model.setStoreTarget(it) },
                    width = 180.dp,
                    height = 32.dp,
                )
            }
            SelectField(
                store.source.label,
                StoreSource.entries.map { SelectOption(it.name, it.label) },
                { model.setStoreSource(StoreSource.valueOf(it)) },
                width = 96.dp,
                height = 32.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(40.dp), verticalAlignment = Alignment.Bottom) {
            storeTabs.forEach { tab ->
                val on = store.tab == tab
                Column(Modifier.clickable { model.setStoreTab(tab) }.padding(horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tab.label, color = if (on) C.tx1 else C.tx3, fontSize = T.s125, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                    }
                    Box(Modifier.width(24.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(if (on) C.blue else Color.Transparent))
                }
            }
            Spacer(Modifier.weight(1f))
            Text("找到 " + store.totalHits + " 个结果", color = C.tx3, fontSize = T.s11, modifier = Modifier.padding(bottom = 10.dp))
        }
        Divider()
        Spacer(Modifier.height(12.dp))
        Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilterSidebar(state, model, Modifier.width(190.dp).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        SearchField(store.query, { model.setStoreQuery(it) }, "搜索 Modrinth：模组、整合包、光影…", height = 38.dp)
                    }
                    SelectField(
                        store.sort.label,
                        StoreSort.entries.map { SelectOption(it.name, it.label) },
                        { model.setStoreSort(StoreSort.valueOf(it)) },
                        width = 112.dp,
                        height = 38.dp,
                    )
                    SelectField(
                        store.category,
                        categoryChoices.map { SelectOption(it, it) },
                        { model.setStoreCategory(it) },
                        width = 96.dp,
                        height = 38.dp,
                    )
                    Btn("刷新", { model.refreshStore(true) }, kind = BtnKind.SECONDARY, height = 38.dp)
                }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        store.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("加载失败", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(4.dp))
                                Text(store.error, color = C.tx3, fontSize = T.s11)
                                Spacer(Modifier.height(10.dp))
                                Btn("重试", { model.refreshStore(true) }, kind = BtnKind.PRIMARY, height = 34.dp)
                            }
                        }
                        store.loading && store.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("正在加载…", color = C.tx3, fontSize = T.s12)
                        }
                        store.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("没有找到内容", color = C.tx3, fontSize = T.s12)
                        }
                        else -> Column(Modifier.fillMaxSize()) {
                            LazyScrollArea(Modifier.weight(1f).fillMaxWidth()) {
                                val rows = store.items.chunked(3)
                                items(rows.size) { ri ->
                                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        rows[ri].forEach { item ->
                                            Box(Modifier.weight(1f)) { StoreCard(item, target, model) }
                                        }
                                        repeat(3 - rows[ri].size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            Row(Modifier.fillMaxWidth().height(38.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("显示 " + store.items.size + " / " + store.totalHits, color = C.tx3, fontSize = T.s11)
                                Spacer(Modifier.weight(1f))
                                if (store.items.size < store.totalHits) {
                                    Btn(if (store.loadingMore) "加载中…" else "加载更多", { model.loadMoreStore() }, kind = BtnKind.SECONDARY, height = 30.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        state.store.selectedItem?.let { item ->
            StoreItemDialog(item, target, model)
        }
    }
}

@Composable
private fun FilterSidebar(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    val store = state.store
    SurfaceCard(modifier, padding = 12.dp) {
        Text("分类", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
        categoryChoices.forEach { c ->
            val on = store.category == c
            Row(
                Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(D.r6)).background(if (on) C.blue50 else Color.Transparent).clickable { model.setStoreCategory(c) }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(c, color = if (on) C.blue700 else C.tx2, fontSize = T.s12, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
        Divider()
        Spacer(Modifier.height(10.dp))
        Text("来源", color = C.tx3, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
        StoreSource.entries.forEach { s ->
            val on = store.source == s
            Row(
                Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(D.r6)).background(if (on) C.blue50 else Color.Transparent).clickable { model.setStoreSource(s) }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.label, color = if (on) C.blue700 else C.tx2, fontSize = T.s12, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(10.dp))
        Divider()
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleSwitch(store.showIncompatible, { model.setShowIncompatible(it) })
            Text("显示不兼容", color = C.tx2, fontSize = T.s11)
        }
        Spacer(Modifier.weight(1f))
        Text("数据来源 Modrinth / CurseForge", color = C.tx4, fontSize = 9.5.sp)
    }
}

@Composable
private fun StoreCard(item: StoreItem, target: launcher.ui.model.Instance?, model: LauncherModel) {
    val installed = item.installedVersion != null
    SurfaceCard(Modifier.fillMaxWidth().clickable { model.selectStoreItem(item) }, padding = 10.dp) {
        Box(Modifier.fillMaxWidth().height(110.dp)) {
            RemoteImage(item.iconUrl, Modifier.fillMaxSize().padding(6.dp), radius = 8.dp, iconSize = 26.dp, contentScale = androidx.compose.ui.layout.ContentScale.Fit)
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(D.r6)).background(Color.White.copy(alpha = .9f)).padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(item.gameVersions.firstOrNull() ?: item.projectType, color = C.tx2, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(item.title, color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (installed) Chip("已安装", Tone.OK)
        }
        Text(item.author + " · " + item.description, color = C.tx3, fontSize = T.s10, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
        Spacer(Modifier.height(9.dp))
        Divider(color = C.surface3)
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Download, null, tint = C.tx3, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(4.dp))
            Text(fmtDownloads(item.downloads), color = C.tx3, fontSize = T.s10)
            Spacer(Modifier.weight(1f))
            Btn(
                if (installed) "管理" else "安装",
                { model.installStoreItem(item) },
                kind = if (installed) BtnKind.SECONDARY else BtnKind.PRIMARY,
                height = 28.dp,
                fontSize = 11f,
            )
        }
    }
}

@Composable
private fun StoreItemDialog(item: StoreItem, target: launcher.ui.model.Instance?, model: LauncherModel) {
    Modal(onDismiss = { model.selectStoreItem(null) }, width = 560.dp) {
        DialogHeader(item.title, item.author + " · " + item.projectType, onClose = { model.selectStoreItem(null) })
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.description, color = C.tx2, fontSize = T.s12, lineHeight = 18.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(fmtDownloads(item.downloads) + " 次下载", color = C.tx3, fontSize = T.s11)
                Text("·", color = C.tx4, fontSize = T.s11)
                Text(item.gameVersions.take(3).joinToString(" / "), color = C.tx3, fontSize = T.s11)
            }
            if (target != null) {
                Text("安装到 " + target.name + " · " + target.versionId, color = C.tx2, fontSize = T.s11)
            } else {
                Text("还没有选择安装目标", color = C.warn, fontSize = T.s11)
            }
        }
        Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Spacer(Modifier.weight(1f))
            Btn("关闭", { model.selectStoreItem(null) }, kind = BtnKind.SECONDARY)
            Btn("安装", { model.installStoreItem(item); model.selectStoreItem(null) }, kind = BtnKind.PRIMARY, icon = Icons.Outlined.Add, enabled = target != null)
        }
    }
}

@Composable
private fun Divider(color: Color = C.line) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}
