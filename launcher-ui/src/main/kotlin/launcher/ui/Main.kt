package launcher.ui

import androidx.compose.runtime.LaunchedEffect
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
import launcher.ui.model.LauncherModel

fun main() = application {
    val model = remember { LauncherModel() }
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
        icon = painterResource("aurora-icon.png"),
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
}
