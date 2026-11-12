plugins {
    kotlin("jvm")
}

dependencies {
    // Mojang 版本清单 JSON 解析（零传递依赖）
    api("org.json:json:20240303")
    // 协程：下载/网络层的并发模型
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
}
