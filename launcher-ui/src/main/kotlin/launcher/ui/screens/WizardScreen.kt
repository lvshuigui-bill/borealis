package launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Search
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
import launcher.ui.design.BlockIcon
import launcher.ui.design.Btn
import launcher.ui.design.BtnKind
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.D
import launcher.ui.design.Divider
import launcher.ui.design.IconBtn
import launcher.ui.design.LazyScrollArea
import launcher.ui.design.SearchField
import launcher.ui.design.Segmented
import launcher.ui.design.SegOption
import launcher.ui.design.SelectField
import launcher.ui.design.SelectOption
import launcher.ui.design.SurfaceCard
import launcher.ui.design.T
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.model.Loader
import launcher.ui.model.Page
import launcher.ui.model.State
import launcher.ui.model.VersionFilter
import launcher.ui.model.WizardSource

private val icons = listOf("grass" to "草方块", "planks" to "木板", "glowstone" to "荧石", "tnt" to "TNT", "dirt" to "泥土")

@Composable
fun WizardScreen(state: State, model: LauncherModel) {
    val w = state.wizard
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.Outlined.ArrowBack, "返回", { model.closeWizard() }, bordered = true)
            Spacer(Modifier.width(10.dp))
            Text("创建实例", color = C.tx1, fontSize = T.s18, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            StepBadge(1, "版本与加载器", w.step)
            Line()
            StepBadge(2, "实例信息", w.step)
            Line()
            StepBadge(3, "运行配置", w.step)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            SurfaceCard(Modifier.width(820.dp).fillMaxHeight(), padding = 22.dp) {
                when (w.step) {
                    1 -> StepOne(state, model)
                    2 -> StepTwo(state, model)
                    else -> StepThree(state, model)
                }
                Divider()
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when (w.step) {
                            1 -> if (w.selectedVersion.isBlank()) "先选择一个游戏版本" else "当前选择：" + w.selectedVersion + " · " + w.loader.label
                            2 -> "名称与图标只影响启动器内显示"
                            else -> "预计下载约 190 MB · 创建后可在实例设置中修改"
                        },
                        color = C.tx3,
                        fontSize = T.s11,
                    )
                    Spacer(Modifier.weight(1f))
                    Btn("取消", { model.closeWizard() }, kind = BtnKind.GHOST, height = 38.dp)
                    Btn("上一步", { model.wizardBack() }, kind = BtnKind.SECONDARY, height = 38.dp, enabled = w.step > 1)
                    Btn(
                        if (w.step < 3) "下一步" else if (w.creating) "创建中…" else "创建实例",
                        { if (w.step < 3) model.wizardNext() else model.finishWizard() },
                        kind = BtnKind.PRIMARY,
                        height = 38.dp,
                        icon = if (w.step == 3) Icons.Outlined.Add else null,
                        enabled = !w.creating && (w.step != 1 || w.selectedVersion.isNotBlank()),
                    )
                }
            }
        }
    }
}

