package launcher.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension

fun main() = application {
    val model = remember { LauncherModel() }
    Window(
        onCloseRequest = {
            model.close()
            exitApplication()
        },
        state = rememberWindowState(width = 1280.dp, height = 800.dp),
        title = "Minecraft 启动器",
    ) {
        LaunchedEffect(Unit) {
            window.minimumSize = Dimension(1080, 700)
        }
        LauncherApp(model)
    }
}
