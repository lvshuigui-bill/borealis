// 根构建脚本：统一 Kotlin 版本与 JVM 工具链。
// 版本组合：Kotlin 2.0.21 + Compose Multiplatform 1.7.3（已验证兼容）。
plugins {
    kotlin("jvm") version "2.0.21" apply false
    kotlin("plugin.compose") version "2.0.21" apply false
    id("org.jetbrains.compose") version "1.7.3" apply false
}

subprojects {
    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
            jvmToolchain(21)
        }
    }
}