@Composable
private fun StepBadge(no: Int, label: String, current: Int) {
    val done = no < current
    val on = no == current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (on) C.blue else if (done) C.blue50 else C.surface3),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Filled.Check, null, tint = C.blue, modifier = Modifier.size(12.dp))
            else Text(no.toString(), color = if (on) Color.White else C.tx3, fontSize = T.s11, fontWeight = FontWeight.SemiBold)
        }
        Text(label, color = if (on) C.tx1 else C.tx3, fontSize = T.s12, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun Line() {
    Box(Modifier.padding(horizontal = 12.dp).width(34.dp).height(1.dp).background(C.line2))
}

@Composable
private fun ColumnScope.StepOne(state: State, model: LauncherModel) {
    val w = state.wizard
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.width(170.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("来源", color = C.tx3, fontSize = T.s11, fontWeight = FontWeight.SemiBold)
            WizardSource.entries.forEach { s ->
                val on = w.source == s
                Row(
                    Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(D.r8)).background(if (on) C.blue50 else C.surface2)
                        .border(1.dp, if (on) C.blueLine else C.line, RoundedCornerShape(D.r8))
                        .clickable { model.wizardSetSource(s) }.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(s.label, color = if (on) C.blue700 else C.tx2, fontSize = T.s12, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("下载与校验进度会显示在底部启动坞。", color = C.tx4, fontSize = 10.sp, lineHeight = 15.sp)
        }
        Divider(Modifier.width(1.dp).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("游戏版本", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Text("共 " + state.manifest.size + " 个可选", color = C.tx3, fontSize = T.s11)
                Spacer(Modifier.weight(1f))
                Segmented(
                    VersionFilter.entries.map { SegOption(it.name, it.label) },
                    w.versionType.name,
                    { model.wizardSetVersionType(VersionFilter.valueOf(it)) },
                )
            }
            Spacer(Modifier.height(8.dp))
            SearchField(w.versionQuery, { model.wizardSetQuery(it) }, "搜索版本号，如 1.21 / 1.8", Modifier.fillMaxWidth(), height = 34.dp)
            Spacer(Modifier.height(8.dp))
            val versions = state.manifest
                .filter { it.type == w.versionType.type }
                .filter { w.versionQuery.isBlank() || it.id.contains(w.versionQuery, true) }
            LazyScrollArea(Modifier.weight(1f).fillMaxWidth()) {
                items(versions.size) { i ->
                    val v = versions[i]
                    val on = v.id == w.selectedVersion
                    Row(
                        Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(D.r6))
                            .background(if (on) C.blue50 else Color.Transparent)
                            .clickable { model.wizardSelectVersion(v.id) }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(v.id, color = if (on) C.blue700 else C.tx1, fontSize = T.s12, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                        Text(v.releaseTime.take(10), color = C.tx3, fontSize = T.s10)
                        Spacer(Modifier.width(10.dp))
                        if (on) Icon(Icons.Filled.Check, null, tint = C.blue, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("模组加载器", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Loader.entries.forEach { l ->
                    val enabled = l.supported
                    val on = w.loader == l
                    Row(
                        Modifier.height(38.dp).width(108.dp).clip(RoundedCornerShape(D.r8))
                            .background(if (on) C.blue50 else C.surface2)
                            .border(1.dp, if (on) C.blueLine else C.line, RoundedCornerShape(D.r8))
                            .clickable(enabled = enabled) { model.wizardSetLoader(l) }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(l.label, color = if (!enabled) C.tx4 else if (on) C.blue700 else C.tx2, fontSize = T.s12, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.StepTwo(state: State, model: LauncherModel) {
    val w = state.wizard
    Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("实例信息", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("名称", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(80.dp))
            SearchField(w.name, { model.wizardSetName(it) }, "实例名称", Modifier.width(340.dp), height = 38.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("图标", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(80.dp))
            icons.forEach { (key, label) ->
                val on = w.icon == key
                Column(
                    Modifier.clip(RoundedCornerShape(D.r8)).background(if (on) C.blue50 else Color.Transparent)
                        .border(1.dp, if (on) C.blueLine else Color.Transparent, RoundedCornerShape(D.r8))
                        .clickable { model.wizardSetIcon(key) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    BlockIcon(key, 30.dp, radius = 7.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(label, color = if (on) C.blue700 else C.tx3, fontSize = 10.sp)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("目录", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(80.dp))
            Box(Modifier.width(420.dp)) {
                SearchField(w.dir, { model.wizardSetDir(it) }, "默认：~/.mc-launcher/instances/<名称>", height = 38.dp)
            }
        }
    }
}

@Composable
private fun ColumnScope.StepThree(state: State, model: LauncherModel) {
    val w = state.wizard
    Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("运行配置", color = C.tx1, fontSize = T.s13, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("内存上限", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(90.dp))
            Segmented(
                listOf(2048, 4096, 6144, 8192, 12288).map { SegOption(it.toString(), (it / 1024).toString() + " GB") },
                w.memoryMb.toString(),
                { model.wizardSetMemory(it.toInt()) },
            )
            Text("本机共 32 GB", color = C.tx3, fontSize = T.s10)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Java", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(90.dp))
            SelectField(
                w.javaMajor?.let { "Java " + it } ?: "自动选择",
                buildList {
                    add(SelectOption("auto", "自动选择"))
                    state.javaList.map { it.major }.distinct().sorted().forEach { add(SelectOption(it.toString(), "Java " + it)) }
                },
                { model.wizardSetJava(it.toIntOrNull()) },
                width = 220.dp,
                height = 34.dp,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("JVM 参数", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(90.dp))
            SearchField(w.jvmArgs, { model.wizardSetJvm(it) }, "可选，例如 -XX:+UseG1GC", Modifier.width(420.dp), height = 38.dp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("附加", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(90.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleSwitch(w.fabricApi, { model.wizardSetFabricApi(it) })
                Text("安装 Fabric API（多数模组依赖）", color = C.tx2, fontSize = T.s11)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("摘要", color = C.tx2, fontSize = T.s12, modifier = Modifier.width(90.dp))
            Text(
                w.selectedVersion + " · " + w.loader.label + " · " + (w.memoryMb / 1024) + " GB · " + (w.name.ifBlank { "未命名实例" }),
                color = C.tx1,
                fontSize = T.s12,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
