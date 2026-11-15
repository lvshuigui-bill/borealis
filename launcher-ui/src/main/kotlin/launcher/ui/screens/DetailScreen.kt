package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.ui.FileDialogs
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.EmptyState
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.MenuDivider
import launcher.ui.design.MenuItem
import launcher.ui.design.ModIcon
import launcher.ui.design.PopupMenu
import launcher.ui.design.SearchField
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.TextAction
import launcher.ui.design.Tone
import launcher.ui.design.VScrollColumn
import kotlinx.coroutines.launch
import launcher.ui.design.fmtBytes
import launcher.ui.design.fmtDate
import launcher.ui.design.relativeFromIso
import launcher.ui.model.*
import launcher.ui.model.DetailTab
import launcher.ui.model.ModEntry
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.VersionFilter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DetailScreen(state: State, model: LauncherModel) {
    val inst = state.selected
    if (inst == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("实例不存在", color = C.tx3, fontSize = 13.sp)
        }
        return
    }
    LaunchedEffect(state.detailTab) {
        if (state.detailTab == DetailTab.VERSIONS && state.manifest.isEmpty()) model.loadVersionMetas()
    }
    Column(Modifier.fillMaxSize().padding(horizontal = D.pageH, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DetailHead(state, model)
        DetailTabs(state, model)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (state.detailTab) {
                DetailTab.MODS -> ModsTab(state, model)
                DetailTab.VERSIONS -> VersionsTab(state, model)
                DetailTab.FILES -> FilesTab(state, model)
                DetailTab.GAME_SETTINGS -> SettingsTab(state, model)
                DetailTab.MULTIPLAYER -> MultiplayerTab(state, model)
                DetailTab.NOTES -> NotesTab(state, model)
            }
        }
    }
}

@Composable
private fun DetailHead(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        BlockIcon(inst.icon, 52.dp, radius = 12.dp)
        Column(Modifier.weight(1f)) {
            Text(inst.name, color = C.tx1, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(inst.versionId, color = C.tx2, fontSize = 12.sp)
                MetaSep()
                Text(inst.loaderLabel + (inst.loaderVersion?.let { " " + it } ?: ""), color = C.tx2, fontSize = 12.sp)
                MetaSep()
                Text(state.javaInstall?.let { "Java " + it.major } ?: "Java 未检测", color = C.tx2, fontSize = 12.sp)
                MetaSep()
                Text(
                    if (state.installed) "● 文件已校验" else "● 文件未下载",
                    color = if (state.installed) C.ok else C.warn,
                    fontSize = 12.sp,
                )
            }
        }
        IconBtn(Icons.Outlined.Folder, "打开文件夹", { model.openInstanceFolder(inst) }, bordered = true, size = 34.dp, tint = C.tx2)
        Btn("实例设置", { model.selectDetailTab(DetailTab.GAME_SETTINGS) }, kind = BtnKind.SECONDARY, height = 34.dp, icon = Icons.Outlined.Tune)
        Btn("启动游戏", { model.launch() }, kind = BtnKind.PRIMARY, height = 38.dp, fontSize = 13f, icon = Icons.Filled.PlayArrow)
    }
}

@Composable
private fun MetaSep() {
    Box(Modifier.size(3.dp).clip(RoundedCornerShape(2.dp)).background(C.line3))
}

