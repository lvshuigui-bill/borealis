plugins {
    kotlin("jvm")
    application
}

dependencies {
    api(project(":launcher-launch"))
}

application {
    mainClass = "launcher.cli.CliMainKt"
}
