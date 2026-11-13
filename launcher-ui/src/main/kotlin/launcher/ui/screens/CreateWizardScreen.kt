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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.CheckBox
import launcher.ui.design.Chip
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.RadioDot
import launcher.ui.design.SearchField
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.T
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.fmtBytes
import launcher.ui.model.ContentTab
import launcher.ui.model.Loader
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.VersionFilter
import launcher.ui.model.WizardSource
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Path
import javax.swing.JFileChooser

@Composable
fun CreateWizardScreen(state: State, model: LauncherModel) {
    val w = state.wizard
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(C.panel)
                .border(1.dp, C.strokeInput, RoundedCornerShape(16.dp)),
        ) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconBtn(Icons.Outlined.ChevronLeft, "返回", { model.wizardBack() }, tint = C.tx2)
                Text("创建实例", color = C.tx1, fontSize = T.s14, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StepLabel(1, "版本与加载器", w.source == WizardSource.GAME_VERSION && w.step == 1)
                    Text("—", color = C.tx4, fontSize = T.s11)
                    StepLabel(2, "实例信息", w.source == WizardSource.GAME_VERSION && w.step == 2)
                    Text("—", color = C.tx4, fontSize = T.s11)
                    StepLabel(3, "运行配置", w.source == WizardSource.GAME_VERSION && w.step == 3)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    Modifier.width(292.dp).fillMaxHeight().background(C.bg.copy(alpha = .45f)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text("来源", color = C.tx3, fontSize = T.s10, letterSpacing = 1.5.sp)
                    SourceOption(WizardSource.GAME_VERSION, Icons.Outlined.Tag, "游戏版本", "Release / Snapshot 任选", w.source == WizardSource.GAME_VERSION) {
                        model.wizardSetSource(WizardSource.GAME_VERSION)
                    }
                    SourceOption(WizardSource.MODPACK, Icons.Outlined.Layers, "整合包", "浏览 Modrinth · CurseForge", w.source == WizardSource.MODPACK) {
                        model.wizardSetSource(WizardSource.MODPACK)
                    }
                    SourceOption(WizardSource.IMPORT, Icons.Outlined.Inventory2, "导入文件", ".mrpack · 其他格式稍后", w.source == WizardSource.IMPORT) {
                        model.wizardSetSource(WizardSource.IMPORT)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "整合包与导入复用同一条下载流水线：文件清单 → SHA-1 校验 → 就绪（下载中按钮进 S2，托盘可见）。",
                        color = C.tx4,
                        fontSize = T.s10,
                        lineHeight = 16.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(C.inset).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (w.source == WizardSource.GAME_VERSION) {
                            Text("当前选择", color = C.tx4, fontSize = T.s10)
                            Text(w.selectedVersion.ifBlank { "尚未选择版本" }, color = C.accSoft, fontSize = T.s12, fontWeight = FontWeight.Bold)
                            Text(
                                if (w.loader == Loader.VANILLA) "原版" else "${w.loader.label} ${w.loaderVersion ?: "自动"}",
                                color = C.tx3,
                                fontSize = T.s11,
                            )
                        } else {
                            Text("创建方式", color = C.tx4, fontSize = T.s10)
                            Text(if (w.source == WizardSource.MODPACK) "整合包市场" else "本地 .mrpack", color = C.accSoft, fontSize = T.s12, fontWeight = FontWeight.Bold)
                            Text("自动创建独立实例", color = C.tx3, fontSize = T.s11)
                        }
                    }
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(C.strokeInput))
                Column(Modifier.weight(1f).fillMaxHeight().padding(18.dp)) {
                    when {
                        w.source == WizardSource.MODPACK -> WizardModpackSource()
                        w.source == WizardSource.IMPORT -> WizardImportSource()
                        w.step == 1 -> WizardStepVersion(state, model)
                        w.step == 2 -> WizardStepInfo(state, model)
                        else -> WizardStepRuntime(state, model)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(C.strokeInput))
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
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
                )
                Spacer(Modifier.weight(1f))
                Btn("取消", { model.closeWizard() }, kind = BtnKind.SECONDARY, height = 34.dp, fontSize = 12f)
                if (w.source == WizardSource.GAME_VERSION && w.step > 1) {
                    Btn("上一步", { model.wizardBack() }, kind = BtnKind.SECONDARY, height = 34.dp, fontSize = 12f)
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
                        height = 34.dp,
                        fontSize = 12f,
                    )
                    WizardSource.IMPORT -> Btn(
                        "选择 .mrpack",
                        { chooseMrpack { path -> model.importMrpack(path); model.closeWizard() } },
                        kind = BtnKind.PRIMARY,
                        height = 34.dp,
                        fontSize = 12f,
                    )
                    else -> Btn(
                        if (w.step < 3) "下一步" else "创建实例",
                        { if (w.step < 3) model.wizardNext() else model.finishWizard() },
                        kind = BtnKind.PRIMARY,
                        height = 34.dp,
                        fontSize = 12f,
                        enabled = !w.creating,
                    )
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
    val dialog = FileDialog(null as Frame?, "选择整合包", FileDialog.LOAD)
    dialog.file = "*.mrpack"
    dialog.isVisible = true
    val picked = dialog.files?.firstOrNull()
    dialog.dispose()
    if (picked != null) onPick(picked.toPath())
}

