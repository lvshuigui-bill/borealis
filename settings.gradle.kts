pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        // Compose Desktop 的传递依赖里有 androidx.annotation/collection 等构件，
        // 这些只发布在 Google Maven，不在 Maven Central
        google()
    }
}

rootProject.name = "mc-launcher"

include(":launcher-core")
include(":launcher-download")
include(":launcher-jre")
include(":launcher-launch")
include(":launcher-cli")
include(":launcher-ui")
