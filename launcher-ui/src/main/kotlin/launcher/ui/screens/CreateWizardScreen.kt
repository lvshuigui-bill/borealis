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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import launcher.core.JavaVersions
import launcher.ui.DialogField
import launcher.ui.LauncherModel
import launcher.ui.SystemDialogs
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.PathField
import launcher.ui.design.RadioDot
import launcher.ui.design.SearchField
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.T
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.VScrollColumn
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.model.ContentTab
import launcher.ui.model.Loader
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.VersionFilter
import launcher.ui.model.WizardSource
import java.nio.file.Path

@Composable
fun CreateWizardScreen(state: State, model: LauncherModel) {
    val w = state.wizard
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 520.dp
    Column(Modifier.fillMaxSize().padding(if (compact) 12.dp else 20.dp)) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(C.panel.copy(alpha = .72f))
                .border(1.dp, Color.White.copy(alpha = .07f), RoundedCornerShape(24.dp)),
        ) {
            Row(
                Modifier.fillMaxWidth().height(if (compact) 64.dp else 72.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconBtn(Icons.Outlined.ChevronLeft, "返回", { model.wizardBack() }, tint = C.tx2, size = 30.dp, iconSize = 17.dp)
                Column {
                    Text("创建实例", color = C.tx1, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp)
                    Text("三步完成，随时可以返回修改", color = C.tx4, fontSize = 10.sp)
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepLabel(1, "版本与加载器", w.source == WizardSource.GAME_VERSION && w.step == 1)
                    StepConnector(w.step > 1)
                    StepLabel(2, "实例信息", w.source == WizardSource.GAME_VERSION && w.step == 2)
                    StepConnector(w.step > 2)
                    StepLabel(3, "运行配置", w.source == WizardSource.GAME_VERSION && w.step == 3)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    Modifier.width(272.dp).fillMaxHeight().background(C.bg.copy(alpha = .45f)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text("来源", color = C.tx3, fontSize = T.s10, letterSpacing = 1.5.sp)
                    SourceOption(WizardSource.GAME_VERSION, Icons.Outlined.Tag, "游戏版本", "正式版 / 快照", w.source == WizardSource.GAME_VERSION) {
                        model.wizardSetSource(WizardSource.GAME_VERSION)
                    }
                    SourceOption(WizardSource.MODPACK, Icons.Outlined.Layers, "整合包", "Modrinth / CF", w.source == WizardSource.MODPACK) {
                        model.wizardSetSource(WizardSource.MODPACK)
                    }
                    SourceOption(WizardSource.IMPORT, Icons.Outlined.Inventory2, "导入文件", ".mrpack 文件", w.source == WizardSource.IMPORT) {
                        model.wizardSetSource(WizardSource.IMPORT)
                    }
                    Spacer(Modifier.height(4.dp))
                    if (!compact) {
                        Text(
                            "下载与校验进度显示在底部启动栏。",
                            color = C.tx4,
                            fontSize = 10.sp,
                            lineHeight = 15.sp,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (!compact) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.inset).padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (w.source == WizardSource.GAME_VERSION) {
                            Text("当前选择", color = C.tx4, fontSize = T.s10)
                            Text(
                                buildString {
                                    append(w.selectedVersion.ifBlank { "尚未选择" })
                                    append(" · ")
                                    append(if (w.loader == Loader.VANILLA) "原版" else w.loader.label)
                                },
                                color = C.accSoft,
                                fontSize = T.s11,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text("创建方式", color = C.tx4, fontSize = T.s10)
                            Text(if (w.source == WizardSource.MODPACK) "整合包市场" else "本地 .mrpack", color = C.accSoft, fontSize = T.s11, fontWeight = FontWeight.SemiBold)
                            Text("自动创建独立实例", color = C.tx3, fontSize = 10.sp)
                        }
                    }
                    }
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(C.strokeInput))
                VScrollColumn(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    when {
                        w.source == WizardSource.MODPACK -> WizardModpackSource()
                        w.source == WizardSource.IMPORT -> WizardImportSource()
                        w.step == 1 -> WizardStepVersion(state, model, compact)
                        w.step == 2 -> WizardStepInfo(state, model)
                        else -> WizardStepRuntime(state, model)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
            Row(
                Modifier.fillMaxWidth().height(if (compact) 64.dp else 72.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Text(
                    when {
                        w.source == WizardSource.MODPACK -> "整合包会创建独立实例，并按包内清单下载模组、展开 overrides。"
                        w.source == WizardSource.IMPORT -> "支持 Modrinth 格式 .mrpack；解析与校验在下载托盘中可见。"
                        w.step == 1 -> "步骤 2：名称 / 图标 / 实例目录 · 步骤 3：内存 / Java / JVM 参数"
                        w.step == 2 -> "目录留空将自动生成；图标可随时在实例列表中修改"
                        else -> "创建后将自动下载游戏文件、加载器与 Java"
                    },
                    color = C.tx4,
                    fontSize = T.s11,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Btn("取消", { model.closeWizard() }, kind = BtnKind.SECONDARY, height = 38.dp, fontSize = 12f)
                if (w.source == WizardSource.GAME_VERSION && w.step > 1) {
                    Btn("上一步", { model.wizardBack() }, kind = BtnKind.SECONDARY, height = 38.dp, fontSize = 12f)
                }
                when (w.source) {
                    WizardSource.MODPACK -> Btn(
                        "浏览整合包",
                        {
                            model.closeWizard()
                            model.openPage(Page.STORE)
                            model.setStoreTab(ContentTab.MODPACKS)
                        },
                        kind = BtnKind.PRIMARY,
                        height = 38.dp,
                        fontSize = 12f,
                    )
                    WizardSource.IMPORT -> Btn(
                        "选择 .mrpack",
                        { chooseMrpack { path -> model.importMrpack(path); model.closeWizard() } },
                        kind = BtnKind.PRIMARY,
                        height = 38.dp,
                        fontSize = 12f,
                    )
                    else -> Btn(
                        if (w.step < 3) "下一步" else "创建实例",
                        { if (w.step < 3) model.wizardNext() else model.finishWizard() },
                        kind = BtnKind.PRIMARY,
                        height = 38.dp,
                        fontSize = 12f,
                        enabled = !w.creating,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun WizardModpackSource() {
    WizardSourceHero(
        icon = Icons.Outlined.Layers,
        title = "从整合包市场创建实例",
        desc = "浏览 Modrinth 整合包，安装时自动创建独立实例并下载包内模组。",
    ) {
        SourceBullet("按整合包声明的 Minecraft 版本与 Fabric 加载器创建实例")
        SourceBullet("展开 overrides / client-overrides，下载清单内全部客户端文件")
        SourceBullet("安装完成后可直接在模组管理中查看并启停模组")
    }
    Spacer(Modifier.height(14.dp))
    Text("点击右下角「浏览整合包」进入市场；CurseForge 需要 API Key，当前使用 Modrinth 数据源。", color = C.tx4, fontSize = T.s10, lineHeight = 16.sp)
}

@Composable
private fun WizardImportSource() {
    WizardSourceHero(
        icon = Icons.Outlined.Inventory2,
        title = "导入本地整合包",
        desc = "选择 Modrinth 格式的 .mrpack 文件，解析后创建独立实例。",
    ) {
        SourceBullet("读取 modrinth.index.json，校验 Minecraft 与 Fabric 版本")
        SourceBullet("展开 overrides，按 SHA-1 下载全部客户端文件")
        SourceBullet("支持从 Modrinth 下载的整合包；.zip 与实例目录导入稍后提供")
    }
    Spacer(Modifier.height(14.dp))
    Text("点击右下角「选择 .mrpack」打开文件选择器。", color = C.tx4, fontSize = T.s10, lineHeight = 16.sp)
}

@Composable
private fun WizardSourceHero(
    icon: ImageVector,
    title: String,
    desc: String,
    bullets: @Composable () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.inset).border(1.dp, C.strokeInput, RoundedCornerShape(14.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(C.accBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = C.accSoft, modifier = Modifier.size(22.dp))
        }
        Text(title, color = C.tx1, fontSize = T.s15, fontWeight = FontWeight.Bold)
        Text(desc, color = C.tx3, fontSize = T.s115, lineHeight = 18.sp)
        Spacer(Modifier.height(2.dp))
        bullets()
    }
}

@Composable
private fun SourceBullet(text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(top = 6.dp).size(4.dp).clip(RoundedCornerShape(2.dp)).background(C.acc))
        Text(text, color = C.tx2, fontSize = T.s11, lineHeight = 17.sp)
    }
}

private fun chooseMrpack(onPick: (Path) -> Unit) {
    SystemDialogs.pickFile("选择整合包", "mrpack")?.let(onPick)
}

@Composable
private fun StepLabel(step: Int, label: String, active: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(if (active) C.accStrong else C.inset).border(1.dp, if (active) C.acc.copy(alpha = .5f) else C.strokeInput, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$step",
                color = if (active) Color(0xFF0A1020) else C.tx4,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            label,
            color = if (active) C.tx1 else C.tx3,
            fontSize = T.s115,
            lineHeight = 16.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun StepConnector(done: Boolean) {
    Box(Modifier.width(18.dp).height(1.dp).background(if (done) C.ok.copy(alpha = .7f) else C.strokeStrong))
}

@Composable
private fun SourceOption(source: WizardSource, icon: ImageVector, title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) Brush.horizontalGradient(listOf(C.accBgStrong, C.accBg.copy(alpha = .25f))) else SolidColor(C.panel.copy(alpha = .6f)))
            .border(1.dp, if (selected) C.acc.copy(alpha = .4f) else C.strokeInput, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(if (selected) C.accBgStrong else C.inset),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (selected) C.accSoft else C.tx3, modifier = Modifier.size(15.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(title, color = C.tx1, fontSize = T.s12, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(1.dp))
            Text(desc, color = C.tx4, fontSize = T.s10, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RadioDot(selected, onClick)
    }
}

@Composable
private fun WizardStepVersion(state: State, model: LauncherModel, compact: Boolean = false) {
    val w = state.wizard
    val versions = state.manifest
        .filter { it.type == w.versionType.type }
        .filter { w.versionQuery.isBlank() || it.id.contains(w.versionQuery, true) }
        .take(20)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Column {
            Text("游戏版本", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.Bold)
            Text("选择要安装的 Minecraft 版本 · 共 ${versions.size} 个可选", color = C.tx4, fontSize = T.s10)
        }
        Spacer(Modifier.weight(1f))
        Segmented(
            options = VersionFilter.entries.map {
                SegOption(
                    it.name,
                    when (it) {
                        VersionFilter.OLD_BETA -> "Beta"
                        VersionFilter.OLD_ALPHA -> "Alpha"
                        else -> it.label
                    },
                )
            },
            selected = w.versionType.name,
            onSelect = { model.wizardSetVersionType(VersionFilter.valueOf(it)) },
        )
    }
    Spacer(Modifier.height(if (compact) 6.dp else 9.dp))
    SearchField(w.versionQuery, { model.wizardSetQuery(it) }, "搜索版本号，如 1.21 / 1.8", modifier = Modifier.fillMaxWidth(), height = if (compact) 30.dp else 36.dp)
    Spacer(Modifier.height(8.dp))
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(w.selectedVersion, versions.size) {
        // 只在选中行不在可视范围内时才滚动，避免选择后列表跳顶
        val idx = versions.indexOfFirst { it.id == w.selectedVersion }
        if (idx < 0) return@LaunchedEffect
        val visible = listState.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return@LaunchedEffect
        if (idx < visible.first().index || idx > visible.last().index) {
            listState.animateScrollToItem(idx)
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(if (compact) 94.dp else 138.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(C.inset)
            .border(1.dp, C.strokeInput, RoundedCornerShape(12.dp)),
    ) {
        LazyScrollArea(Modifier.fillMaxSize().padding(5.dp), state = listState) {
            items(versions.size) { idx ->
                val v = versions[idx]
                val meta = state.versionMeta[v.id]
                val on = w.selectedVersion == v.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(if (compact) 38.dp else 42.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (on) C.accBg else Color.Transparent)
                        .clickable { model.wizardSelectVersion(v.id) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(v.id, color = C.tx1, fontSize = T.s125, lineHeight = 17.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Text(v.releaseTime.take(10), color = C.tx4, fontSize = T.s10)
                    Chip("Java ${meta?.javaMajor ?: JavaVersions.fallbackMajorFor(v.id)}", Tone.DIM)
                    Text(meta?.clientSize?.let { fmtBytes(it) } ?: "—", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(58.dp))
                    if (on) Icon(Icons.Outlined.Check, null, tint = C.accSoft, modifier = Modifier.size(14.dp)) else Spacer(Modifier.width(14.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(9.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("加载器", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.Bold)
        Text("一个实例一种加载器", color = C.tx4, fontSize = T.s10)
        Spacer(Modifier.weight(1f))
        if (w.loader == Loader.FABRIC) {
            Text("Fabric 版本", color = C.tx4, fontSize = T.s10)
            SelectField(
                text = w.loaderVersion ?: state.loaderVersions.firstOrNull() ?: "自动（最新）",
                options = state.loaderVersions.map { SelectOption(it, it) },
                onSelect = { model.wizardSetLoaderVersion(it) },
                width = 190.dp,
                height = 32.dp,
                fontSize = 11.5f,
                maxPopupHeight = 250.dp,
                enabled = state.loaderVersions.isNotEmpty(),
            )
        }
    }
    Spacer(Modifier.height(7.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WizardLoaderTile(Loader.VANILLA, "grass", w.loader, Modifier.weight(1f), compact) { model.wizardSetLoader(Loader.VANILLA) }
        WizardLoaderTile(Loader.FABRIC, "fabric", w.loader, Modifier.weight(1f), compact) { model.wizardSetLoader(Loader.FABRIC) }
        WizardLoaderTile(Loader.FORGE, "anvil", w.loader, Modifier.weight(1f), compact) { model.wizardSetLoader(Loader.FORGE) }
        WizardLoaderTile(Loader.NEOFORGE, "blast", w.loader, Modifier.weight(1f), compact) { model.wizardSetLoader(Loader.NEOFORGE) }
        WizardLoaderTile(Loader.OPTIFINE, "glass", w.loader, Modifier.weight(1f), compact) { model.wizardSetLoader(Loader.OPTIFINE) }
    }
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun WizardLoaderTile(loader: Loader, icon: String, current: Loader, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val on = current == loader
    Column(
        modifier
            .height(if (compact) 58.dp else 82.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) C.accBg else C.inset)
            .border(1.dp, if (on) C.acc.copy(alpha = .55f) else C.strokeInput, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BlockIcon(icon, if (compact) 20.dp else 24.dp, radius = 7.dp)
        Spacer(Modifier.height(2.dp))
        Text(loader.label, color = if (on) C.tx1 else C.tx2, fontSize = 10.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)

    }
}
@Composable
private fun WizardStepInfo(state: State, model: LauncherModel) {
    val w = state.wizard
    Text("实例信息", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DialogField("实例名称", w.name, { model.wizardSetName(it) }, placeholder = "例如：生存主实例")
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("实例目录", color = C.tx3, fontSize = T.s11, letterSpacing = 0.6.sp)
                PathField(
                    value = w.dir,
                    onValueChange = { model.wizardSetDir(it) },
                    onBrowse = {
                        SystemDialogs.pickDirectory("选择实例目录", w.dir)?.let { model.wizardSetDir(it.toString()) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "留空自动生成",
                    height = 40.dp,
                )
                Text("留空时自动创建在默认实例目录下", color = C.tx4, fontSize = T.s10)
            }
            Spacer(Modifier.height(2.dp))
            Text("图标", color = C.tx3, fontSize = T.s11, letterSpacing = 0.6.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("grass", "planks", "glowstone", "bookshelf", "tnt", "dirt").forEach { key ->
                    val on = w.icon == key
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (on) C.accBg else C.inset)
                            .border(1.dp, if (on) C.acc.copy(alpha = .6f) else C.strokeInput, RoundedCornerShape(10.dp))
                            .clickable { model.wizardSetIcon(key) }
                            .padding(5.dp),
                    ) {
                        BlockIcon(key, 32.dp, radius = 7.dp)
                    }
                }
            }
        }
        Column(
            Modifier.width(240.dp).clip(RoundedCornerShape(12.dp)).background(C.inset).padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("将要创建", color = C.tx4, fontSize = T.s10, letterSpacing = 0.8.sp)
            BlockIcon(w.icon, 44.dp, radius = 11.dp)
            Text(w.name.ifBlank { "未命名实例" }, color = C.tx1, fontSize = T.s135, fontWeight = FontWeight.Bold)
            Text("${w.selectedVersion} · ${if (w.loader == Loader.VANILLA) "原版" else w.loader.label}", color = C.accSoft, fontSize = T.s115)
            Text("目录", color = C.tx4, fontSize = T.s10)
            Text(w.dir.ifBlank { "自动生成" }, color = C.tx3, fontSize = T.s10, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WizardStepRuntime(state: State, model: LauncherModel) {
    val w = state.wizard
    var memory by remember(w.memoryMb) { mutableIntStateOf(w.memoryMb) }
    var jvm by remember(w.jvmArgs) { mutableStateOf(w.jvmArgs) }
    var java by remember(w.javaMajor) { mutableStateOf(w.javaMajor?.toString() ?: "auto") }
    var fabricApi by remember(w.fabricApi) { mutableStateOf(w.fabricApi) }

    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(C.inset)
                    .border(1.dp, C.strokeInput, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("内存分配", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Chip("$memory MB", Tone.ACC)
                }
                Slider(
                    value = memory.toFloat(),
                    onValueChange = { memory = (it / 256).toInt() * 256; model.wizardSetMemory(memory) },
                    valueRange = 1024f..16384f,
                    colors = SliderDefaults.colors(thumbColor = C.acc, activeTrackColor = C.accStrong, inactiveTrackColor = C.strokeStrong),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2048, 4096, 6144, 8192).forEach { mb ->
                        Text(
                            "${mb / 1024} GB",
                            color = if (memory == mb) C.accSoft else C.tx3,
                            fontSize = T.s10,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (memory == mb) C.accBg else C.panel)
                                .border(1.dp, if (memory == mb) C.acc.copy(alpha = .35f) else C.strokeInput, RoundedCornerShape(6.dp))
                                .clickable { memory = mb; model.wizardSetMemory(mb) }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Java 运行时", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
                        Text("自动挑选匹配该版本的主版本", color = C.tx4, fontSize = T.s10, lineHeight = 14.sp)
                    }
                    SelectField(
                        text = if (java == "auto") "自动（Java ${JavaVersions.fallbackMajorFor(w.selectedVersion)}）" else "Java $java",
                        options = buildList {
                            add(SelectOption("auto", "自动（跟随版本）"))
                            state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java $it")) }
                        },
                        onSelect = { java = it; model.wizardSetJava(it.toIntOrNull()) },
                        width = 200.dp,
                        height = 32.dp,
                        fontSize = 11.5f,
                        maxPopupHeight = 220.dp,
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("JVM 参数", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
                    BasicTextField(
                        value = jvm,
                        onValueChange = { jvm = it; model.wizardSetJvm(it) },
                        textStyle = TextStyle(color = C.tx1, fontSize = T.s115, fontFamily = FontFamily.Monospace),
                        cursorBrush = SolidColor(C.acc),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(9.dp)).background(C.panel).border(1.dp, C.strokeInput, RoundedCornerShape(9.dp)).padding(10.dp),
                        decorationBox = { inner ->
                            Box {
                                if (jvm.isEmpty()) Text("-XX:+UseG1GC -XX:MaxGCPauseMillis=50", color = C.tx4, fontSize = T.s115, fontFamily = FontFamily.Monospace)
                                inner()
                            }
                        },
                    )
                }
                if (w.loader == Loader.FABRIC) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        ToggleSwitch(fabricApi, { fabricApi = it; model.wizardSetFabricApi(it) })
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("同时安装 Fabric API", color = C.tx2, fontSize = T.s11)
                            Text("多数模组的前置依赖，装完即可直接加模组", color = C.tx4, fontSize = T.s10, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }
        Column(
            Modifier.width(250.dp).clip(RoundedCornerShape(12.dp)).background(C.inset).border(1.dp, C.strokeInput, RoundedCornerShape(12.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text("创建摘要", color = C.tx4, fontSize = T.s10, letterSpacing = 0.8.sp)
            BlockIcon(w.icon, 40.dp, radius = 10.dp)
            Text(w.name.ifBlank { "未命名实例" }, color = C.tx1, fontSize = T.s135, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            SummaryLine("版本", w.selectedVersion)
            SummaryLine("加载器", if (w.loader == Loader.VANILLA) "原版" else "${w.loader.label} ${w.loaderVersion ?: "自动"}")
            SummaryLine("内存", "$memory MB")
            SummaryLine("Java", if (java == "auto") "自动" else "Java $java")
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
            Spacer(Modifier.height(2.dp))
            Text(
                "创建后按官方清单下载游戏文件，进度显示在底部启动栏。",
                color = C.tx4,
                fontSize = T.s10,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = C.tx4, fontSize = T.s10, modifier = Modifier.width(48.dp))
        Text(value, color = C.tx2, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
