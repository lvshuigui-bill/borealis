package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import launcher.ui.design.Divider
import launcher.ui.design.EmptyState
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.Modal
import launcher.ui.design.RemoteImage
import launcher.ui.design.SearchField
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.TextAction
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.fmtDownloads
import launcher.ui.design.relativeFromIso
import launcher.ui.model.*


private val coverTones = listOf(
    Color(0xFFEAF3E4) to Color(0xFF5E9B37),
    Color(0xFFF3EAFB) to Color(0xFF8A55C6),
    Color(0xFFEAF0FB) to Color(0xFF3F6BC6),
    Color(0xFFFFF0E6) to Color(0xFFC2703A),
    Color(0xFFE8F5EC) to Color(0xFF3E8E5A),
    Color(0xFFE8F5F8) to Color(0xFF2E8C9E),
)

@Composable
fun StoreScreen(state: State, model: LauncherModel) {
    val store = state.store
    val target = model.storeTarget()
    Column(Modifier.fillMaxSize().padding(horizontal = D.pageH, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {
                SearchField(
                    value = store.query,
                    onValueChange = { model.setStoreQuery(it) },
                    placeholder = "搜索 Modrinth：模组、整合包、光影…",
                    height = 40.dp,
                    fontSize = 13f,
                )
            }
            if (state.instances.isNotEmpty()) {
                SelectField(
                    text = target?.name ?: "选择实例",
                    options = state.instances.map { SelectOption(it.id, it.name) },
                    onSelect = { model.setStoreTarget(it) },
                    width = 182.dp,
                    height = 40.dp,
                    label = "目标",
                )
            }
            SelectField(
                text = store.source.label,
                options = StoreSource.entries.map { SelectOption(it.name, it.label) },
                onSelect = { model.setStoreSource(StoreSource.valueOf(it)) },
                width = 116.dp,
                height = 40.dp,
                label = "来源",
            )
            SelectField(
                text = store.sort.label,
                options = StoreSort.entries.map { SelectOption(it.name, it.label) },
                onSelect = { model.setStoreSort(StoreSort.valueOf(it)) },
                width = 126.dp,
                height = 40.dp,
                label = "排序",
            )
        }

        Row(Modifier.fillMaxWidth().height(37.dp), verticalAlignment = Alignment.Bottom) {
            ContentTab.entries.forEach { tab ->
                val on = store.tab == tab
                Column(
                    Modifier.height(37.dp).width(androidx.compose.foundation.layout.IntrinsicSize.Max).pointerInput(tab) { detectTapGestures { model.setStoreTab(tab) } },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Row(
                        Modifier.weight(1f).padding(bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            tab.label,
                            color = if (on) C.tx1 else C.tx3,
                            fontSize = 13.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (on && store.totalHits > 0) {
                            Box(
                                Modifier.height(17.dp).clip(RoundedCornerShape(5.dp)).background(C.blue50).padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(store.totalHits.toString(), color = C.blue700, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(if (on) C.blue else Color.Transparent))
                }
                Spacer(Modifier.width(26.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    store.loading -> "正在搜索…"
                    store.error != null -> "搜索不可用"
                    else -> "找到 " + store.totalHits + " 个结果 · 仅显示兼容 " + (target?.versionId ?: "当前实例")
                },
                color = C.tx3,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 11.dp),
            )
        }
        Divider()

        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilterPanel(state, model, target, Modifier.width(196.dp).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        store.loading && store.items.isEmpty() -> LoadingState()
                        store.error != null -> ErrorState(store.error ?: "", { model.refreshStore(true) })
                        else -> ResultGrid(state, model, target)
                    }
                }
                StorePager(state, model)
            }
        }
    }
}

@Composable
private fun FilterPanel(state: State, model: LauncherModel, target: Instance?, modifier: Modifier = Modifier) {
    val store = state.store
    SurfaceCard(modifier, padding = 12.dp) {
        Text("分类", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .6.sp, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
        // 分类数量随项目类型变化，超出可用高度时在面板内滚动
        val categoryScroll = rememberScrollState()
        Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(end = 4.dp).verticalScroll(categoryScroll)) {
        launcher.ui.model.storeCategories(store.tab).forEach { category ->
            val on = store.category == category.label
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (on) C.blue50 else Color.Transparent)
                    .pointerInput(category.label) { detectTapGestures { model.setStoreCategory(category.label) } }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    category.label,
                    color = if (on) C.blue700 else C.tx2,
                    fontSize = 12.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
        }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(categoryScroll),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(5.dp),
                style = ScrollbarStyle(
                    minimalHeight = 24.dp,
                    thickness = 4.dp,
                    shape = RoundedCornerShape(3.dp),
                    hoverDurationMillis = 250,
                    unhoverColor = C.line3,
                    hoverColor = C.blue.copy(alpha = .55f),
                ),
            )
        }
        Spacer(Modifier.height(10.dp))
        Divider()
        Spacer(Modifier.height(10.dp))
        Text("目标实例", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .6.sp, modifier = Modifier.padding(start = 8.dp, bottom = 5.dp))
        Text(
            target?.versionId ?: "未选择",
            color = C.tx1,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp),
        )
        Text(
            (target?.loaderLabel ?: "选择实例后可过滤加载器") + (target?.loaderVersion?.let { " " + it } ?: ""),
            color = C.tx3,
            fontSize = 10.5.sp,
            modifier = Modifier.padding(start = 8.dp, top = 2.dp),
        )
        Spacer(Modifier.height(10.dp))
        Divider()
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(C.surface2).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ToggleSwitch(!store.showIncompatible, { model.setShowIncompatible(!it) })
            Text("仅显示兼容实例", color = C.tx2, fontSize = 10.5.sp)
        }
        Spacer(Modifier.height(8.dp))
        Text("数据来源 Modrinth", color = C.tx4, fontSize = 9.5.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun ResultGrid(state: State, model: LauncherModel, target: Instance?) {
    val store = state.store
    val items = if (store.showIncompatible) store.items else store.items.filter { it.compatible }
    if (items.isEmpty()) {
        EmptyState(Icons.Outlined.Search, "没有找到内容", "换个关键词，或放宽筛选条件。") {
            Btn("清空搜索", { model.setStoreQuery("") }, kind = BtnKind.SECONDARY, height = 30.dp, fontSize = 11.5f)
        }
        return
    }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 720.dp) 3 else 2
        val rows = items.chunked(columns)
        val gridState = rememberLazyListState()
        // 滚到接近底部时自动续载，符合“下滑浏览”的直觉
        LaunchedEffect(gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index, rows.size, items.size) {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@LaunchedEffect
            if (last >= rows.size - 2 && items.size < store.totalHits) model.loadMoreStore()
        }
        LazyScrollArea(Modifier.fillMaxSize(), state = gridState) {
            items(rows.size) { ri ->
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    rows[ri].forEach { item ->
                        Box(Modifier.weight(1f)) { StoreCard(item, target, model) }
                    }
                    repeat(columns - rows[ri].size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun coverTone(item: StoreItem): Pair<Color, Color> {
    val index = (item.projectId.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }) % coverTones.size
    return coverTones[index]
}

@Composable
private fun StoreCard(item: StoreItem, target: Instance?, model: LauncherModel) {
    val (bg, fg) = coverTone(item)
    SurfaceCard(
        Modifier.fillMaxWidth().clickable { model.selectStoreItem(item) },
        padding = 10.dp,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            RemoteImage(
                url = item.iconUrl,
                modifier = Modifier.fillMaxSize().padding(10.dp),
                radius = 8.dp,
                iconSize = 30.dp,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                placeholder = Color.Transparent,
                placeholderTint = fg,
            )
            Box(
                Modifier.align(Alignment.TopEnd).padding(7.dp)
                    .clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = .88f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    if (target != null && item.gameVersions.contains(target.versionId)) target.versionId
                    else item.gameVersions.firstOrNull() ?: target?.versionId ?: item.projectType,
                    color = C.tx2,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                item.title,
                color = C.tx1,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (item.installedVersion != null) {
                Chip("已安装", Tone.OK, dot = true, height = 17.dp, fontSize = 9.5f)
            } else if (!item.compatible) {
                Chip("不兼容", Tone.WARN, height = 17.dp, fontSize = 9.5f)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            item.author + " · " + item.description,
            color = C.tx3,
            fontSize = 10.5.sp,
            // 描述长短不一，至少占两行，保证同一行卡片高度一致
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(9.dp))
        Divider(color = C.surface3)
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Download, null, tint = C.tx3, modifier = Modifier.size(11.dp))
            Spacer(Modifier.width(4.dp))
            Text(fmtDownloads(item.downloads), color = C.tx3, fontSize = 10.5.sp)
            Spacer(Modifier.width(8.dp))
            Text(relativeFromIso(item.updated), color = C.tx4, fontSize = 9.5.sp, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Btn(
                if (item.installedVersion != null) "管理" else "安装",
                { model.installStoreItem(item) },
                kind = if (item.installedVersion != null) BtnKind.SECONDARY else BtnKind.PRIMARY,
                height = 28.dp,
                fontSize = 11f,
                enabled = item.compatible || item.installedVersion != null,
            )
        }
    }
}

@Composable
private fun StorePager(state: State, model: LauncherModel) {
    val store = state.store
    Row(
        Modifier.fillMaxWidth().height(34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            when {
                store.totalHits <= 0 -> "暂无结果"
                store.items.size < store.totalHits ->
                    "已加载 " + store.items.size + " / " + store.totalHits + " 个结果 · 继续下滑自动加载"
                else -> "已加载 " + store.items.size + " / " + store.totalHits + " 个结果 · 已全部加载"
            },
            color = C.tx3,
            fontSize = 11.sp,
        )
        Spacer(Modifier.weight(1f))
        if (store.items.size < store.totalHits) {
            TextAction(if (store.loadingMore) "加载中…" else "加载更多", { model.loadMoreStore() })
        }
    }
}

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Search, null, tint = C.tx4, modifier = Modifier.size(22.dp))
            Text("正在搜索 Modrinth…", color = C.tx3, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ErrorState(message: String, retry: (() -> Unit)?) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Image, null, tint = C.tx4, modifier = Modifier.size(22.dp))
            Text("内容加载失败", color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(message, color = C.tx3, fontSize = 11.5.sp)
            if (retry != null) Btn("重试", retry, kind = BtnKind.PRIMARY, height = 30.dp, fontSize = 11.5f)
        }
    }
}

