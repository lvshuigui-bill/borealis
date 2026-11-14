# X11/XTEST 调用规范与 git 提交约束

## XTEST API（强制）

本机 X 栈为**标准 Ubuntu 26.04 官方组件**：libX11 1.8.13、libXtst **1.2.5**、Xorg/Xvfb 21.1.22。
该版本的 XTEST C API 与老 X11R6 时代的文档/教程/模板代码**不兼容**：

### 1. 禁止调用 `XTestGetVersion`
- 该符号在 libXtst 1.2.5 中**不存在**（上游已删除，功能并入 `XTestQueryExtension`）。
- ctypes 会抛 `AttributeError`；C/其他语言会 `undefined symbol`，程序加载即失败。
- **替代**：查询扩展+版本用 5 参 `XTestQueryExtension`：

```c
int ev, er, major, minor;
if (XTestQueryExtension(dpy, &ev, &er, &major, &minor))
    printf("XTEST %d.%d\n", major, minor);   /* 本机 Xvfb :99 实测返回 2.2 */
```

### 2. 所有 `XTestFake*` 函数带 `delay` 参数（毫秒，立即执行传 0）

| 函数 | 强制签名（参数个数） |
|---|---|
| `XTestFakeButtonEvent` | `(dpy, button, is_press, delay)` — **4 参** |
| `XTestFakeMotionEvent` | `(dpy, screen, x, y, delay)` — **5 参**，screen 传 0 |
| `XTestFakeKeyEvent` | `(dpy, keycode, is_press, delay)` — **4 参** |
| `XTestFakeRelativeMotionEvent` | `(dpy, x, y, delay)` — **4 参** |

- 按老文档少传一个参数时，`delay` 寄存器里是调用者残留的**垃圾值**，会被写进协议请求的 `time` 字段 → 连接挂死、按键状态卡住（本机已实际发生过，勿重蹈）。
- 完整参数列表以 `/usr/include/X11/extensions/XTest.h` 为准（Device* 变体同理，末尾都有 `delay`）。

### 3. 参考实现（已验证可用，新代码照抄其调用方式）
- C：`tmp/xtool/click/xclick.c`（移动指针 + 按下 + 释放 + XSync）
- Python(ctypes)：`tmp/xtool/python/xtest.py`（含完整 argtypes 声明——ctypes 不声明 argtypes 会按 32 位传参，同样会踩坑）

### 4. 兼容垫片（仅限遗留预编译二进制，新代码禁止使用）
- 已归档：`tmp/xtool/archive/xtest_compat/`（`LD_PRELOAD` 方式提供旧 `XTestGetVersion` 符号，返回真实版本 2.2）。
- 新写代码一律用新 API；只有无法重编译的老二进制需要时，才临时挂垫片。

## 显示规则
- 应用测试显示：Xvfb **:99**（1600x900x24，`-noreset`，应用窗口 +48+48 1280x800）。
- **:0 是用户真实桌面（Xorg + NVIDIA），任何操作不得触碰、不得关闭其进程。**

## 测试与最终验证（强制）

三级测试，均在本仓库用 Gradle 执行：

| 级别 | 命令 | 覆盖 | 时机 |
|---|---|---|---|
| 单元 | `./gradlew test` | 4 个逻辑模块（core/download/launch/jre），JUnit5 | 任何提交前必须绿 |
| UI 冒烟 | `./gradlew :launcher-ui:uiFlowTest` | 无头驱动 Model API：页面/详情 Tab/商店/设置/启动状态机（24 项断言） | 任何提交前必须绿 |
| **最终** | `DISPLAY=:99 ./gradlew :launcher-ui:playerE2E` | **模拟玩家完整使用流程** | 涉及实例创建/文件安装/启动/停止/删除的改动，交付前必须通过 |

### 最终测试 = 玩家完整流程（playerE2E，全功能版）

以**与界面按钮相同的 Model API** 模拟玩家完整旅程，覆盖全部可在无头/Xvfb 环境测试的功能（22 步，45+ 断言）：

