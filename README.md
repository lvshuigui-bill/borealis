# MC Launcher（Kotlin + Compose Multiplatform 基础版）

跨平台 Minecraft 启动器的**基础功能实现**：游戏文件下载 + 逐文件 SHA-1 校验 + JRE 多版本匹配 + 启动参数构造 + 进程拉起与诊断（stderr/退出码）。

设计依据：[docs/开发文档.md](docs/开发文档.md)（由 [docs/开发注意事项.md](docs/开发注意事项.md) 整理）；当前进度覆盖文档里程碑 **M0~M3 的最小闭环**，M4（三平台 CI / 自更新）见"后续"。

## 目录结构

```
.
├── docs/
│   ├── 开发注意事项.md     原始开发注意事项
│   ├── 开发文档.md         完整开发文档（架构/约束/里程碑）
│   ├── 虚拟屏测试.md       Xvfb 虚拟屏 UI 测试工作流（dsh-vd）
│   └── prototypes/         UI 页面原型（HTML，Firefox 无头渲染审核）
├── README.md             本文件
├── settings.gradle.kts   多模块工程
├── build.gradle.kts      Kotlin 2.0.21 + Compose 1.7.3，工具链 JDK 21
├── gradle.properties     本机守护进程 JDK 配置（其他机器可删）
├── launcher-core/        平台无关核心：平台检测、Mojang 清单模型与 API、
│                         规则引擎、${令牌} 替换、版本→Java 回退映射
├── launcher-download/    下载队列：协程并发（Dispatchers.IO）、流式写入、
│                         SHA-1 硬性校验、重试、幂等跳过、进度 StateFlow
├── launcher-jre/         JRE 管理：本地池（jre/java<NN>）→ 系统检测 →
│                         缺失时按需下载 Temurin JRE（GPLv2+CPE 合规来源）
├── launcher-launch/      启动链路：安装计划（libraries/client/assets/natives）、
│                         natives 展开、参数构造层（平台差异隔离）、
│                         进程拉起 + stdout/stderr/退出码捕获
├── launcher-cli/         无头 CLI：验证/演示完整链路（不依赖图形环境）
└── launcher-ui/          Compose Desktop 界面：版本选择 → JRE → 下载 → 启动 → 日志
```

## 构建与运行

要求：JDK 21（本机 `gradle.properties` 已把守护进程固定在 `/usr/lib/jvm/java-21-openjdk-amd64`，其他机器如 PATH 即 JDK 21 可删除该行）。

```bash
./gradlew build            # 全量编译
./gradlew :launcher-cli:run --args="versions --type release --limit 10"
```

### CLI（链路验证入口）

```bash
# 版本清单 / 单版本信息（所需 Java、文件大小、assets 数量）
./gradlew :launcher-cli:run --args="versions --type release --limit 10"
./gradlew :launcher-cli:run --args="info 1.21.11"

# 完整安装：libraries + 客户端 jar + natives + assets，逐文件 SHA-1 校验
./gradlew :launcher-cli:run --args="install 1.21.11"
./gradlew :launcher-cli:run --args="install 1.21.11 --skip-assets"   # 快速验证

# JRE 匹配 / 按需下载 Temurin
./gradlew :launcher-cli:run --args="java 21"
./gradlew :launcher-cli:run --args="ensure-java 17"

# 启动：--dry-run 打印完整命令行；去掉则真实拉起进程并捕获 stderr/退出码
./gradlew :launcher-cli:run --args="launch 1.21.11 --dry-run"
./gradlew :launcher-cli:run --args="launch 1.21.11"
```

### GUI

```bash
./gradlew :launcher-ui:run
```

流程：输入版本 → 显示所需 Java 与匹配结果 → 下载游戏文件（进度条）→ 启动游戏（底部实时 stdout/stderr 日志 + 退出码）。

## 数据目录（默认 `~/.mc-launcher`）

```
<root>/
├── versions/<id>/      version.json 之外的每版本目录：<id>.jar、natives/
├── libraries/<path>    共享库仓库（多版本复用；path 来自清单 artifact.path）
├── assets/             indexes/ + objects/<hh>/<hash>（文件名即 sha1，跨版本复用）
├── jre/java<NN>/       按需下载的 Temurin JRE 池
└── logs/launch-*.log   每次启动的 stdout/stderr 全量日志 + 退出码
```

覆盖：环境变量 `MC_LAUNCHER_DATA_DIR` > 系统属性 `mcLauncher.dataDir`。

## 关键设计决策（含实测依据）

