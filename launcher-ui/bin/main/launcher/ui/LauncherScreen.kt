package launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.core.LauncherPaths
import launcher.core.ManifestVersion
import launcher.download.DownloadManager

// ---------- 主题：深色 + Minecraft 绿 ----------

private val Green = Color(0xFF55C157)
private val GreenDim = Color(0xFF3E9E41)
private val Bg = Color(0xFF0F1216)
private val CardBg = Color(0xFF1A2029)
private val LogBg = Color(0xFF0B0E14)
private val Outline = Color(0xFF2E3947)
private val TextDim = Color(0xFF9AA4B2)
private val TextFaint = Color(0xFF6B7686)
private val Danger = Color(0xFFE57373)

private fun typeLabel(t: String): String = when (t) {
    "release" -> "正式版"
    "snapshot" -> "快照版"
    "old_beta" -> "Beta"
    "old_alpha" -> "Alpha"
    "old_release" -> "旧版"
    else -> "其他"
}

private fun typeColor(t: String): Color = when (t) {
    "release" -> Green
    "snapshot" -> Color(0xFFFFA726)
    "old_beta" -> Color(0xFFAB7BF5)
    "old_alpha" -> Color(0xFFEF6C6C)
    else -> TextDim
}

/** 版本类型徽章 */
@Composable
private fun TypeBadge(type: String, modifier: Modifier = Modifier) {
    val c = typeColor(type)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(typeLabel(type), color = c, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------- 版本选择面板（搜索 + 类型筛选 + 列表） ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VersionPicker(
    versions: List<ManifestVersion>,
    selected: String,
    latestRelease: String,
    busy: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    // 默认只看正式版 —— 快照版默认混排在列表顶部，用户很难找到想要的版本
    var typeFilter by remember { mutableStateOf<String?>("release") }

    val filtered = remember(versions, query, typeFilter) {
        val q = query.trim().lowercase()
        versions.filter {
            (q.isEmpty() || it.id.lowercase().contains(q)) &&
                (typeFilter == null || it.type == typeFilter)
        }
    }

    // 滚动管理：筛选变化先回到顶部，再滚到选中项（若选中项仍在筛选结果内）
    val listState = rememberLazyListState()
    LaunchedEffect(query, typeFilter) {
        listState.scrollToItem(0)
    }
    LaunchedEffect(filtered, selected) {
        val idx = filtered.indexOfFirst { it.id == selected }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    Column(modifier = modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("游戏版本", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (latestRelease.isNotBlank()) {
                TextButton(
                    onClick = { onSelect(latestRelease) },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                ) {
                    Text("最新 $latestRelease", color = Green, fontSize = 12.sp)
                }
            }
        }

        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("搜索版本号，如 1.21.11 / 26.3 ...") },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = TextFaint) },
            shape = RoundedCornerShape(10.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = CardBg,
                unfocusedContainerColor = CardBg,
                focusedIndicatorColor = Outline,
                unfocusedIndicatorColor = Outline,
            ),
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(null, "release", "snapshot", "old_beta", "old_alpha").forEach { t ->
                FilterChip(
                    selected = typeFilter == t,
                    onClick = { typeFilter = t },
                    label = { Text(t?.let { typeLabel(it) } ?: "全部", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Green.copy(alpha = 0.2f),
                        selectedLabelColor = Green,
                        containerColor = CardBg,
                        labelColor = TextDim,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = typeFilter == t,
                        borderColor = Outline,
                        selectedBorderColor = GreenDim,
                    ),
                )
            }
        }

        Box(Modifier.fillMaxSize()) {
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("没有匹配的版本", color = TextFaint, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = PaddingValues(2.dp),
                ) {
                    items(filtered, key = { it.id }) { v ->
                        VersionRow(v, selected = v.id == selected, enabled = !busy, onClick = { onSelect(v.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionRow(v: ManifestVersion, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val date = v.releaseTime.take(10)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Green.copy(alpha = 0.13f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                v.id,
                color = if (selected) Green else Color(0xFFE6E9EF),
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (date.isNotBlank()) {
                Text(date, color = TextFaint, fontSize = 11.sp)
            }
        }
        TypeBadge(v.type)
    }
}

// ---------- 主屏幕 ----------

@Composable
fun LauncherScreen(model: LauncherModel = remember { LauncherModel() }) {
    val s by model.state.collectAsState()
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Green,
            onPrimary = Color(0xFF0C2410),
            secondary = Color(0xFF9CCC9F),
            background = Bg,
            onBackground = Color(0xFFE6E9EF),
            surface = Bg,
            onSurface = Color(0xFFE6E9EF),
            outline = Outline,
        ),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Bg, contentColor = Color(0xFFE6E9EF)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Header(s.busy, onRefresh = { model.refresh() })

                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 左：版本选择
                    Card(
                        modifier = Modifier.width(340.dp).fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBg),
                    ) {
                        VersionPicker(
                            versions = s.versions,
                            selected = s.selected,
                            latestRelease = s.latestRelease,
                            busy = s.busy != null,
                            onSelect = { model.selectVersion(it) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // 右：版本信息 / 操作 / 进度 / 日志
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VersionInfoCard(s, onEnsureJava = { model.ensureJava() })
                        ActionButtons(s, onInstall = { model.install() }, onLaunch = { model.launch() })
                        s.error?.let { msg ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Danger.copy(alpha = 0.1f)),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("⚠ $msg", color = Danger, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { model.dismissError() }) { Text("关闭") }
                                }
                            }
                        }
                        LogPanel(s.lines, modifier = Modifier.weight(1f).heightIn(min = 160.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(busy: String?, onRefresh: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Green),
            contentAlignment = Alignment.Center,
        ) {
            Text("MC", color = Color(0xFF0C2410), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Minecraft 启动器", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "数据目录 ${LauncherPaths.dataDir()}",
                color = TextFaint,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.weight(1f))
        busy?.let {
            CircularProgressIndicator(
                Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Green,
            )
            Spacer(Modifier.width(8.dp))
            Text(it, color = TextDim, fontSize = 13.sp)
            Spacer(Modifier.width(12.dp))
        }
        IconButton(onClick = onRefresh) {
            Icon(Icons.Filled.Refresh, "刷新版本清单", tint = TextDim)
        }
    }
}

@Composable
private fun VersionInfoCard(s: LauncherModel.State, onEnsureJava: () -> Unit) {
    val selectedMeta = s.versions.firstOrNull { it.id == s.selected }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (s.selected.isBlank()) {
                Text("从左侧选择一个版本", color = TextFaint, fontSize = 14.sp)
                return@Column
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.selected, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                selectedMeta?.let { TypeBadge(it.type) }
                if (selectedMeta?.releaseTime?.isNotBlank() == true) {
                    Spacer(Modifier.width(10.dp))
                    Text(selectedMeta.releaseTime.take(10), color = TextFaint, fontSize = 12.sp)
                }
            }

            s.info?.let { info ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    StatItem("所需 Java", info.javaMajorVersion?.toString() ?: s.requiredJava?.toString() ?: "?")
                    StatItem("libraries", info.libraries.size.toString())
                    StatItem("assets", s.assetCount.toString())
                    StatItem("客户端 jar", info.client?.size?.let { fmt(it) } ?: "?")
                }

                val java = s.javaInstall
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        java != null -> Text(
                            "✔ JRE ${java.major} 已就绪 · ${java.source} · ${java.home}",
                            color = Green,
                            fontSize = 13.sp,
                        )
                        s.requiredJava != null -> {
                            Text(
                                "✘ 本地未找到 Java ${s.requiredJava}",
                                color = Danger,
                                fontSize = 13.sp,
                            )
                            Spacer(Modifier.width(10.dp))
                            TextButton(onClick = onEnsureJava) {
                                Text("下载 Temurin JRE", color = Green, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (s.progress == null && s.busy == null) {
                        Text(
                            if (s.installed) "文件已就绪" else "文件未下载",
                            color = if (s.installed) Green else TextFaint,
                            fontSize = 12.sp,
                        )
                    }
                }
            } ?: run {
                if (s.busy == null && s.error == null) {
                    Text("加载版本信息中 …", color = TextFaint, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = TextFaint, fontSize = 11.sp)
        Text(value, color = Color(0xFFE6E9EF), fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ActionButtons(s: LauncherModel.State, onInstall: () -> Unit, onLaunch: () -> Unit) {
    val downloading = s.busy != null && s.progress != null
    val launching = s.busy != null && s.lines.isNotEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
                onClick = onInstall,
                enabled = s.info != null && s.busy == null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF232B36),
                    contentColor = Color(0xFFDDE4EE),
                    disabledContainerColor = Color(0xFF1B212B),
                    disabledContentColor = Color(0xFF5A6472),
                ),
                modifier = Modifier.height(46.dp),
            ) {
                if (downloading) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("下载中 …", fontWeight = FontWeight.SemiBold)
                } else {
                    Text(
                        if (s.installed) "重新校验文件" else "下载游戏文件",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Button(
                onClick = onLaunch,
                enabled = s.installed && s.javaInstall != null && s.busy == null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color(0xFF0C2410)),
                modifier = Modifier.height(46.dp),
            ) {
                if (launching) {
                    CircularProgressIndicator(
                        Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF0C2410),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("游戏运行中 …", fontWeight = FontWeight.Bold)
                } else {
                    Text("▶ 启动游戏", fontWeight = FontWeight.Bold)
                }
            }
            Text(
                s.status.orEmpty(),
                color = TextDim,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        s.progress?.let { p ->
            if (p.total > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { (p.bytesDone.toFloat() / p.bytesTotal.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Green,
                        trackColor = Outline,
                    )
                    Row {
                        Text(
                            "文件 ${p.finished}/${p.total}" +
                                (if (p.skipped > 0) "（跳过 ${p.skipped}）" else "") +
                                " · ${fmt(p.bytesDone)} / ${fmt(p.bytesTotal)}",
                            color = TextDim,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (p.failed > 0) {
                            Text("失败 ${p.failed}", color = Danger, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogPanel(lines: List<String>, modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LogBg),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("运行日志", color = TextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Text("${lines.size} 行 · stdout / stderr", color = TextFaint, fontSize = 11.sp)
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
            ) {
                if (lines.isEmpty()) {
                    Text("（启动游戏后，输出将显示在这里）", color = TextFaint, fontSize = 12.sp)
                } else {
                    lines.forEach { line ->
                        val err = line.startsWith("[ERR]")
                        Text(
                            line,
                            color = when {
                                err -> Danger
                                line.startsWith("[OUT]") -> Color(0xFFC9D1DC)
                                else -> TextDim
                            },
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp,
                        )
                    }
                }
            }
        }
    }
}

private fun fmt(bytes: Long): String = when {
    bytes >= 1048576 -> "%.1f MB".format(bytes / 1048576.0)
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
