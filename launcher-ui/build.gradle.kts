plugins {
    kotlin("jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

dependencies {
    api(project(":launcher-launch"))
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material:material")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.1")
}

compose.desktop {
    application {
        mainClass = "launcher.ui.MainKt"
    }
}
