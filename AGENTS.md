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

## git 提交（强制）
- 有意的代码/配置修改**验证通过后立即提交**——不攒批、不等用户提醒、不以"会话快结束"为由拖到最后。
- 提交信息用中文，格式 `<类型>: <简要描述>`（fix / feat / docs / refactor / chore），一次提交只覆盖一个逻辑变更。
- 提交前 `git status` 核对范围：只含本次相关文件；`tmp/` 等 gitignored 的工具/实验产物不入 git。
- 不改动 `~/.mc-launcher/` 下的用户数据；产品代码提交不夹带无关文件。