@Composable
private fun DetailTabs(state: State, model: LauncherModel) {
    Row(
        Modifier.fillMaxWidth().height(37.dp).drawBehindBottom().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        DetailTab.entries.forEach { tab ->
            val on = state.detailTab == tab
            Column(
                Modifier.height(37.dp).width(androidx.compose.foundation.layout.IntrinsicSize.Max).pointerInput(tab) { detectTapGestures { model.selectDetailTab(tab) } },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Row(
                    Modifier.weight(1f).padding(bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        tabShort(tab),
                        color = if (on) C.tx1 else C.tx3,
                        fontSize = 12.5.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    if (tab == DetailTab.MODS && state.mods.isNotEmpty()) {
                        Box(
                            Modifier.height(17.dp).clip(RoundedCornerShape(5.dp)).background(if (on) C.blue50 else C.surface3).padding(horizontal = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(state.mods.size.toString(), color = if (on) C.blue700 else C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(if (on) C.blue else Color.Transparent))
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

private fun Modifier.drawBehindBottom(): Modifier = this.drawBehind {
    drawLine(C.line, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), 1.dp.toPx())
}

private fun tabShort(tab: DetailTab): String = when (tab) {
    DetailTab.MODS -> "模组"
    DetailTab.VERSIONS -> "版本"
    DetailTab.FILES -> "游戏文件"
    DetailTab.GAME_SETTINGS -> "设置"
    DetailTab.MULTIPLAYER -> "联机"
    DetailTab.NOTES -> "备注"
}

// ---------------------------------------------------------------------------
// 模组
// ---------------------------------------------------------------------------

private enum class ModFilter(val label: String) { ALL("全部"), ENABLED("已启用"), DISABLED("已停用") }

@Composable
private fun ModsTab(state: State, model: LauncherModel) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ModFilter.ALL) }
    val byFilter = state.mods.filter {
        when (filter) {
            ModFilter.ALL -> true
            ModFilter.ENABLED -> it.enabled
            ModFilter.DISABLED -> !it.enabled
        }
    }
    val list = byFilter.filter { query.isBlank() || it.name.contains(query, true) || it.modId.contains(query, true) }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        ModsPanel(state, model, list, query, { query = it }, filter, { filter = it }, Modifier.weight(1f).fillMaxHeight())
        Column(
            Modifier.width(306.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            InstanceInfoCard(state, Modifier.fillMaxWidth())
            DependenciesCard(state, model, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ModsPanel(
    state: State,
    model: LauncherModel,
    list: List<ModEntry>,
    query: String,
    onQuery: (String) -> Unit,
    filter: ModFilter,
    onFilter: (ModFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    SurfaceCard(modifier, padding = 0.dp) {
        Row(
            Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.width(230.dp)) {
                SearchField(query, onQuery, "搜索已装模组", height = 30.dp, fontSize = 12f)
            }
            Segmented(
                listOf(
                    SegOption(ModFilter.ALL.name, "全部 " + state.mods.size),
                    SegOption(ModFilter.ENABLED.name, "已启用 " + state.installedMods.size),
                    SegOption(ModFilter.DISABLED.name, "已停用 " + (state.mods.size - state.installedMods.size)),
                ),
                filter.name,
                { onFilter(ModFilter.valueOf(it)) },
                height = 30.dp,
            )
            Spacer(Modifier.weight(1f))
            Btn("导入模组", {
                scope.launch {
                    val files = FileDialogs.pickJars()
                    if (files.isNotEmpty()) model.importMods(files)
                }
            }, kind = BtnKind.PRIMARY, height = 30.dp, fontSize = 11.5f, icon = Icons.Outlined.Upload)
        }
        Divider()
        Row(
            Modifier.fillMaxWidth().height(36.dp).background(C.surface2).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.width(28.dp))
            Text("模组", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.weight(1f))
            Text("版本", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(92.dp))
            Text("状态", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(96.dp))
            Text("操作", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(100.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.modsLoading && state.mods.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("正在扫描模组…", color = C.tx3, fontSize = 12.sp)
                }
                state.mods.isEmpty() -> EmptyState(Icons.Outlined.Layers, "还没有模组", "从内容工坊安装，或把 .jar 导入到实例") {
                    Btn("去内容工坊", {
                        state.selected?.let { model.setStoreTarget(it.id) }
                        model.openPage(Page.STORE)
                    }, kind = BtnKind.PRIMARY, height = 30.dp, fontSize = 11.5f)
                }
                list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("没有匹配的模组", color = C.tx3, fontSize = 12.sp)
                }
                else -> LazyScrollArea(Modifier.fillMaxSize()) {
                    items(list) { mod ->
                        ModRow(mod, state, model)
                        Divider(color = C.surface3)
                    }
                }
            }
        }
        Divider()
        Row(
            Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(if (state.modsSelection.isEmpty()) "未选择模组" else "已选 " + state.modsSelection.size + " 个", color = C.tx3, fontSize = 11.sp)
            if (state.modsSelection.isNotEmpty()) {
                TextAction("启用", { model.setSelectedModsEnabled(true) })
                TextAction("禁用", { model.setSelectedModsEnabled(false) })
                TextAction("删除", { model.deleteSelectedMods() }, tint = C.err)
            }
            Spacer(Modifier.weight(1f))
            Text("共 " + state.mods.size + " 个模组 · 拖入 .jar 可直接安装", color = C.tx4, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ModRow(mod: ModEntry, state: State, model: LauncherModel) {
    var menu by remember(mod.fileName) { mutableStateOf(false) }
    val selected = mod.fileName in state.modsSelection
    val missing = mod.missingDependencies.isNotEmpty()
    Row(
        Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CheckBox(selected, {
            model.setModsSelection(if (selected) state.modsSelection - mod.fileName else state.modsSelection + mod.fileName)
        })
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModIcon(mod.name, mod.modId, 30.dp)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        mod.name,
                        color = if (mod.enabled) C.tx1 else C.tx3,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    when {
                        missing -> "缺少依赖：" + mod.missingDependencies.take(2).joinToString("、")
                        mod.description.isNotBlank() -> mod.description
                        else -> mod.modId
                    },
                    color = if (missing) C.err else C.tx3,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(mod.version, color = C.tx2, fontSize = 11.5.sp, modifier = Modifier.width(92.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.width(96.dp)) {
            when {
                missing -> Chip("缺依赖", Tone.ERR, dot = true)
                mod.enabled -> Chip("已启用", Tone.OK, dot = true)
                else -> Chip("已停用", Tone.GRAY)
            }
        }
        Row(Modifier.width(100.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            if (missing) {
                Text(
                    "修复",
                    color = C.err,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(D.r7))
                        .pointerInput(mod.fileName) {
                            detectTapGestures {
                                state.selected?.let { model.setStoreTarget(it.id) }
                                model.setStoreQuery(mod.missingDependencies.firstOrNull() ?: mod.name)
                                model.openPage(Page.STORE)
                            }
                        }
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
            Box {
                IconBtn(Icons.Outlined.MoreVert, "更多", { menu = true }, size = 26.dp, iconSize = 14.dp)
                PopupMenu(expanded = menu, onDismiss = { menu = false }, width = 190.dp) {
                    MenuItem(if (mod.enabled) "停用模组" else "启用模组", { menu = false; model.toggleMod(mod.fileName) })
                    MenuItem("打开 mods 目录", { menu = false; state.selected?.let { model.openPath(it.gameDir.resolve("mods")) } }, icon = Icons.Outlined.Folder)
                    MenuItem("复制文件名", { menu = false; model.copyText(mod.fileName) }, icon = Icons.Outlined.Description)
                    if (mod.missingDependencies.isNotEmpty()) {
                        MenuDivider()
                        MenuItem("去内容工坊找依赖", {
                            menu = false
                            state.selected?.let { model.setStoreTarget(it.id) }
                            model.setStoreQuery(mod.missingDependencies.first())
                            model.openPage(Page.STORE)
                        }, danger = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun InstanceInfoCard(state: State, modifier: Modifier = Modifier) {
    val inst = state.selected ?: return
    SurfaceCard(modifier, padding = 16.dp) {
        Text("实例信息", color = C.tx2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        KvRow("游戏版本", inst.versionId)
        KvRow("加载器", inst.loaderLabel + (inst.loaderVersion?.let { " " + it } ?: ""))
        KvRow("Java", state.javaInstall?.let { "Java " + it.major } ?: state.requiredJava?.let { "需要 Java " + it } ?: "未检测")
        KvRow("内存上限", (inst.memoryMb / 1024).toString() + " GB")
        KvRow("磁盘", fmtBytes(state.instanceSizes[inst.id] ?: 0L))
        KvRow("创建", fmtDate(inst.created))
    }
}

@Composable
private fun DependenciesCard(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    val missingMods = state.mods.filter { it.missingDependencies.isNotEmpty() }
    val disabled = state.mods.count { !it.enabled }
    SurfaceCard(modifier, padding = 16.dp) {
        Text("依赖关系", color = C.tx2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        if (missingMods.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(26.dp).clip(RoundedCornerShape(D.r7)).background(C.warnBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.WarningAmber, null, tint = C.warn, modifier = Modifier.size(13.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        missingMods.size.toString() + " 个模组缺少依赖，启动前需要处理。",
                        color = C.tx2,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "一键去内容工坊查找 →",
                        color = C.blue,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.pointerInput(Unit) {
                            detectTapGestures {
                                state.selected?.let { model.setStoreTarget(it.id) }
                                model.setStoreQuery(missingMods.first().missingDependencies.first())
                                model.openPage(Page.STORE)
                            }
                        },
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(D.r7)).background(C.okBg), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = C.ok, modifier = Modifier.size(13.dp))
                }
                Text("所有已启用模组的依赖完整。", color = C.tx2, fontSize = 11.5.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Divider(color = C.surface3)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.mods.filter { it.dependencies.isNotEmpty() }.take(4).forEach { mod ->
                val ok = mod.missingDependencies.isEmpty()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(5.dp).clip(RoundedCornerShape(3.dp)).background(if (ok) C.ok else C.err))
                    Text(
                        mod.name + " → " + mod.dependencies.take(2).joinToString("、") + if (ok) " 已满足" else " 缺失",
                        color = if (ok) C.tx3 else C.tx2,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (state.mods.none { it.dependencies.isNotEmpty() }) {
                Text("暂无依赖声明，模组可独立加载。", color = C.tx3, fontSize = 11.5.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Divider(color = C.surface3)
        Spacer(Modifier.height(10.dp))
        Text("兼容性检查", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .6.sp)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CheckLine(
                state.javaInstall != null,
                if (state.javaInstall != null) "Java " + state.javaInstall!!.major + " 与 " + (state.selected?.versionId ?: "—") + " 匹配"
                else "未检测到 Java " + (state.requiredJava ?: "—") + "，启动时会自动准备",
            )
            CheckLine((state.selected?.memoryMb ?: 0) >= 3072, "内存上限 " + ((state.selected?.memoryMb ?: 0) / 1024) + " GB · 建议 ≥ 3 GB")
            CheckLine(disabled == 0, disabled.toString() + " 个模组未启用")
        }
    }
}

@Composable
private fun CheckLine(ok: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(5.dp).clip(RoundedCornerShape(3.dp)).background(if (ok) C.ok else C.warn))
        Text(text, color = C.tx2, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun KvRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.tx3, fontSize = 11.5.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = C.tx1, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------------------
// 版本
// ---------------------------------------------------------------------------

@Composable
private fun VersionsTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var filter by remember { mutableStateOf(VersionFilter.RELEASE) }
    var query by remember { mutableStateOf("") }
    val versions = state.manifest
        .filter { it.type == filter.manifestType }
        .filter { query.isBlank() || it.id.contains(query, true) }
    SurfaceCard(Modifier.fillMaxSize(), padding = 0.dp) {
        Row(
            Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Segmented(VersionFilter.entries.map { SegOption(it.name, it.label) }, filter.name, {
                filter = VersionFilter.valueOf(it)
                model.loadVersionMetas(filter)
            }, height = 30.dp)
            Spacer(Modifier.weight(1f))
            Box(Modifier.width(200.dp)) {
                SearchField(query, { query = it }, "搜索版本", height = 30.dp, fontSize = 12f)
            }
            Btn("刷新清单", { model.loadVersionMetas(filter) }, kind = BtnKind.SECONDARY, height = 30.dp, fontSize = 11.5f, icon = Icons.Outlined.Refresh)
        }
        Divider()
        Row(
            Modifier.fillMaxWidth().height(36.dp).background(C.surface2).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("版本", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.weight(1f))
            Text("发布日期", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(120.dp))
            Text("所需 Java", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(90.dp))
            Text("操作", color = C.tx3, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .5.sp, modifier = Modifier.width(120.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (state.versionsLoading && versions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载版本清单…", color = C.tx3, fontSize = 12.sp) }
            } else {
                LazyScrollArea(Modifier.fillMaxSize()) {
                    items(versions) { v ->
                        val current = v.id == inst.versionId
                        val installed = state.installedVersions.contains(v.id)
                        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(v.id, color = if (current) C.blue700 else C.tx1, fontSize = 12.sp, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal)
                                if (current) Chip("当前", Tone.BLUE) else if (installed) Chip("已装", Tone.OK)
                            }
                            Text(v.releaseTime.take(10), color = C.tx3, fontSize = 11.5.sp, modifier = Modifier.width(120.dp))
                            Text(state.versionMeta[v.id]?.javaMajor?.toString() ?: "—", color = C.tx3, fontSize = 11.5.sp, modifier = Modifier.width(90.dp))
                            Row(Modifier.width(120.dp), horizontalArrangement = Arrangement.End) {
                                if (!current) {
                                    Btn(
                                        if (installed) "切换" else "下载并切换",
                                        { if (installed) model.switchVersion(v.id) else model.downloadAndSwitch(v.id) },
                                        kind = if (installed) BtnKind.SECONDARY else BtnKind.PRIMARY,
                                        height = 28.dp,
                                        fontSize = 10.5f,
                                    )
                                }
                            }
                        }
                        Divider(color = C.surface3)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 游戏文件 / 设置 / 联机 / 备注
// ---------------------------------------------------------------------------

@Composable
private fun FilesTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    SurfaceCard(Modifier.fillMaxSize(), padding = 22.dp) {
        Text("游戏文件", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text("实例文件清单与校验状态", color = C.tx3, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        FileRow("状态", if (state.installed) "已安装并校验" else "待下载")
        FileRow("游戏版本", inst.versionId)
        FileRow("加载器", inst.loaderLabel + (inst.loaderVersion?.let { " " + it } ?: ""))
        FileRow("所需 Java", state.requiredJava?.let { "Java " + it } ?: "—")
        FileRow("资源文件", state.assetCount.toString() + " 个")
        FileRow("实例目录", inst.dir)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("打开实例目录", { model.openInstanceFolder(inst) }, kind = BtnKind.SECONDARY, height = 34.dp, icon = Icons.Outlined.Folder)
            Btn("重新校验", { model.reverify() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Outlined.Refresh)
        }
    }
}

@Composable
private fun FileRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.tx3, fontSize = 12.sp, modifier = Modifier.width(140.dp))
        Text(value, color = C.tx1, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
    Divider(color = C.surface3)
}

@Composable
private fun SettingsTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var memory by remember(inst.id) { mutableStateOf(inst.memoryMb) }
    var jvm by remember(inst.id) { mutableStateOf(inst.jvmArgs) }
    var javaMajor by remember(inst.id) { mutableStateOf(inst.javaMajor) }
    SurfaceCard(Modifier.fillMaxSize(), padding = 22.dp) {
        Text("实例设置", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text("只影响这个实例，保存后立即生效", color = C.tx3, fontSize = 11.sp)
        Spacer(Modifier.height(18.dp))
        SettingRow("内存上限", "建议 4–8 GB") {
            Segmented(
                listOf(2048, 4096, 6144, 8192, 12288).map { SegOption(it.toString(), (it / 1024).toString() + " GB") },
                memory.toString(),
                { memory = it.toInt() },
            )
        }
        SettingRow("Java 运行时", "自动跟随版本清单或手动指定") {
            SelectField(
                javaMajor?.let { "Java " + it } ?: "自动",
                buildList {
                    add(SelectOption("auto", "自动（跟随版本清单）"))
                    state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java " + it)) }
                },
                { javaMajor = it.toIntOrNull() },
                width = 230.dp,
                height = 30.dp,
            )
        }
        SettingRow("JVM 参数", "附加参数会拼接在启动命令中") {
            Box(Modifier.width(360.dp)) {
                SearchField(jvm, { jvm = it }, "例如 -XX:+UseG1GC", height = 34.dp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row {
            Spacer(Modifier.weight(1f))
            Btn("保存设置", { model.updateInstanceSettings(memoryMb = memory, jvmArgs = jvm, javaMajor = javaMajor) }, kind = BtnKind.PRIMARY, height = 34.dp)
        }
    }
}

@Composable
private fun SettingRow(label: String, desc: String, control: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).drawBehindBottom(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(desc, color = C.tx3, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        control()
    }
}

@Composable
private fun MultiplayerTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    SurfaceCard(Modifier.fillMaxSize(), padding = 22.dp) {
        Text("联机", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "联机由游戏内的多人游戏入口发起。启动器负责准备一致的客户端版本与模组环境。",
            color = C.tx3,
            fontSize = 12.sp,
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn("打开实例目录", { model.openInstanceFolder(inst) }, kind = BtnKind.SECONDARY, height = 34.dp, icon = Icons.Outlined.Folder)
            Btn("启动游戏", { model.launch() }, kind = BtnKind.PRIMARY, height = 34.dp, icon = Icons.Filled.PlayArrow)
        }
    }
}

@Composable
private fun NotesTab(state: State, model: LauncherModel) {
    val inst = state.selected ?: return
    var text by remember(inst.id) { mutableStateOf(inst.notes) }
    SurfaceCard(Modifier.fillMaxSize(), padding = 22.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("备注", color = C.tx1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Btn("保存", { model.setNotes(text) }, kind = BtnKind.PRIMARY, height = 30.dp, fontSize = 11.5f)
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(D.r9))
                .background(C.surface3)
                .padding(12.dp),
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = TextStyle(color = C.tx1, fontSize = 12.5.sp, lineHeight = 20.sp),
                cursorBrush = SolidColor(C.blue),
                modifier = Modifier.fillMaxSize(),
                decorationBox = { inner ->
                    Box {
                        if (text.isBlank()) Text("记录这个实例的玩法、模组组合或注意事项…", color = C.tx4, fontSize = 12.sp)
                        inner()
                    }
                },
            )
        }
    }
}
