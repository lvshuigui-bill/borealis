# MC Launcher · Kotlin + Compose Desktop

按 [`docs/prototypes/v3/prototype-v3.html`](docs/prototypes/v3/prototype-v3.html) 重画的 Minecraft 启动器。界面采用 v3 设计令牌（深色面板、蓝色强调、绿色就绪态），底部启动栏常驻，覆盖首页、实例列表、实例详情、下载中心、创建向导、设置以及 S0–S7 启动状态机。

不只是静态原型：Mojang 清单、游戏文件下载与 SHA-1 校验、Temurin Java 池、真实进程启动、Fabric profile 合并、Modrinth 搜索/安装、`.mrpack` 整合包导入、模组扫描/启停/更新检查与本地持久化均已接通。

## 界面

| 首页 | 实例列表 |
| --- | --- |
| ![首页](docs/screenshots/v3/01-home.png) | ![实例列表](docs/screenshots/v3/02-instances.png) |

| 模组管理 | 版本与加载器 |
| --- | --- |
| ![模组管理](docs/screenshots/v3/03-mods.png) | ![版本与加载器](docs/screenshots/v3/04-versions.png) |

| 下载中心 · 模组 | 下载中心 · 整合包 |
| --- | --- |
| ![下载中心](docs/screenshots/v3/05-store-mods.png) | ![整合包](docs/screenshots/v3/06-store-modpacks.png) |

| 创建实例向导 · 版本与加载器 | 创建实例向导 · 实例信息 |
| --- | --- |
| ![创建向导](docs/screenshots/v3/07-wizard.png) | ![实例信息](docs/screenshots/v3/07b-wizard-info.png) |

| 创建实例向导 · 运行配置 | 设置 |
| --- | --- |
| ![运行配置](docs/screenshots/v3/07c-wizard-runtime.png) | ![设置](docs/screenshots/v3/08-settings.png) |

## 已实现功能

- **实例**：创建向导（版本 / 加载器 / 名称 / 目录 / 内存 / Java / JVM 参数）、重命名、复制、删除、切换版本、切换加载器、备注、联机地址、游戏设置。
- **启动链路**：Mojang 版本清单 → 依赖规则解析 → libraries / client / assets / natives 安装 → 逐文件 SHA-1 校验 → Java 匹配/按需下载 Temurin → 进程启动 → stdout/stderr 实时日志 → 退出码/崩溃诊断 → 导出崩溃 zip。
- **Fabric**：读取官方 Fabric meta，选择 loader 版本，合并 vanilla 与 Fabric profile，安装 Fabric API；启动栏与首页显示真实 PID、运行时长、文件状态。
- **下载中心**：Modrinth v2 实时搜索（模组 / 光影 / 资源包 / 整合包 / 游戏版本），按目标实例过滤兼容性，安装到对应 `mods`、`shaderpacks`、`resourcepacks`、`datapacks` 目录；已安装状态按项目 slug/哈希识别。
- **整合包**：商店安装或向导导入本地 `.mrpack`，解析 `modrinth.index.json`、展开 `overrides`/`client-overrides`、按 SHA-1 下载包内文件，并创建独立实例。
- **模组管理**：扫描 `fabric.mod.json`、`quilt.mod.json`、`META-INF/mods.toml`；读取 `provides` 与 Fabric API 嵌套子模块，避免误报缺依赖；启停通过 `.jar` ↔ `.jar.disabled`；批量启用/禁用/删除；Modrinth 哈希识别与更新检查（按发布时间和文件 SHA-1 防止降级）。
- **全局表面**：常驻启动栏（实例切换 / 下载托盘 / 控制台 / S0–S7 播放区）、下载托盘、控制台抽屉（stdout/stderr、级别过滤、复制/导出/清空）、账号菜单、崩溃弹窗、全局错误条与 Toast。
- **界面缩放**：设置内可选 100% / 110% / 120% / 130% 字号，全部页面按 `sp` 统一缩放（默认 120%），控件行高与弹层高度随字号自适应。
- **系统对话框**：选择实例目录 / `.mrpack` / 模组 jar 走系统原生选择器（Linux zenity·kdialog·yad、macOS osascript、Windows PowerShell），不可用时回退 Swing。
- **持久化**：`~/.mc-launcher/ui-state.json` 原子写入，保存实例、账号、设置（含字号）与上次选择。

## 构建与运行

要求 JDK 21（`gradle.properties` 已把守护进程固定在本机 JDK 21；其他机器按需修改）。

```bash
./gradlew :launcher-ui:run      # 图形界面
./gradlew build                 # 全量构建
./gradlew :launcher-ui:uiFlowTest   # 无头模型冒烟测试（不启动游戏）
```

无显示环境可用 Xvfb：

```bash
Xvfb :99 -screen 0 1600x900x24 &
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
└── logs/                    launch-*.log、crash-*.zip
```

覆盖：环境变量 `MC_LAUNCHER_DATA_DIR` > 系统属性 `mcLauncher.dataDir`。

## 真实 API 与边界

- **Mojang**：`piston-meta` 版本清单、版本 json、asset index、libraries/client 下载；全部走 SHA-1 校验。
- **Fabric**：`meta.fabricmc.net` 的 loader 列表与 profile；Forge / NeoForge / OptiFine 暂未实现，界面明确标注“暂不支持”，不做假安装。
- **Modrinth**：v2 search / project versions / version_file 哈希 / CDN 下载；CurseForge 需要 API Key，选择 CurseForge 时显示行内错误并建议切换 Modrinth。
- **账号**：离线账号可用；微软 OAuth 登录标记“即将支持”。
- **世界**：Modrinth 不提供世界下载，世界页提供打开实例 `saves` 目录的入口。
- **Java**：按版本 `javaVersion.majorVersion` 匹配本地池/系统 Java，缺失时下载 Temurin JRE。

## 模块

```
launcher-core      平台检测、Mojang 清单模型、规则引擎、参数令牌
launcher-download  并发下载、SHA-1 校验、重试、进度 Flow
launcher-jre       JRE 池、系统探测、Temurin 按需下载
launcher-launch    安装计划、natives 展开、参数构造、进程与日志
launcher-cli       无头 CLI（versions/info/install/java/launch）
launcher-ui        Compose Desktop v3 界面与 LauncherModel
```

## 已知限制

- 仅 Fabric 与原版加载器；Forge/NeoForge/OptiFine 需要后续接入安装器。
- 微软正版登录、CurseForge 数据源、世界下载、`.zip`/实例目录导入尚未实现。
- 启动测试在 Xvfb 下可拉起进程，但虚拟屏没有完整 OpenGL 上下文，游戏窗口可能因 GL 错误退出；崩溃弹窗会保留真实 stderr 与退出码。
- 未做 jpackage 三平台安装包与自更新。
