package launcher.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension
import kotlinx.coroutines.runBlocking
import launcher.ui.generated.resources.Res
import launcher.ui.generated.resources.aurora_icon
import launcher.ui.model.LauncherModel
import org.jetbrains.compose.resources.painterResource

fun main() = application {
    val model = remember { LauncherModel() }
    val state by model.state.collectAsState()
    val consoleWindow = rememberWindowState(
        width = 980.dp,
        height = 620.dp,
        position = WindowPosition(Alignment.Center),
    )
    Window(
        onCloseRequest = {
            runBlocking { model.close() } // close 会等待最后一笔配置写盘完成，避免退出丢状态
            exitApplication()
        },
        state = rememberWindowState(
            width = 1280.dp,
            height = 800.dp,
            position = WindowPosition(Alignment.Center),
        ),
        title = "Aurora · Minecraft 启动器",
        icon = painterResource(Res.drawable.aurora_icon),
        undecorated = true,
        resizable = true,
    ) {
        LaunchedEffect(Unit) {
            window.minimumSize = Dimension(1080, 700)
        }
        LauncherApp(model) {
            runBlocking { model.close() }
            exitApplication()
        }
    }
    // 常驻创建、按需显示：避免每次打开都重新建窗口，控制台可以秒开
    Window(
        onCloseRequest = { model.setConsoleExpanded(false) },
        state = consoleWindow,
        visible = state.consoleExpanded,
        title = "控制台 · Aurora",
        icon = painterResource(Res.drawable.aurora_icon),
        undecorated = true,
        resizable = true,
    ) {
        LaunchedEffect(Unit) {
            window.minimumSize = Dimension(760, 420)
        }
        ConsoleWindow(model)
    }
}
