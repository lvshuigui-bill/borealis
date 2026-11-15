package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import launcher.ui.FileDialogs
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.FieldLabel
import launcher.ui.design.IconBtn
import launcher.ui.design.KeyCap
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.MenuSurface
import launcher.ui.design.SearchField
import launcher.ui.design.SegOption
import launcher.ui.design.Segmented
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SimpleSlider
import launcher.ui.design.SurfaceCard
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.VScrollColumn
import launcher.ui.model.*
import kotlinx.coroutines.launch

private val instanceIcons = listOf(
    "grass" to "草方块",
    "planks" to "木板",
    "glowstone" to "荧石",
    "bookshelf" to "书架",
    "tnt" to "TNT",
    "dirt" to "泥土",
    "fabric" to "织物",
    "anvil" to "铁砧",
)

@Composable
fun WizardScreen(state: State, model: LauncherModel) {
    val wizard = state.wizard
    LaunchedEffect(Unit) {
        if (state.manifest.isEmpty()) model.loadVersionMetas()
        if (wizard.loader == Loader.FABRIC) model.loadLoaderVersions(wizard.selectedVersion)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = D.pageH, vertical = 16.dp)) {
        Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.width(760.dp).padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WizardStep(1, "游戏与加载器", wizard.step)
                StepLine()
                WizardStep(2, "基本信息", wizard.step)
                StepLine()
                WizardStep(3, "确认创建", wizard.step)
            }
            SurfaceCard(Modifier.width(760.dp).fillMaxHeight(), padding = 0.dp) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    VScrollColumn(Modifier.fillMaxSize()) {
                        when (wizard.step) {
                            1 -> StepRuntime(state, model, Modifier.fillMaxWidth())
                            2 -> StepInfo(state, model, Modifier.fillMaxWidth())
                            else -> StepConfirm(state, model, Modifier.fillMaxWidth())
                        }
                    }
                }
                Divider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 30.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        when (wizard.step) {
                            1 -> "版本与加载器决定能否安装模组"
                            2 -> "名称与图标只影响启动器内显示"
                            else -> "创建后会立即下载并校验游戏文件"
                        },
                        color = C.tx3,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Btn("取消", { model.closeWizard() }, kind = BtnKind.GHOST, height = 36.dp, enabled = !wizard.creating)
                    Btn("上一步", { model.wizardBack() }, kind = BtnKind.SECONDARY, height = 36.dp, enabled = !wizard.creating)
                    Btn(
                        when {
                            wizard.creating -> "创建中…"
                            wizard.step < 3 -> "下一步"
                            else -> "创建实例"
                        },
                        { if (wizard.step < 3) model.wizardNext() else model.finishWizard() },
                        kind = BtnKind.PRIMARY,
                        height = 38.dp,
                        fontSize = 13f,
                        icon = if (wizard.step == 3) Icons.Outlined.Add else null,
                        enabled = !wizard.creating && (wizard.step != 1 || wizard.selectedVersion.isNotBlank()),
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardStep(no: Int, label: String, current: Int) {
    val done = no < current
    val active = no == current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (active) C.blue else if (done) C.blue50 else Color.White)
                .border(1.5.dp, if (active) C.blue else if (done) C.blueLine else C.line3, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Filled.Check, null, tint = C.blue700, modifier = Modifier.size(11.dp))
            else Text(no.toString(), color = if (active) Color.White else C.tx3, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            label,
            color = if (active) C.tx1 else C.tx3,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun StepLine() {
    Box(Modifier.width(46.dp).height(1.dp).background(C.line2))
}

@Composable
private fun StepRuntime(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    val wizard = state.wizard
    Column(modifier.padding(horizontal = 30.dp, vertical = 26.dp)) {
        Text("游戏版本与运行环境", color = C.tx1, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("选择要玩的版本。加载器决定能否安装模组，内存与 Java 可在创建后修改。", color = C.tx3, fontSize = 11.5.sp)
        Spacer(Modifier.height(18.dp))
        WizardRow("游戏版本", "已安装 " + state.installedVersions.size + " 个版本") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    VersionPicker(state, model)
                }
                Box(Modifier.width(150.dp)) {
                    SelectField(
                        text = if (wizard.loader == Loader.FABRIC) (wizard.loaderVersion ?: "自动") else "—",
                        options = state.loaderVersions.map { SelectOption(it, it) },
                        onSelect = { model.wizardSetLoaderVersion(it) },
                        width = 150.dp,
                        height = 38.dp,
                        label = "加载器",
                        enabled = wizard.loader == Loader.FABRIC,
                    )
                }
            }
        }
        WizardRow("模组加载器", "原版不可装模组") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Loader.VANILLA, Loader.FABRIC, Loader.FORGE, Loader.NEOFORGE).forEach { loader ->
                    LoaderCard(loader, wizard.loader == loader, loader.supported) { model.wizardSetLoader(loader) }
                }
            }
        }
        WizardRow("内存上限", "建议 4–8 GB · 本机自动分配") {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text((wizard.memoryMb / 1024).toString() + " GB", color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("本机按需分配", color = C.tx3, fontSize = 10.5.sp)
                }
                Spacer(Modifier.height(4.dp))
                SimpleSlider(
                    value = wizard.memoryMb.toFloat(),
                    range = 2048f..16384f,
                    steps = 8,
                    onValueChange = { model.wizardSetMemory(it.toInt()) },
                )
            }
        }
        WizardRow("Java 运行时", "自动选择已安装的 JRE") {
            SelectField(
                text = wizard.javaMajor?.let { "Java " + it } ?: "自动选择",
                options = buildList {
                    add(SelectOption("auto", "自动选择"))
                    state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java " + it)) }
                },
                onSelect = { model.wizardSetJava(it.toIntOrNull()) },
                width = 300.dp,
                height = 38.dp,
            )
        }
        WizardRow("附加选项", "创建后仍可修改") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    ToggleSwitch(wizard.fabricApi, { model.wizardSetFabricApi(it) }, enabled = wizard.loader == Loader.FABRIC)
                    Text("安装 Fabric API（大多数模组依赖它）", color = if (wizard.loader == Loader.FABRIC) C.tx2 else C.tx4, fontSize = 11.5.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    ToggleSwitch(true, {}, enabled = false)
                    Text("创建后立即下载游戏文件", color = C.tx2, fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
private fun LoaderCard(loader: Loader, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val initial = when (loader) {
        Loader.VANILLA -> "V"
        Loader.FABRIC -> "F"
        Loader.FORGE -> "Fo"
        Loader.NEOFORGE -> "N"
        Loader.OPTIFINE -> "O"
    }
    Row(
        Modifier
            .width(124.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(D.r9))
            .background(if (selected) C.blue50 else C.surface3)
            .pointerInput(loader) { detectTapGestures { if (enabled) onClick() } }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(C.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text(initial, color = if (selected) C.blue else C.tx2, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            loader.label,
            color = when {
                !enabled -> C.tx4
                selected -> C.blue700
                else -> C.tx2
            },
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WizardRow(label: String, hint: String, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.width(150.dp)) {
            Text(label, color = C.tx2, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(hint, color = C.tx3, fontSize = 10.5.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun VersionPicker(state: State, model: LauncherModel) {
    val wizard = state.wizard
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val versions = state.manifest
        .filter { it.type == wizard.versionType.manifestType }
        .filter { query.isBlank() || it.id.contains(query, true) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(38.dp)
                .shadow(if (open) 4.dp else 2.dp, RoundedCornerShape(D.r9), ambientColor = C.shadow, spotColor = C.shadow)
                .clip(RoundedCornerShape(D.r9))
                .background(C.surface)
                .pointerInput(Unit) { detectTapGestures { open = true } }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(wizard.selectedVersion.ifBlank { "选择版本" }, color = C.tx1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            val latestRelease = state.manifest.firstOrNull { it.type == "release" }?.id
            if (wizard.selectedVersion.isNotBlank() && wizard.selectedVersion == latestRelease) {
                Chip("最新正式版", Tone.BLUE, height = 18.dp, fontSize = 9.5f)
            } else if (state.installedVersions.contains(wizard.selectedVersion)) {
                Chip("已安装", Tone.OK, height = 18.dp, fontSize = 9.5f)
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.Outlined.MoreVert, null, tint = C.tx3, modifier = Modifier.size(13.dp))
        }
        if (open) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, 42),
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = true),
            ) {
                MenuSurface(Modifier.width(420.dp).heightIn(max = 380.dp)) {
                    SearchField(query, { query = it }, "搜索版本号，如 1.21 / 1.8", Modifier.fillMaxWidth(), height = 32.dp, fontSize = 12f)
                    Spacer(Modifier.height(6.dp))
                    Segmented(
                        VersionFilter.entries.map { SegOption(it.name, it.label) },
                        wizard.versionType.name,
                        { model.wizardSetVersionType(VersionFilter.valueOf(it)) },
                        height = 28.dp,
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                        items(versions) { version ->
                            val on = version.id == wizard.selectedVersion
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(D.r7))
                                    .background(if (on) C.blue50 else Color.Transparent)
                                    .pointerInput(version.id) { detectTapGestures { model.wizardSelectVersion(version.id); open = false } }
                                    .padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(version.id, color = if (on) C.blue700 else C.tx1, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                                Text(version.releaseTime.take(10), color = C.tx3, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepInfo(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    val wizard = state.wizard
    val scope = rememberCoroutineScope()
    Column(modifier.padding(horizontal = 30.dp, vertical = 26.dp)) {
        Text("实例信息", color = C.tx1, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("给这个实例一个名字，并选择启动器里显示的方块图标。", color = C.tx3, fontSize = 11.5.sp)
        Spacer(Modifier.height(18.dp))
        WizardRow("实例名称", "显示在实例库与启动坞") {
            SearchField(wizard.name, { model.wizardSetName(it) }, "实例名称", Modifier.width(420.dp), height = 38.dp)
        }
        WizardRow("图标", "保留原版方块质感") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                instanceIcons.take(5).forEach { (key, label) ->
                    val on = wizard.icon == key
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(D.r9))
                            .background(if (on) C.blue50 else Color.Transparent)
                            .pointerInput(key) { detectTapGestures { model.wizardSetIcon(key) } }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BlockIcon(key, 32.dp, radius = 7.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(label, color = if (on) C.blue700 else C.tx3, fontSize = 9.5.sp)
                    }
                }
            }
        }
        WizardRow("实例目录", "随实例名称自动生成") {
            Row(Modifier.width(500.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    SearchField(wizard.dir, { model.wizardSetDir(it) }, "默认目录", height = 38.dp, fontSize = 11.5f)
                }
                IconBtn(Icons.Outlined.Folder, "浏览目录", {
                    scope.launch {
                        val picked = FileDialogs.pickDirectory("选择实例目录", wizard.dir)
                        if (picked != null) model.wizardSetDir(picked.toString())
                    }
                }, bordered = true, size = 38.dp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyCap("提示")
            Text("图标来自启动器内置的方块纹理；目录可随时在实例设置中查看。", color = C.tx3, fontSize = 11.sp)
        }
    }
}

@Composable
private fun StepConfirm(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    val wizard = state.wizard
    Column(modifier.padding(horizontal = 30.dp, vertical = 26.dp)) {
        Text("确认创建", color = C.tx1, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("检查下面的信息，创建后会自动下载并校验游戏文件。", color = C.tx3, fontSize = 11.5.sp)
        Spacer(Modifier.height(18.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(D.r11)).background(C.surface2).padding(16.dp),
        ) {
            ConfirmRow("实例名称", wizard.name)
            ConfirmRow("游戏版本", wizard.selectedVersion)
            ConfirmRow("模组加载器", wizard.loader.label + (wizard.loaderVersion?.let { " " + it } ?: ""))
            ConfirmRow("内存上限", (wizard.memoryMb / 1024).toString() + " GB")
            ConfirmRow("Java 运行时", wizard.javaMajor?.let { "Java " + it } ?: "自动选择")
            ConfirmRow("Fabric API", if (wizard.loader == Loader.FABRIC && wizard.fabricApi) "创建后安装" else "不安装")
            ConfirmRow("实例目录", wizard.dir)
        }
    }
}

@Composable
private fun ConfirmRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.tx3, fontSize = 11.5.sp, modifier = Modifier.width(120.dp))
        Text(value.ifBlank { "—" }, color = C.tx1, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
    Divider(color = C.surface3)
}
