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

### 最终测试 = 玩家完整流程（playerE2E）

以**与界面按钮相同的 Model API** 模拟玩家首次使用旅程：

1. 打开应用 → 初始化（清单 + 实例 + 账号）
2. 浏览实例列表（首页 → 实例页）
3. 向导创建 1.8.9 实例（选版本 → 命名 → 完成；复用本机已装版本，幂等）
4. 等待文件就绪 + Java 解析 → 启动按钮 S5_READY
5. 点击开始 → **真实游戏进程拉起**（需 X 显示）
6. 确认游戏控制台出现真实启动输出（Minecraft/LWJGL 等）
7. 停止游戏 → 优雅 SIGTERM，退出码回收，无崩溃报告
8. 清理 → 删除本 E2E 自建的实例（不碰共享游戏文件与其他用户实例）

- 退出码：0 = 全部通过；1 = 断言失败；2 = 环境不满足。
- **DISPLAY 必须 :99（Xvfb），禁止 :0**（见显示规则）。Xvfb :99 死亡时重启：`Xvfb :99 -screen 0 1600x900x24 -noreset &`。
- 选 1.8.9 因其本机已装 + Java 8 在 JRE 池 → 不触发大文件下载；全流程通常 1–3 分钟。
- `e2e-final-*` 实例是测试自建产物，清理步骤保证删除；若进程中途被杀，需手动删除残留（实例在 `~/.mc-launcher/instances/`，共享 `versions/` 不受影响）。
- 断言失败若由真实产品 bug 引起：先修产品代码再重跑到绿，**禁止放宽断言迁就现状**。

## git 提交（强制）
- 有意的代码/配置修改**验证通过后立即提交**——不攒批、不等用户提醒、不以"会话快结束"为由拖到最后。
- "验证通过"的标准见上一节：`./gradlew test` + `uiFlowTest` 必绿；涉及实例/下载/启动/停止/删除流程的改动，`playerE2E`（最终测试）也必须通过。
- 提交信息用中文，格式 `<类型>: <简要描述>`（fix / feat / docs / refactor / chore），一次提交只覆盖一个逻辑变更。
- 提交前 `git status` 核对范围：只含本次相关文件；`tmp/` 等 gitignored 的工具/实验产物不入 git。
- 不改动 `~/.mc-launcher/` 下的用户数据；产品代码提交不夹带无关文件。