@Composable
fun StoreDialog(item: StoreItem, target: Instance?, model: LauncherModel) {
    val (bg, fg) = coverTone(item)
    Modal(onDismiss = { model.selectStoreItem(null) }, width = 560.dp) {
        DialogHeader(
            item.title,
            item.author + " · " + item.projectType,
            onClose = { model.selectStoreItem(null) },
            leading = {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(bg),
                    contentAlignment = Alignment.Center,
                ) {
                    RemoteImage(
                        url = item.iconUrl,
                        modifier = Modifier.fillMaxSize().padding(5.dp),
                        radius = 9.dp,
                        iconSize = 20.dp,
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        placeholder = Color.Transparent,
                        placeholderTint = fg,
                    )
                }
            },
        )
        Column(Modifier.padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(item.description, color = C.tx2, fontSize = 12.sp, lineHeight = 19.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(fmtDownloads(item.downloads) + " 次下载", color = C.tx3, fontSize = 11.sp)
                Text("·", color = C.tx4, fontSize = 11.sp)
                Text(item.gameVersions.takeLast(3).joinToString(" / "), color = C.tx3, fontSize = 11.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item.loaders.take(4).forEach { Chip(it, Tone.GRAY) }
                if (!item.compatible) Chip(item.incompatibleReason ?: "不兼容", Tone.WARN)
            }
            Text(
                if (target != null) "安装到 " + target.name + " · " + target.versionId else "还没有选择安装目标",
                color = if (target != null) C.tx2 else C.warn,
                fontSize = 11.5.sp,
            )
        }
        Row(Modifier.fillMaxWidth().padding(22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Spacer(Modifier.weight(1f))
            Btn("关闭", { model.selectStoreItem(null) }, kind = BtnKind.SECONDARY)
            Btn(
                if (item.installedVersion != null) "管理" else "安装",
                { model.installStoreItem(item); model.selectStoreItem(null) },
                kind = BtnKind.PRIMARY,
                icon = Icons.Outlined.Add,
                enabled = target != null && (item.compatible || item.installedVersion != null),
            )
        }
    }
}
