plugins {
    kotlin("jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

dependencies {
    api(project(":launcher-launch"))
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material3:material3:1.7.3")
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
}

compose.desktop {
    application {
        mainClass = "launcher.ui.MainKt"
    }
}

// 无头 UI 流程测试（与界面按钮调用相同的 LauncherModel API）
tasks.register<JavaExec>("uiFlowTest") {
    mainClass.set("launcher.ui.UiFlowTestKt")
    classpath = sourceSets["main"].runtimeClasspath
    args = (project.findProperty("uiFlowArgs") as String? ?: "1.21.11").split(" ")
}
