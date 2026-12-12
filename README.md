# Borealis · Minecraft 启动器（Kotlin + Compose Desktop）

[![License: Apache-2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF.svg) ![Java](https://img.shields.io/badge/JDK-21-ff8800.svg)

按 [`docs/prototypes/v4/prototype-v4.html`](docs/prototypes/v4/prototype-v4.html) 重写的 Minecraft 启动器。界面采用 v4 浅色令牌（灰画布、白卡片、单一钴蓝），自绘标题栏与顶部标签导航（工作台 / 实例库 / 内容工坊 / 偏好设置），底部常驻启动坞，覆盖工作台、实例库、实例详情、内容工坊、创建向导、偏好设置以及 S0–S7 启动状态机。

不只是静态原型：Mojang 清单、游戏文件下载与 SHA-1 校验、Temurin Java 池、真实进程启动、Fabric profile 合并、Modrinth 搜索/安装、模组扫描/启停与本地持久化均已接通。

## 界面

| 工作台 | 实例库 |
| --- | --- |
| ![工作台](docs/screenshots/v4-impl/01-home.png) | ![实例库](docs/screenshots/v4-impl/02-instances.png) |

| 实例详情 · 模组 | 内容工坊 |
| --- | --- |
| ![实例详情](docs/screenshots/v4-impl/03-detail.png) | ![内容工坊](docs/screenshots/v4-impl/04-store.png) |

| 偏好设置 | 新建实例 · 游戏与加载器 |
| --- | --- |
| ![偏好设置](docs/screenshots/v4-impl/05-settings.png) | ![新建实例](docs/screenshots/v4-impl/06-wizard.png) |

| 控制台抽屉 |
| --- |
| ![控制台](docs/screenshots/v4-impl/07-console.png) |

## 已实现功能

- **实例**：三步向导（游戏与加载器 / 基本信息 / 确认）、重命名、复制、删除、切换版本与加载器、备注、内存 / Java / JVM 参数。
- **启动链路**：Mojang 版本清单 → 规则解析 → libraries / client / assets / natives 安装 → 逐文件 SHA-1 校验 → Java 匹配或按需下载 Temurin → 真实进程启动 → stdout/stderr 实时日志 → 退出码与崩溃诊断。
- **Fabric**：通过 profile/json 探测匹配的 loader（避开体积巨大的全量列表），合并 vanilla 与 Fabric profile，创建后可选安装 Fabric API。
- **内容工坊**：Modrinth v2 搜索（模组 / 整合包 / 资源包 / 光影），按目标实例过滤版本与加载器；安装到对应 `mods`、`shaderpacks`、`resourcepacks`；基础整合包下载与 overrides 展开。
- **模组管理**：读取 `fabric.mod.json`、`META-INF/mods.toml`、`mcmod.info`；Fabric API 子模块依赖去噪；通过 `.jar` ↔ `.jar.disabled` 启停；批量启用/禁用/删除。
- **全局表面**：常驻启动坞（实例切换 / 下载托盘 / 状态与日志入口 / S0–S7 播放区）、独立控制台窗口（运行状态与 PID、stdout/stderr、级别过滤、日志搜索、复制/导出/清空、自动滚动）、命令面板（Ctrl+K）、账号菜单、崩溃弹窗、错误条与 Toast。
- **Java 运行时**：偏好设置内列出 JRE 池、JAVA_HOME 与系统安装的全部 Java，可一键设为默认，亦可跟随版本清单自动匹配；缺失时按需下载 Temurin JRE。
- **账号管理**：离线账号添加 / 切换 / 删除，内置 Steve / Alex 默认皮肤头像。
- **界面缩放**：偏好设置内 90%–135% 字号，全部页面按 `sp` 统一缩放。
- **系统对话框**：选择实例目录与导入模组 jar 使用 Swing 原生文件选择器；控制台日志可导出为文本。
- **持久化**：`~/.mc-launcher/ui-state.json` 原子写入，保存实例、账号、设置（含字号）与上次选择。

## 构建与运行

要求 JDK 21（`gradle.properties` 已把守护进程固定在本机 JDK 21；其他机器按需修改）。

```bash
./gradlew :launcher-ui:run            # 图形界面
./gradlew build                       # 全量构建
DISPLAY=:99 ./gradlew :launcher-ui:uiFlowTest   # 无头模型冒烟测试（40 项断言）
DISPLAY=:99 ./gradlew :launcher-ui:playerE2E    # 玩家完整流程（真实游戏进程）
```

无显示环境可用 Xvfb：

```bash
Xvfb :99 -screen 0 1600x900x24 -noreset &
DISPLAY=:99 ./gradlew :launcher-ui:run
```

## 数据目录（默认 `~/.mc-launcher`）

```
<root>/
├── ui-state.json            界面状态（实例/账号/设置）
├── instances/<slug>-<id6>/  每个实例的 gameDir（mods/saves/config/logs…）
├── versions/<id>/           版本 json、client jar、natives
├── libraries/               共享库
├── assets/                  indexes + objects
├── jre/java<NN>/            Temurin JRE 池
└── logs/                    launch-*.log
```

覆盖：环境变量 `MC_LAUNCHER_DATA_DIR` > 系统属性 `mcLauncher.dataDir`。

## 真实 API 与边界

- **Mojang**：`piston-meta` 版本清单、版本 json、asset index、libraries/client 下载；全部走 SHA-1 校验。
- **Fabric**：`meta.fabricmc.net` 的 profile/json 与 loader 候选探测；Forge / NeoForge / OptiFine 暂未实现，界面明确标注不支持。
- **Modrinth**：v2 search / project versions / version_file / CDN 下载；CurseForge 需要 API Key，选择时显示行内错误并建议切换 Modrinth。
- **账号**：离线账号可用；微软 OAuth 登录标记为后续版本。
- **世界**：Modrinth 不提供世界下载，世界页显示说明并引导到实例 `saves` 目录。
- **Java**：按版本 `javaVersion.majorVersion` 匹配本地池/系统 Java，缺失时下载 Temurin JRE。

## 模块

```
launcher-core      平台检测、Mojang 清单模型、规则引擎、参数令牌
launcher-download  并发下载、SHA-1 校验、重试、进度 Flow
launcher-jre       JRE 池、系统探测、Temurin 按需下载
launcher-launch    安装计划、natives 展开、参数构造、进程与日志
launcher-cli       无头 CLI（versions/info/install/java/launch）
launcher-ui        Compose Desktop v4 界面、LauncherModel、服务层与新测试
```

## 已知限制

- 仅 Fabric 与原版加载器；Forge/NeoForge/OptiFine 需要后续接入安装器。
- 微软正版登录、CurseForge 数据源、世界下载、本地 `.mrpack` 导入尚未实现。
- 启动测试在 Xvfb 下可拉起进程，但虚拟屏没有完整 OpenGL 上下文，游戏窗口可能因 GL 错误退出；崩溃弹窗会保留真实 stderr 与退出码。
- 未做 jpackage 三平台安装包与自更新。

## 许可证

本项目以 [Apache License 2.0](LICENSE) 发布。

Minecraft 游戏本身 © Mojang Studios / Microsoft；本启动器不随附、不分发任何游戏文件，运行所需资源均由 Mojang 官方源实时下载并逐文件 SHA-1 校验。本项目与 Mojang、Microsoft 无隶属关系。
