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
    // 资源库运行时 + Res 访问器生成(painterResource 新 API 需要)
    implementation(compose.components.resources)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
}

// 资源访问器 Res 类的生成包名(纯 JVM 项目无默认 group 可用,显式指定)。
// publicResClass:生成的访问器默认 internal,VS Code 的 Kotlin/JDT 把生成目录当作
// 独立模块解析,会误报 INVISIBLE_REFERENCE;置 public 后 IDE 与跨模块使用都正常。
compose.resources {
    packageOfResClass = "launcher.ui.generated.resources"
    publicResClass = true
}

compose.desktop {
    application {
        mainClass = "launcher.ui.MainKt"
    }
}

// 无头 UI 流程测试（与界面按钮调用相同的 LauncherModel API，带断言，失败退出码 1）。
// 测试入口放在标准 src/test 源集，classpath 用 test runtime（含 main 全部类与依赖）。
tasks.register<JavaExec>("uiFlowTest") {
    mainClass.set("launcher.ui.UiFlowTestKt")
    classpath = sourceSets["test"].runtimeClasspath
}

// 玩家完整使用流程模拟（最终测试）：真实游戏进程 + X 显示，需要 DISPLAY（禁止 :0）
tasks.register<JavaExec>("playerE2E") {
    mainClass.set("launcher.ui.PlayerE2EKt")
    classpath = sourceSets["test"].runtimeClasspath
}
