package launcher.ui

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 1000.dp, height = 680.dp),
        title = "MC Launcher（Compose Multiplatform 基础版）",
    ) {
        LauncherScreen()
    }
}