@Composable
private fun StepLabel(step: Int, label: String, active: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).background(if (active) C.accStrong else C.inset),
            contentAlignment = Alignment.Center,
        ) {
            Text("$step", color = if (active) Color(0xFF0A1020) else C.tx4, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = if (active) C.tx1 else C.tx3, fontSize = T.s115, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun SourceOption(source: WizardSource, icon: ImageVector, title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) C.accBg else C.panel)
            .border(1.dp, if (selected) C.acc.copy(alpha = .45f) else C.strokeInput, RoundedCornerShape(10.dp))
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
        Column(Modifier.weight(1f)) {
            Text(title, color = C.tx1, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
            Text(desc, color = C.tx4, fontSize = T.s10, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RadioDot(selected, onClick)
    }
}

@Composable
private fun WizardStepVersion(state: State, model: LauncherModel) {
    val w = state.wizard
    val versions = state.manifest
        .filter { it.type == w.versionType.type }
        .filter { w.versionQuery.isBlank() || it.id.contains(w.versionQuery, true) }
        .take(20)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("游戏版本", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Segmented(
            options = VersionFilter.entries.map { SegOption(it.name, it.label) },
            selected = w.versionType.name,
            onSelect = { model.wizardSetVersionType(VersionFilter.valueOf(it)) },
        )
    }
    Spacer(Modifier.height(8.dp))
    SearchField(w.versionQuery, { model.wizardSetQuery(it) }, "搜索版本号，如 1.21 / 1.8", modifier = Modifier.fillMaxWidth(), height = 34.dp)
    Spacer(Modifier.height(7.dp))
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(w.selectedVersion, versions.size) {
        val idx = versions.indexOfFirst { it.id == w.selectedVersion }
        if (idx >= 0) listState.scrollToItem(idx)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(214.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(C.inset)
            .border(1.dp, C.strokeInput, RoundedCornerShape(10.dp)),
    ) {
        LazyScrollArea(Modifier.fillMaxSize().padding(5.dp), state = listState) {
            items(versions.size) { idx ->
                val v = versions[idx]
                val meta = state.versionMeta[v.id]
                val on = w.selectedVersion == v.id
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (on) C.accBg else Color.Transparent)
                        .clickable { model.wizardSelectVersion(v.id) }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(v.id, color = C.tx1, fontSize = T.s125, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Text(v.releaseTime.take(10), color = C.tx4, fontSize = T.s10)
                    Chip("Java ${meta?.javaMajor ?: JavaVersions.fallbackMajorFor(v.id)}", Tone.DIM)
                    Text(meta?.clientSize?.let { fmtBytes(it) } ?: "—", color = C.tx4, fontSize = T.s10, modifier = Modifier.width(60.dp))
                    if (on) Icon(Icons.Outlined.Check, null, tint = C.accSoft, modifier = Modifier.size(14.dp)) else Spacer(Modifier.width(14.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("加载器", color = C.tx2, fontSize = T.s12, fontWeight = FontWeight.SemiBold)
        Text("可选，默认原版；1.20.5+ 推荐 Fabric / NeoForge", color = C.tx4, fontSize = T.s10)
        Spacer(Modifier.weight(1f))
        if (w.loader == Loader.FABRIC) {
            Text("Fabric 版本", color = C.tx4, fontSize = T.s10)
            SelectField(
                text = w.loaderVersion ?: state.loaderVersions.firstOrNull() ?: "加载中…",
                options = (if (state.loaderVersions.isEmpty()) listOf(w.loaderVersion ?: "加载中…") else state.loaderVersions).map { SelectOption(it, it) },
                onSelect = { model.wizardSetLoaderVersion(it) },
                width = 120.dp,
                height = 28.dp,
                fontSize = 11f,
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WizardLoaderTile(Loader.VANILLA, "grass", w.loader) { model.wizardSetLoader(Loader.VANILLA) }
        WizardLoaderTile(Loader.FABRIC, "fabric", w.loader) { model.wizardSetLoader(Loader.FABRIC) }
        WizardLoaderTile(Loader.FORGE, "anvil", w.loader) { model.wizardSetLoader(Loader.FORGE) }
        WizardLoaderTile(Loader.NEOFORGE, "blast", w.loader) { model.wizardSetLoader(Loader.NEOFORGE) }
        WizardLoaderTile(Loader.OPTIFINE, "glass", w.loader) { model.wizardSetLoader(Loader.OPTIFINE) }
    }
}

@Composable
private fun WizardLoaderTile(loader: Loader, icon: String, current: Loader, onClick: () -> Unit) {
    val on = current == loader
    Column(
        Modifier
            .width(88.dp)
            .height(88.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) C.accBg else C.inset)
            .border(1.dp, if (on) C.acc.copy(alpha = .55f) else C.strokeInput, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BlockIcon(icon, 30.dp, radius = 8.dp)
        Spacer(Modifier.height(3.dp))
        Text(loader.label, color = if (on) C.tx1 else C.tx2, fontSize = T.s11, fontWeight = FontWeight.Bold)
        Text(if (loader.supported) "可选" else "即将支持", color = if (loader.supported) C.tx4 else C.warn, fontSize = 9.5.sp)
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
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        DialogField("", w.dir, { model.wizardSetDir(it) }, placeholder = "留空自动生成")
                    }
                    Btn(
                        "浏览",
                        {
                            val chooser = JFileChooser()
                            chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                model.wizardSetDir(chooser.selectedFile.absolutePath)
                            }
                        },
                        icon = Icons.Outlined.Folder,
                        height = 38.dp,
                        fontSize = 11f,
                    )
                }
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
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.inset).border(1.dp, C.strokeInput, RoundedCornerShape(12.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                .clickable { memory = mb; model.wizardSetMemory(mb) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Java", color = C.tx3, fontSize = T.s11, modifier = Modifier.width(60.dp))
                SelectField(
                    text = if (java == "auto") "自动（跟随版本 ${JavaVersions.fallbackMajorFor(w.selectedVersion)}）" else "Java $java",
                    options = buildList {
                        add(SelectOption("auto", "自动（跟随版本）"))
                        state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java $it")) }
                    },
                    onSelect = { java = it; model.wizardSetJava(it.toIntOrNull()) },
                    width = 230.dp,
                    height = 30.dp,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("JVM 参数", color = C.tx3, fontSize = T.s11)
                BasicTextField(
                    value = jvm,
                    onValueChange = { jvm = it; model.wizardSetJvm(it) },
                    textStyle = TextStyle(color = C.tx1, fontSize = T.s115, fontFamily = FontFamily.Monospace),
                    cursorBrush = SolidColor(C.acc),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(9.dp)).background(C.inset).border(1.dp, C.strokeInput, RoundedCornerShape(9.dp)).padding(9.dp),
                    decorationBox = { inner ->
                        Box {
                            if (jvm.isEmpty()) Text("-XX:+UseG1GC -XX:MaxGCPauseMillis=50", color = C.tx4, fontSize = T.s115, fontFamily = FontFamily.Monospace)
                            inner()
                        }
                    },
                )
            }
            if (w.loader == Loader.FABRIC) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleSwitch(fabricApi, { fabricApi = it; model.wizardSetFabricApi(it) })
                    Text("同时安装 Fabric API", color = C.tx2, fontSize = T.s11)
                }
            }
        }
        Column(Modifier.width(250.dp).clip(RoundedCornerShape(12.dp)).background(C.inset).padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("创建摘要", color = C.tx4, fontSize = T.s10, letterSpacing = 0.8.sp)
            SummaryLine("实例", w.name.ifBlank { "未命名" })
            SummaryLine("版本", w.selectedVersion)
            SummaryLine("加载器", if (w.loader == Loader.VANILLA) "原版" else "${w.loader.label} ${w.loaderVersion ?: ""}")
            SummaryLine("内存", "$memory MB")
            SummaryLine("Java", if (java == "auto") "自动" else "Java $java")
            Spacer(Modifier.height(4.dp))
            Text(
                "创建后将按官方清单下载游戏文件；Fabric 实例会合并加载器 profile。下载进度在底部启动栏与托盘可见。",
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