1. 打开应用 → 初始化（清单 + 实例 + 账号）+ **自愈式预清理**（自动删除上次被杀进程遗留的 `e2e-*` 实例）
2. 浏览实例列表（首页 → 实例页）
3. 向导创建原版 1.8.9 实例（无 Fabric 加载器的版本 → 自动回退原版断言）
4. 配置持久化验证：创建结果落盘 `ui-state.json`（防 close 竞态丢最后一次变更）
5. 文件就绪 + Java 解析 → 启动按钮 S5_READY
6. 点击开始 → **真实游戏进程拉起** + 控制台真实输出
7. 停止游戏 → 优雅 SIGTERM，退出码回收，无崩溃报告
8. 实例设置（内存/jvmArgs/备注）：状态 + 切换实例往返 + 磁盘
9. 版本切换 1.8.9 → 1.21.11 → 1.8.9（双向，本机已装）
10. 复制启动命令 → 剪贴板含 -Xmx 与主类
11. 控制台：复制 / 导出为文件 / 清空
12. 账号：添加离线账号 / 切换 / 删除
13. 模组：导入 / 禁用（`.disabled`）/ 启用 / 删除（真实磁盘文件）
14. 向导创建 Fabric 1.21.11 实例（加载器版本解析 + Fabric API 安装）
15. 商店：搜索 JEI + 安装模组到 Fabric 实例（Modrinth，网络依赖）
16. 启动 Fabric 游戏 + 控制台输出
17. 停止 Fabric 游戏 + 退出码回收
18. 实例复制（副本）+ 删除副本
19. 全局设置：默认内存/并发/字号/快照开关（结束前恢复原值）
20. 托盘与任务列表：展开 / 清除
21. 清理：删除本次创建的全部实例（`finally` 兜底：模型层删除 + 磁盘层清扫）
22. 不变式：配置磁盘无 `e2e-*` 条目、无残留实例目录、数量与基线一致、无残留状态；关闭后重读配置磁盘复验

**不在覆盖范围**（环境边界，非遗漏）：微软 OAuth 登录、`.mrpack` 整合包安装（大流量下载）、Temurin JRE 自动下载（大流量下载）、原生文件选择对话框、崩溃报告对话框与启动失败对话框路径。

- 退出码：0 = 全部通过；1 = 断言失败；2 = 环境不满足；3 = 看门狗超时（整体卡死，stderr 附状态转储——先按转储定位卡点，禁止直接放宽超时重试）。
- **DISPLAY 必须 :99（Xvfb），禁止 :0**（见显示规则）。Xvfb :99 死亡时重启：`Xvfb :99 -screen 0 1600x900x24 -noreset &`。
- 前置：`~/.mc-launcher` 已装 1.8.9 与 1.21.11，JRE 池有 java8 与 java17（复用已装文件，不触发大流量下载）；全流程通常 3–5 分钟。
- `e2e-v2-*` 实例是测试自建产物：正常路径第 21 步删除，异常路径由 `finally` 兜底删除 + 磁盘清扫，关闭后以配置磁盘复验断言收尾；历史被杀进程遗留的 `e2e-*` 残留由**下次运行的预清理自愈**。共享 `versions/` 不受影响；若必须手动删除残留，需同时删配置条目与 `~/.mc-launcher/instances/` 目录。
- **外部服务降级模式**：meta.fabricmc.net / Modrinth 临时不可用时，E2E 用独立 HTTP 探测（不复用产品客户端）区分环境因素与产品缺陷——服务健康但模型链路失败 = 硬 FAIL；服务不可用 = 记 `SKIP`（exit 仍 0）并改走等效覆盖（Fabric 实例回退原版后照常启动 + 商店改装资源包）。**禁止用 SKIP 掩盖服务健康时的失败。**
- 断言失败若由真实产品 bug 引起：先修产品代码再重跑到绿，**禁止放宽断言迁就现状**。

## git 提交（强制）
- 有意的代码/配置修改**验证通过后立即提交**——不攒批、不等用户提醒、不以"会话快结束"为由拖到最后。
- "验证通过"的标准见上一节：`./gradlew test` + `uiFlowTest` 必绿；涉及实例/下载/启动/停止/删除流程的改动，`playerE2E`（最终测试）也必须通过。
- 提交信息用中文，格式 `<类型>: <简要描述>`（fix / feat / docs / refactor / chore），一次提交只覆盖一个逻辑变更。
- 提交前 `git status` 核对范围：只含本次相关文件；`tmp/` 等 gitignored 的工具/实验产物不入 git。
- 不改动 `~/.mc-launcher/` 下的用户数据；产品代码提交不夹带无关文件。
