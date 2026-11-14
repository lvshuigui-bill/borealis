# v4 界面原型 · 浅色重做

> 目标：把 v3 的深色"极光"视觉换成浅色、简约、以蓝色为唯一强调色的界面。
> 信息架构、页面集、启动状态机 S0–S7 与 Model API 全部沿用，降低实现迁移成本。

## 文件

| 文件 | 内容 |
|---|---|
| `prototype-v4.html` | 七屏高保真原型（单文件，可直接用浏览器打开） |
| `../../screenshots/v4/home.png` | 01 工作台 |
| `../../screenshots/v4/instances.png` | 02 实例库 |
| `../../screenshots/v4/detail.png` | 03 实例详情 · 模组 |
| `../../screenshots/v4/store.png` | 04 内容工坊 |
| `../../screenshots/v4/wizard.png` | 05 新建实例 · 第 2 步 |
| `../../screenshots/v4/settings.png` | 06 偏好设置 |
| `../../screenshots/v4/states.png` | 07 状态与浮层 |

## 视觉方向

1. **画布 + 卡片**：页面底 #F5F6F8，内容卡 #FFFFFF，1px #E9ECF1 描边，阴影只到 6px 模糊、4% 不透明度。
2. **蓝色是动词色**：主按钮、当前导航、进度、链接。青/紫极光副色与所有渐变全部移除；MC 方块图标用单色等距方块，颜色只用于区分类别。
3. **三档文字**：#161A22（≈16.5:1）/ #555D6E（≈7.4:1）/ #8A91A1（≈3.6:1，仅辅助信息 ≥12.5px）。
4. **状态三重编码**：色点 + 文案 + 形状（chip 底色 / 按钮图标 / 进度条），不只靠颜色。
5. **边框就是分隔**：不再用大色块分隔区域；表格、表单靠 1px 分隔线，留白 16/24 两级。

## 设计令牌

| 令牌 | 值 | 用途 |
|---|---|---|
| `canvas` | #F5F6F8 | 应用背景 |
| `surface` | #FFFFFF | 卡片、侧栏、启动坞 |
| `surface-2` | #FAFBFC | 卡内次级底（统计条、控制台底） |
| `surface-3` | #F2F4F7 | 表头、chip 灰底、分段控件底 |
| `line` | #E9ECF1 | 主描边、分隔线 |
| `line-2` | #DFE3EA | 输入框、次级按钮描边 |
| `line-3` | #CBD2DD | 复选框、虚线卡、滑块轨道 |
| `tx1` | #161A22 | 主文字、标题 |
| `tx2` | #555D6E | 正文、图标 |
| `tx3` | #8A91A1 | 辅助文字、占位符、时间 |
| `tx4` | #A9B0BE | 极弱文字、序号 |
| `blue` | #2F6BFF | 主按钮、当前导航、进度条 |
| `blue-600` | #1F58E6 | 主按钮 hover |
| `blue-700` | #1B49BE | 蓝字（链接、当前导航文字） |
| `blue-50` | #EEF3FF | 当前导航底、选中行、蓝浅底 |
| `blue-100` | #DDE8FF | 进度条轨道填充 |
| `blue-line` | #C8D8FF | 选中卡描边 |
| `ok` / `ok-bg` | #0F855C / #E7F6EF | 就绪、已启用 |
| `warn` / `warn-bg` | #96590A / #FFF4DF | 未下载、缺 Java、缺依赖提示 |
| `err` / `err-bg` | #C23B3B / #FDECEC | 缺依赖、启动失败 |

- 圆角：`7 / 9 / 11 / 14 / 18`（控件 / 按钮 / 输入 / 卡片 / 弹窗）
- 字号：`10.5 / 11.5 / 12.5 / 13 / 14 / 15 / 16 / 20 / 26`；正文 13，行高 1.5
- 阴影：`0 1px 2px rgba(22,26,34,.05)`；卡片 `0 1px 2px + 0 6px 16px rgba(22,26,34,.04)`；浮层 `0 8px 28px rgba(22,26,34,.12)`
- 间距：4 的倍数；页面左右 24，卡片内 16–22，栅格 gap 16

## Compose 映射建议

`Design.kt` 的 `C` 对象可直接替换为：

```kotlin
object C {
    val canvas = Color(0xFFF5F6F8)
    val surface = Color(0xFFFFFFFF)
    val surface2 = Color(0xFFFAFBFC)
    val surface3 = Color(0xFFF2F4F7)
    val line = Color(0xFFE9ECF1)
    val line2 = Color(0xFFDFE3EA)
    val line3 = Color(0xFFCBD2DD)
    val tx1 = Color(0xFF161A22)
    val tx2 = Color(0xFF555D6E)
    val tx3 = Color(0xFF8A91A1)
    val tx4 = Color(0xFFA9B0BE)
    val blue = Color(0xFF2F6BFF)
    val blue600 = Color(0xFF1F58E6)
    val blue700 = Color(0xFF1B49BE)
    val blue50 = Color(0xFFEEF3FF)
    val blue100 = Color(0xFFDDE8FF)
    val blueLine = Color(0xFFC8D8FF)
    val ok = Color(0xFF0F855C); val okBg = Color(0xFFE7F6EF)
    val warn = Color(0xFF96590A); val warnBg = Color(0xFFFFF4DF)
    val err = Color(0xFFC23B3B); val errBg = Color(0xFFFDECEC)
}
```

旧字段可保留别名（`bg = canvas`、`panel = surface`、`acc = blue`）先让编译通过，再逐屏替换，避免一次改 1.2 万行。

## 与 v3 的取舍

**保留**：工作台/实例库/内容工坊/偏好设置四页结构；常驻底部启动坞；实例详情页签；控制台；S0–S7 状态机；命令面板；账号菜单；错误与空状态。

**移除**：深色底与黄昏壁纸、青紫极光渐变、发光阴影、玻璃拟态、侧栏右侧的装饰渐变；**模组更新检查**（首页更新卡、详情页"检查更新"与行内更新、商店"可更新"标记、设置里的自动检查更新）。

**新增**：工作台改为"全宽主卡 + 三列信息卡"，主卡右侧是游玩摘要（本周时长 / 世界 / 存档 / 模组），不再有右侧小卡堆叠；实例卡中间信息行；详情页右栏"兼容性检查"；商店卡状态收敛到标题行；向导去掉与卡片重复的底部动作栏。

## 截图

```bash
CHROME=~/.cache/ms-playwright/chromium-1248/chrome-linux64/chrome
for p in home instances detail store wizard settings states; do
  "$CHROME" --headless --no-sandbox --disable-gpu --hide-scrollbars \
    --window-size=1280,800 --screenshot=docs/screenshots/v4/$p.png \
    "file://$PWD/docs/prototypes/v4/prototype-v4.html?p=$p"
done
```

`?p=<id>` 只渲染单屏并去掉文档头，便于截图；不带参数时是完整的可浏览文档。

## 实现顺序

1. 替换 `Design.kt` 的色板与圆角/字号令牌（编译期即可发现遗漏）。
2. 抽出 `SurfaceCard` / `PrimaryButton` / `StatusChip` 三个基础组件，对齐 07 屏。
3. 重做骨架：窗口标题栏 28px（窗口按钮独占右上角一行）、侧栏 212px、顶栏 56px、底部启动坞 68px。
4. 按 01 → 02 → 03 → 04 → 05 → 06 逐屏替换。
5. 用 `uiFlowTest` 守住交互断言，最后跑 `playerE2E`。
