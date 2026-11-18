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
        // 测试基建：JUnit5（kotlin-test 自动映射）。逻辑模块的测试不依赖网络与 UI。
        dependencies {
            "testImplementation"(kotlin("test-junit5"))
            "testRuntimeOnly"("org.junit.jupiter:junit-jupiter-engine:5.10.2")
        }
        tasks.named<Test>("test") {
            useJUnitPlatform()
            testLogging {
                events("failed", "skipped")
                showStandardStreams = false
            }
        }
        // VS Code（Java 扩展/JDT）兼容：JDT 多模块项目引用把 <模块>/bin/main（bin/test）
        // 解析为输出文件夹，而 Kotlin 插件实际编译到 build/classes/kotlin/{main,test}，
        // 导致 F5 运行 launcher-ui 时对跨模块类报 ClassNotFoundException。
        // 镜像 Gradle 编译产物到 JDT 期望的 bin/ 目录（bin/ 已被 gitignore）。
        tasks.register("mirrorKotlinClassesMain", Copy::class) {
            dependsOn("compileKotlin")
            from(layout.buildDirectory.dir("classes/kotlin/main"))
            into(layout.projectDirectory.dir("bin/main"))
        }
        tasks.register("mirrorKotlinClassesTest", Copy::class) {
            dependsOn("compileTestKotlin")
            from(layout.buildDirectory.dir("classes/kotlin/test"))
            into(layout.projectDirectory.dir("bin/test"))
        }
        tasks.named("assemble") {
            dependsOn("mirrorKotlinClassesMain", "mirrorKotlinClassesTest")
        }
    }
}
