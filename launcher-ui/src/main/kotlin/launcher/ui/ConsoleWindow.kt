package launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.ui.window.WindowScope
import launcher.ui.design.C
import launcher.ui.design.Chip
import launcher.ui.design.IconBtn
import launcher.ui.design.SearchField
import launcher.ui.design.StatusDot
import launcher.ui.design.ToggleSwitch
import launcher.ui.design.Tone
import launcher.ui.design.fmtElapsedLong
import launcher.ui.model.ConsoleTab
import launcher.ui.model.LauncherModel
import launcher.ui.model.LogLevel
import launcher.ui.model.State
import java.awt.Frame
import java.awt.Window
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.RootPaneContainer
import kotlinx.coroutines.delay
import org.jetbrains.skiko.SkiaLayer

private fun forceRedraw(window: Window) {
    val root = (window as? RootPaneContainer)?.contentPane ?: return
    fun visit(container: java.awt.Container) {
        for (child in container.components) {
            if (child is SkiaLayer) child.needRedraw()
            if (child is java.awt.Container) visit(child)
        }
    }
    visit(root)
}

/**
 * 独立控制台窗口：标题栏可拖动，右上角可收起或关闭。
 */
@Composable
fun WindowScope.ConsoleWindow(model: LauncherModel) {
    val state by model.state.collectAsState()

    // 显示时取消最小化并强制重绘：预创建的窗口从隐藏转为可见时，
    // 个别显卡驱动下首帧不会自行刷新，会出现整窗纯黑直到有输入事件。
    LaunchedEffect(state.consoleExpanded) {
        if (!state.consoleExpanded) return@LaunchedEffect
        val f = window as? Frame
        if (f != null && (f.extendedState and Frame.ICONIFIED) != 0) {
            f.extendedState = f.extendedState and Frame.ICONIFIED.inv()
        }
        window.toFront()
        window.requestFocus()
        forceRedraw(window)
        delay(80)
        forceRedraw(window)
    }

    // 被窗口管理器最小化时同步状态，避免底部按钮显示「已打开」却点不开
    DisposableEffect(window) {
        val listener = object : WindowAdapter() {
            override fun windowStateChanged(e: WindowEvent) {
                if (e.newState and Frame.ICONIFIED != 0 && e.oldState and Frame.ICONIFIED == 0) {
                    model.setConsoleExpanded(false)
                }
            }
        }
        window.addWindowStateListener(listener)
        onDispose { window.removeWindowStateListener(listener) }
    }

    LauncherTheme(state) {
        Column(Modifier.fillMaxSize().background(C.canvas)) {
            WindowDraggableArea(Modifier.fillMaxWidth().height(42.dp)) {
                Row(
                    Modifier.fillMaxSize().background(C.surface).padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Terminal, null, tint = C.blue, modifier = Modifier.size(15.dp))
                    Text("控制台", color = C.tx1, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(state.selected?.name ?: "—", color = C.tx3, fontSize = 11.sp, maxLines = 1)
                    if (state.running != null) {
                        Chip("运行中", Tone.OK, dot = true, height = 18.dp, fontSize = 9.5f)
                    } else {
                        Chip("已停止", Tone.GRAY, height = 18.dp, fontSize = 9.5f)
                    }
                    Spacer(Modifier.weight(1f))
                    ConsoleWindowButton(Icons.Outlined.Remove, "收起控制台") { model.setConsoleExpanded(false) }
                    ConsoleWindowButton(Icons.Outlined.Close, "关闭") { model.setConsoleExpanded(false) }
                }
            }
            ConsoleContent(state, model, Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun ConsoleWindowButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        Modifier
            .size(width = 32.dp, height = 24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (hovered) C.surface3 else Color.Transparent)
            .pointerInput(Unit) { detectTapGestures { onClick() } },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = C.tx3, modifier = Modifier.size(13.dp))
    }
}

@Composable
fun ConsoleContent(state: State, model: LauncherModel, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val tabLines = state.lines.filter { it.stream == state.consoleTab }
    val filtered = tabLines
        .filter { state.consoleLevel.matches(it) }
        .filter { query.isBlank() || it.text.contains(query, true) }
    LaunchedEffect(filtered.size, state.consoleAutoScroll, state.consoleTab, state.consoleLevel, query) {
        if (state.consoleAutoScroll && filtered.isNotEmpty()) listState.scrollToItem(filtered.lastIndex)
    }
    Column(modifier.fillMaxSize().background(C.surface2)) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).background(C.surface).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ConsoleTabChip("stdout", state.consoleTab == ConsoleTab.STDOUT) { model.setConsoleTab(ConsoleTab.STDOUT) }
                ConsoleTabChip("stderr", state.consoleTab == ConsoleTab.STDERR) { model.setConsoleTab(ConsoleTab.STDERR) }
            }
            Spacer(Modifier.width(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                LogLevel.entries.forEach { level ->
                    val on = state.consoleLevel == level
                    Text(
                        level.label,
                        color = if (on) C.blue700 else C.tx4,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (on) C.blue50 else Color.Transparent)
                            .pointerInput(level) { detectTapGestures { model.setConsoleLevel(level) } }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.width(190.dp)) {
                SearchField(query, { query = it }, "过滤日志", height = 26.dp, fontSize = 11f)
            }
            IconBtn(Icons.Outlined.ContentCopy, "复制", { model.copyConsole() }, size = 26.dp, iconSize = 13.dp)
            IconBtn(Icons.Outlined.ArrowDownward, "导出", { model.exportConsole() }, size = 26.dp, iconSize = 13.dp)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (state.lines.isEmpty()) "启动游戏后，stdout / stderr 会实时显示在这里" else "当前筛选条件下没有日志",
                        color = C.tx4,
                        fontSize = 11.sp,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    state = listState,
                ) {
                    itemsIndexed(filtered) { _, line ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(
                                line.time,
                                color = C.tx4,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                modifier = Modifier.widthIn(min = 48.dp),
                            )
                            Text(
                                line.level,
                                color = when (line.level) {
                                    "ERROR" -> C.err
                                    "WARN" -> C.warn
                                    "INFO" -> C.blue700
                                    else -> C.tx4
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                modifier = Modifier.width(40.dp),
                            )
                            Text(
                                line.text,
                                color = if (line.level == "ERROR") C.err else C.tx2,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().height(34.dp).background(C.surface).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                if (state.running != null) "运行中 · " + fmtElapsedLong(state.running?.startedAt) else "已停止",
                color = C.tx3,
                fontSize = 10.5.sp,
            )
            state.running?.pid?.let { Text("PID " + it, color = C.tx3, fontSize = 10.5.sp) }
            Text(filtered.size.toString() + " 行", color = C.tx3, fontSize = 10.5.sp)
            Spacer(Modifier.weight(1f))
            Text("自动滚动", color = C.tx3, fontSize = 10.5.sp)
            ToggleSwitch(state.consoleAutoScroll, { model.setConsoleAutoScroll(it) })
            StatusDot(if (state.running != null) C.ok else C.tx4, size = 5.dp)
            Text(if (state.running != null) "实时" else "静态", color = if (state.running != null) C.ok else C.tx3, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun ConsoleTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) C.blue700 else C.tx3,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) C.blue50 else Color.Transparent)
            .pointerInput(label) { detectTapGestures { onClick() } }
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}