| 决策 | 依据 |
| --- | --- |
| 所需 Java 以 version.json 的 `javaVersion.majorVersion` 为权威，静态映射表仅作回退 | 实测：1.8.9→8、1.21.11→21、26.3→25（2026 新编号体系已用 Java 25） |
| natives 键的 arch 区分靠**库名后缀**而非 rules | 实测 26.3 清单：`natives-macos` 与 `natives-macos-arm64` 的 rules 完全相同（都是 osx） |
| natives 展开布局：保留 jar 内 `os/arch/...` 路径 + 扁平叶子副本 + `java/` 子目录副本 | 实测 LWJGL 3.4.3：`java.library.path` 会搜 `<root>/<os>/<arch>/<内部路径>` 与 `<root>/<叶子名>`；26.3 把 libpath 指向 `<root>/java`，旧版指向 `<root>`，两者都要命中 |
| 下载幂等：存在且 SHA-1 通过 → 跳过；libraries/assets 全局共享 | 多版本复用、重跑 install 不重复下载 |
| SHA-1 不一致 → 删除 `.part` 重试（3 次）→ 标记失败并暴露给用户 | 开发文档 4.1：校验是底线，不是可选项 |
| 参数构造层独立（`LaunchBuilder` + `ArgumentEngine`），平台差异收敛于 `Os` 枚举 | 开发文档 5.3；`${...}` 令牌与 1.13 前 `minecraftArguments` 旧格式均已兼容 |
| 离线模式启动：accessToken="0" + 随机 v4 UUID | 基础版不接 Mojang 账号系统 |
| Windows 用 `javaw.exe`、类路径分隔符 `;` | 开发文档 5.2 平台差异清单 |

## 与开发文档里程碑的对应

- **M0 骨架**：模块划分与数据目录 ✅
- **M1 JRE 管理**：池/系统检测/`java -version` 探测/按需 Temurin ✅（jlink 裁剪包留待后续）
- **M2 下载与校验**：并发队列、SHA-1、重试、幂等、Flow 进度 ✅（分段 Range/断点续传留待后续，接口已按 AB Download Manager 思路预留）
- **M3 启动链路**：参数隔离、natives 布局、stderr/退出码捕获、日志文件 ✅
- **M4 打包分发 / M5 打磨**：见"后续"

## 实测记录（2026-11-12，本机 Linux x64）

| 验证项 | 结果 |
| --- | --- |
| 版本清单 / `info`（1.8.9 / 1.21.11 / 26.3） | ✔ 正确解析；所需 Java 取自 `javaVersion` 字段：8 / 21 / 25 |
| `install 1.21.11`：4656 文件（client 30MB + 61 库 + 4593 assets 434MB） | ✔ 全部通过 SHA-1 校验；重跑幂等（0 新下载，仅 1 处修复后补下） |
| natives 展开（LWJGL 3.3.3） | ✔ 内部路径 `linux/x64/...` + 扁平副本 + `java/` 子目录（布局经 LWJGL 加载实测确定） |
| `ensure-java 17` / `ensure-java 8` | ✔ Temurin 44MB/39MB 按需下载、解包入池、`java -version` 探测通过（POOL） |
| `launch 1.21.11 --dry-run` | ✔ javaw/java、类路径 `:` 分隔、`${...}` 令牌全部替换、feature 规则正确剔除 |
| `launch 1.21.11`（真实进程） | ✔ 游戏启动：LWJGL 3.3.3+5 加载、OpenGL 上下文、OpenAL 出声、贴图图集构建；SIGTERM 后优雅退出，退出码 0，stdout/stderr 全量落日志 |
| `launch 1.8.9`（legacy 格式） | ✔ minecraftArguments 旧格式 + LWJGL 2.9.4 + 旧式 natives/classifiers 展开（liblwjgl64.so 等）均正确；游戏运行至 SIGTERM，退出码 0，[ERR] 捕获正常 |
| `:launcher-ui:run`（DISPLAY=:0） | ✔ Compose 窗口持续运行 60s 无崩溃（版本清单自动加载） |

## 后续（按文档优先级）

1. 三平台 CI 打包（jpackage，Windows 需预配 `WIX_PATH`）——开发文档第 7/8 章；
2. 自更新通道：版本清单 JSON + 复用下载子系统 + 平台层替换逻辑；
3. 下载升级：分段并发（Range）、断点续传（`.part` 已就位）；
4. jlink 裁剪 Temurin（50MB 量级）替代整包 JRE；
5. Mojang 账号登录（替换离线 accessToken）；
6. UI 打磨（注意文档第 6 章限制：无多点触控、滚动仅鼠标滚轮、macOS 托盘只响应右键）。
