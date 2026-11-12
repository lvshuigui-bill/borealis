package launcher.ui

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 1120.dp, height = 740.dp),
        title = "Minecraft 启动器",
    ) {
        LauncherScreen()
    }
}
