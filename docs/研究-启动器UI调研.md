# 桌面端 Minecraft 启动器 UI/UX 调研报告

> 用途：为新的 Kotlin Compose Desktop 启动器（深色主题、默认窗口 1280×800）提供布局决策依据。
> 调研方式：仅 web_search / web_fetch。minecraft.net、tlauncher.org、multimc.org、gdlauncher.com、feedback.minecraft.net 在本网络环境被 Cloudflare/TLS 拦截，已改用官方文档站、GitHub 仓库 raw 源、Overwolf 商店页、TLauncher 官方镜像站（tlauncher.ua）等替代来源；所有关键结论均附来源 URL。
> 覆盖对象：官方 Minecraft Launcher、HMCL、TLauncher、CurseForge App、Prism Launcher（MultiMC 后继）、ATLauncher，并附 GDLauncher 摘要。

---

## 1. 逐启动器分析表（a–f）

| # | 启动器 | a) 整体骨架 / 导航模型 | b) 功能落位 | c) 主 CTA 位置与状态机 | d) 实例组织 | e) 亮点 / 痛点 | f) 截图与演示 |
|---|--------|------------------------|-------------|------------------------|-------------|----------------|--------------|
| 1 | 官方 Minecraft Launcher（3.x 新 UI） | 左侧竖向导航（Home、Java Edition、Bedrock、Dungeons 等各游戏 + What's new + Settings），左下显示启动器版本；左上角 gamertag 账号下拉；页面内再分顶部 Tab（Java 页 5 个 Tab：Play / Installations / Realms / Skins / Patch notes）→ **左侧栏 + 页内 Tab 两级导航** | 版本选择 = Java 页 "Installations" Tab：安装列表（图标/名称/版本/最近游玩）+ "New installation" 按钮 + 排序/搜索 + Releases/Snapshots/Modded 复选；新建/编辑对话框：图标(128×128 png)、名称、版本下拉（含老版本，需设置开启 "Show historical versions"）、游戏目录、分辨率、Java 可执行文件、JVM 参数、"Server" 下载服务器端按钮。账号 = 左上 gamertag 下拉（Help/Manage profile/登出/多账号切换[仅 Linux/macOS]/View all accounts）+ Settings→Accounts。日志 = 仅设置项 "Open output log when MC starts"（无窗口内控制台）。文件校验 = Bedrock 页 Installation Tab（Install/Repair/Uninstall）；JRE = 默认捆绑，可在安装对话框指定 Java | "Play" 大按钮位于 Java 页 Play Tab（内容区右下）；Home 页 Play 带下拉（选游戏+安装）。状态：未购买→"Buy Now"；未下载→"Download/Play" 合一；运行中可再按 Play 开多实例；Bedrock 不支持→"Not Playable on this Device"；设置可选 Play 按钮动画 | 列表式（Installations 行，非卡片）；壁纸/key art 用于各游戏 Play 页全屏背景，侧栏图标可做活动动画 | 亮点：账号体系完整、老版本可达、皮肤管理独立 Tab。痛点（wiki 可证）：Java 无内置模组管理（Modded 只是目录标记）；多账号切换限 Linux/mac；日志藏在设置开关里；"Installations" 与 "Play" 分两个 Tab，版本管理离启动按钮远；Home 被促销/新闻/Minecoin/Inbox 占据 | minecraft.wiki/w/Minecraft_Launcher（图库含 Launcher JE tab、New Installation、Launcher installations 等截图）；minecraft.net/en-us/download |
| 2 | HMCL（3.x 新界面） | 顶部工具栏（返回/标题/帮助/最小化/关闭，双击切最大化）+ 页面容器（**页面栈**，二级页有返回键）；首页 = 左侧边导航栏（3 组：账户组 / 游戏组 / 通用组）+ 中间内容 + 右下"启动游戏"面板 → **侧边菜单 + 页面栈** | 账号 = 侧栏账户项（头像+名称+类型）：点击进入账户列表页（微软登录/离线登录/authlib-injector），右键快捷切换，**滚轮直接换号**；版本选择 = 侧栏"下载"→"游戏"选项卡：全部版本列表（新→旧）+ 右下角"安装"按钮；无实例时点"开始游戏"自动装最新正式版再启动。模组 = "下载"→"模组"：搜索框（中英文）+ 右上角下载源切换（CurseForge/Modrinth/MC百科）+ 版本列表 →"安装到当前实例"，前置依赖自动提示；实例内"自动安装"页 = 加载器图标网格（Forge/NeoForge/Fabric/Quilt/Cleanroom/LiteLoader）选版本一键装，X 删除。JRE = 设置→Java 管理（已装列表/下载 Java/手动添加路径）+ 启动时缺 Java 提示下载。日志 = 启动控制台 + 崩溃弹窗"导出游戏日志"(zip)。设置 = 设置页侧栏分组：全局游戏设置（含**版本隔离**）/Java 管理/通用/外观（主题配色+背景图）/下载/帮助/反馈/关于 | 右下"启动游戏"大按钮 + 旁边的"切换实例"下拉菜单；无实例→"开始游戏"（自动下载最新版，HMCL 特色） | 列表式：侧栏常驻"当前实例"项（滚轮切换）+ "实例列表"页；实例内左侧子菜单（自动安装/模组管理/游戏设置/浏览文件夹/多人联机）。壁纸 = 可更换的启动器背景图（个性化主题页） | 亮点：滚轮换号/换实例极快、下载源三合一、加载器一键装、崩溃日志一键导出、整合包导入（Curse/MultiMC/Modrinth）、版本隔离防污染、深色可换主题。痛点：功能入口分散（模组搜索在"下载"而非实例内）；"版本隔离"要进设置手动开才安全；页多且层级深（官方 2026 年专门写了《界面功能介绍》文档说明） | docs.hmcl.net/launcher/gui-features.html（全套截图）；hmcl.huangyuhui.net；github.com/HMCL-dev/HMCL/releases |
| 3 | TLauncher | **单页布局**：顶部账号/皮肤区 + 中部新闻流 + 底部操作条（左侧登录/昵称输入 + 版本下拉 + 加载器勾选 + 内存滑杆，右侧大号黄色"Play"按钮 + "TL MODS"按钮 + 设置/文件夹图标）；子页面（TL MODS 模组系统、设置、登录窗）为按钮进入 → **单页 + 按钮跳转** | 版本 = 底部下拉（最新正式版/最新快照/Alpha 起全部官方版本）；Forge/Fabric/OptiFine/NeoForge = 底部复选框一键装（官网宣称"一键安装"）；模组 = "TL MODS"页：4 个 Tab（Mod-паки 整合包/Mods/资源包/地图）+ 顶部"Создать"创建整合包（名称+MC 版本+Forge 版本+内存选项）；整合包详情子 Tab（图片/版本/模组/资源包地图）；模组列表：点列表标题搜索（蓝色放大镜）、每模组 on/off 开关（灰=禁用）、右侧类别图标、右上角类别筛选、扳手/螺丝刀图标→手动安装/备份；账号 = 左侧登录框（离线昵称）或"许可账号"登录（邮箱+密码走官方服务器）；日志 = .tlauncher/logs/tlauncher/ 文件（用户评论中可见路径），崩溃有"开发者控制台" | 右下大号黄色"Play"；下载中=文件进度，完成自动进入游戏；Play 旁"TL MODS"是第二入口 | 单主游戏目录 + 每整合包独立文件夹（Versions 下）；缩略图/壁纸 = 中部新闻图、整合包封面列表 | 亮点：零配置上手（装完直接玩）、皮肤/披风/HD 皮肤体系、整合包兼容检查（宣称）、广告免费+Premium 去广告。痛点（评论区高频）：整合包**无 CF 式更新机制**、不认第三方/外部模组、"装完模组怎么启动"困惑（TL MODS 与 Play 关系不直观）、1.12.2 等老版本 forge 崩溃、广告、无逐实例 JVM 参数（仅内存） | tlauncher.org/en（官网，CF 拦截）；镜像 tlauncher.ua/ru/（front_page 系列界面图）；tlauncher.org/img/login-tlauncher-2-how-start.png；i.tlauncher.org/images/list-modpacks-on-tlauncher.png、list-mods-tlauncher.png、categories-mods-tlauncher.png、manual-install-on-modpack-tlauncher.png、backup-on-tlauncher.png、create-modpack-on-tlauncher.png、full-story-modpack-tl.png |
| 4 | CurseForge App（Overwolf 桌面版） | 左侧图标导航栏（My Mods / Library / Projects / News / Settings 一类）+ 顶部页头 + 主内容区；以**游戏为一级维度**（Library=已装游戏，My Mods=我的整合包/配置）→ **左侧图标 rail + 内容页** | 整合包安装 = Projects 浏览/搜索 → 整合包页（横幅 banner + 信息区 + Install/Play）；模组 = 整合包页"Add"→ 搜索+模组列表（选版本、勾选）；已装模组 = "Mods"区（每模组：版本下拉/更新/禁用开关）；自动检测手动放入的模组；账号 = CurseForge/Overwolf 网站账号（无离线账号）；JRE = 按整合包需求自动装 Java（App 内置）；日志 = 无内置控制台（Minecraft 已知缺失） | 整合包页右侧大"Play"按钮；安装前为"Install"；模组区有"Update All"与单模组 Update；下载 .jar 藏在 Install 的小箭头里（用户吐槽） | 卡片式：My Mods 网格（整合包 banner 缩略图）；Library 游戏图标网格 | 亮点：发现体验标杆（搜索/类别/banner 缩略图）、一键装整合包+整包更新、模组启停/版本切换完整。痛点（ideas 板高票）：模组编辑区垂直空间太小、整合包信息区占比过大（CF-I-4226）；筛选按钮（active 状态）不可点（CF-I-4226）；50 个整合包无文件夹归组（CF-I-3817）；搜索只匹配名称、不能"找含某模组的包"（CF-I-6817/CF-I-6819）；下载前看不到包内模组清单（CF-I-5128）；无模组冲突/重复检测（CF-I-3506）；不显示客户端/服务端标记（CF-I-5021） | overwolf.com/app/overwolf-curseforge（4 张截图+视频）；curseforge-ideas.overwolf.com/ideas/CF-I-4226 等 |
| 5 | Prism Launcher（MultiMC fork，界面同源） | 顶部菜单栏（File/Edit/Settings/View/Help）+ 工具栏（Add Instance、Refresh、设置）+ 中部**实例网格** + 启动时控制台；右键空白/实例唤出上下文菜单 → **经典菜单栏 + 网格 + 对话框**（多页面靠模态对话框完成） | 创建实例 = 工具栏"Add Instance"或右键空白"Create instance"→ 对话框：左侧平台栏（Import/ATLauncher/CurseForge/FTB Legacy/FTB App Import/Modrinth/Technic）+ 右侧版本选择（vanilla）或平台浏览。实例编辑 = 右键→Edit 对话框，Tab：Version（加载器选择 Fabric/Forge/NeoForge 等）、Mods（列表 + "Download Mods"→ 选 Modrinth/CurseForge → 搜索/浏览 → "Select mod for download" 进队列 → OK）、Notes、Screenshots、Worlds、Settings（逐实例 Java/JVM/内存）、Game Files（MultiMC/Prism 提供 Verify 重新校验/补齐缺失文件）。账号 = 主窗口多账号管理（MS OAuth 走浏览器 + 离线账号）。JRE = 首次启动 Java Wizard；Settings>Java 自动检测+自动下载 Mojang Java（版本映射：8/17/21），可逐实例覆盖；文档推荐 Temurin。日志 = 控制台面板（Settings>Console 控制何时弹出、历史行数、字体） | **主窗口无常驻 Play 按钮**：双击实例卡片启动，或右键"Play"/"Open Console"；运行中卡片带状态图标；首启被 Java Wizard 门控 | 卡片网格：实例图标（可自定义/用游戏截图）+名称；实例隔离是一等公民 | 亮点：实例完全隔离、六平台整合包导入、Java 自动检测+自动下载（最完整）、逐实例一切、控制台策略可配、主题系统（含暗色）。痛点：启动靠双击/右键（发现性差，CTA 不常驻）；模组下载是独立对话框（与实例列表割裂）；菜单密集偏极客；卡片信息少（默认不显示版本文字）；无"启动页/首页"概念，打开即实例墙 | prismlauncher.org（官网+wiki）；raw.githubusercontent.com/PrismLauncher/prismlauncher.org/main/public/img/screenshots/ 下全套深色/浅色截图；multimc.org |
| 6 | ATLauncher | 顶部 Tab（Instances / Create Pack / Packs / Accounts 等）→ **页内 Tab 导航**；底部常驻"账号切换器"（登录后账号显示在 launcher 底部） | 创建 vanilla 实例 = Create Pack Tab：选 MC 版本 + 名称/描述 + 可选加载器（选后出现加载器版本下拉）→"Install"。整合包 = Packs Tab：搜索 + 左侧平台 Tab（ATLauncher/CurseForge/Modrinth）浏览 →"New Instance"→ 命名+选包版本 →"Install"。启动 = Instances Tab 每实例卡片上的"Play"按钮，**Play 右侧小箭头下拉→"Play Offline"**。模组管理 = 卡片"Edit Mods"→ 全屏列表：复选框 + 底部按钮（Enable/Disable Selected、Delete Selected、Check For Updates、Reinstall）+ 右键看详情（CF/MR 外链、作者链接）。模组下载 = 卡片"Add Mods"→ 左上**来源下拉（CF/MR）**+ **内容类型下拉（Mods/Plugins/Resource Packs/Shader Packs/Worlds）**+ 类别下拉 + 右上搜索框。账号 = Accounts Tab"Login With Microsoft"（浏览器 OAuth）；仅 MS 账号，无离线 | 每实例卡片上"Play"（卡内 CTA）+ 离线下拉；安装流程 CTA 为"Install" | 卡片式：Instances Tab 网格，卡片上直接挂 Play / Edit Mods / Add Mods / 设置 | 亮点：卡片即操作中心（Play 在卡上）、双来源模组搜索控件完整（来源×类型×类别×搜索）、离线启动下拉、多账号底部切换。痛点：必须 MS 正版（无离线）；创建/浏览/管理拆在 3 个 Tab；模组详情依赖右键；官方文档自述 CF 搜索不准需换 MR | wiki.atlauncher.com/getting-started/*（创建实例/登录/下载内容/管理内容/启动，均配截图）；atlauncher.com |
| 7 | GDLauncher（摘要） | 官网 gdlauncher.com 本次调研被网络拦截，仅得商店/搜索摘要：界面为**实例中心式**（类 Prism 网格 + 每实例 Play），主打 CurseForge & Modrinth 一键整合包、自动 Java、自动更新、Cloud Instance Sharing（云端实例同步） | 未深入（来源不足） | 每实例 Play（官网演示图） | 卡片网格 | 亮点：云同步实例；痛点：信息获取受限 | gdlauncher.com（官网，未达）；fabricmc.net/wiki/player:tutorials:install_gdlauncher:windows |

---

## 2. 综合结论：新启动器的信息架构（IA）

### 2.1 核心判断（基于上表证据）

1. **"启动"是启动器唯一的动词级 CTA，必须常驻可见。** 官方（Play Tab 右下）、HMCL（首页右下"启动游戏"）、TLauncher（大黄色 Play）、ATLauncher（实例卡 Play）全部把主按钮放在**右下角或卡片右下**；唯一的例外 Prism 用双击/右键，被普遍评价为发现性差。→ 新启动器采用**全局常驻右下角启动按钮**，任何页面不消失。
2. **两级 IA：启动器级（管实例）+ 实例级（管单个实例的一切）。** 功能集 1/2/3/4/6/8 横跨两级；Prism 用对话框实现实例级（割裂），ATLauncher 用卡片内按钮（浅），HMCL 用"侧栏当前实例 + 实例管理页左子菜单"（深但清晰）。→ 采用 **HMCL 式两级**：侧栏固定"当前实例"快捷位 + 独立"实例详情"页（左子菜单）。
3. **导航模型选左侧栏（而非顶 Tab）。** 理由：功能页 ≥6（首页/实例列表/创建/下载中心/设置/联机），顶 Tab 在 1280 宽下 5 个以上开始拥挤（ATLauncher 4 Tab 已算多）；左侧栏在深色主题下是行业默认（官方/HMCL/CF App）；侧栏还能挂**当前实例与当前账号两个"常驻状态对象"**（HMCL 的滚轮切换是公认最顺手的快捷操作）。
4. **实例组织：卡片网格为主、列表视图可切换。** ≤20 个实例用卡片（CF/AT/Prism 一致，banner/图标有识别价值）；>20 或窄窗用列表（官方 Installations、HMCL 实例列表）。卡片信息密度：图标+名称+版本+加载器徽章+最近游玩+状态点+卡内快捷操作。
5. **模组管理放实例内（Edit 式全屏），浏览/搜索做成带"来源×类型×类别×版本"四重过滤的对话框。** ATLauncher 的 Add Mods 控件（左上来源下拉+类型下拉+类别+右上搜索）是调研中最完整的参考；CF App 的痛点（筛选按钮不可点、编辑区太矮、下载入口藏箭头）说明：过滤器必须是真按钮、模组列表要 ≥50% 视口高、"安装"与"下载文件"并列可见。
6. **版本选择 = 全屏列表页 + 快捷下拉双轨。** 官方把老版本藏在设置开关里是公认痛点；TLauncher 底部下拉最快但藏了加载器。→ 创建实例时用"轨道 Tab（Release/Snapshot/old_beta/old_alpha）+ 搜索 + 列表"（HMCL 下载页模式），首页用"最近版本/当前版本"快捷下拉（TLauncher 模式）。
7. **日志必须有窗口内实时控制台。** 官方（只有设置开关）和 CF App（无控制台）是反面教材；Prism（控制台策略可配）和 HMCL（控制台+崩溃导出 zip）是正面教材。→ 全局底部可折叠控制台抽屉。
8. **JRE 走"自动检测 + 按需下载 + 缺失时一键补"三段式。** Prism 的 Java Wizard（首启）+ Settings>Java（自动检测/自动下载 Mojang Java）+ 逐实例覆盖是完整范本；HMCL 的"启动时提示下载 Java"处理了存量用户。→ 设置页 Java 组 + 启动前置检查。
9. **账号切换器做成顶栏右侧 chip + 下拉（含滚轮快捷切换），微软 OAuth 走系统浏览器。** 官方（左上 gamertag 下拉）、ATLauncher（底部切换器）、HMCL（侧栏项+右键菜单）都支持多账号；仅官方限制了 Linux/macOS 多账号——新启动器应全平台多账号 + 离线账号（HMCL/TLauncher 有，官方/ATLauncher 无，是差异化点）。
10. **深色主题下的视觉锚点：** 一个高饱和主色（建议草绿/青柠系，致敬 MC 品牌）只用于"可启动"状态的主 CTA 和运行状态点；下载中用中性蓝灰+进度环；失败用橙；其余界面保持低对比深灰分层（背景 #0f1115 / 面板 #1a1d24 / 描边 #2a2e38 一类）。

### 2.2 推荐 IA（与方案 A 一致）

```
L0 全局
├─ 标题栏(40px): [logo+应用名] … [账号chip(头像+昵称+类型)] [设置] [帮助] [— □ ×]
├─ 左侧导航(200px)
│   ├─ 实例组: 🏠 首页 | 📦 实例列表 | ➕ 创建实例
│   ├─ 内容组: 🌐 下载中心
│   ├─ 系统组: ⚙️ 设置
│   └─ 底: 启动器版本 + 更新点
└─ 主内容区(≈1040×760)
    ├─ 首页(实例驾驶舱)
    ├─ 实例列表(卡片网格⇄列表)
    ├─ 创建实例(3 步向导)
    ├─ 实例详情(左子菜单 180px + 内容 + 顶条常驻 Play)
    │   ├─ 模组管理 | 版本与加载器 | 游戏文件(校验) | 游戏设置(JVM/Java/窗口) | 联机 | 备注
    ├─ 下载中心(Tab: 游戏版本/模组/光影/资源包/世界 + 左过滤栏)
    └─ 设置(左分组: 通用/数据目录/Java/网络代理/账号/日志/外观/关于)
L1 全局浮层
├─ 控制台抽屉(底部 0↔220px, 任意页可开): stdout/stderr 页 + 级别过滤 + 导出
├─ 全局下载托盘(右下角): 并行任务列表(版本文件/模组/Java), 每项 进度%+速度+取消
└─ 崩溃弹窗: 错误摘要 + [导出日志zip] [查看控制台] [重试]
```

---

## 3. 候选布局方案（线框级）

### 方案 A（推荐）：左侧栏 + "驾驶舱"首页 + 全局右下启动面板

```
┌────────────────────────────────────────────────────────────┐ 40px 标题栏
│ ◇ NovaLauncher                          [🧑 Steve·MS] ⚙ ? ─ □ × │
├──────────────┬─────────────────────────────────────────────┤
│ 🏠 首页       │  [当前实例卡 120×88: 图标+名称+1.21.1·Fabric]      │
│ 📦 实例列表   │                                               │
│ ➕ 创建实例   │        （背景: 深色壁纸, 透明度 25%,            │
│ 🌐 下载中心   │          可换实例截图/版本 key art）             │
│ ⚙️ 设置       │                          ┌─────────────────┐ │
│              │                          │ [实例切换 ▾]     │ │
│              │                          │ [1.21.1·Fabric ▾]│ │
│              │                          │  ┌─────────────┐ │ │
│              │                          │  │   ▶ 启动游戏  │ │ │
│              │  中部: 可折叠信息条(公告/   │  │   (200×52)  │ │ │
│              │  整合包推荐, 单行 32px)    │  └─────────────┘ │ │
│              │                          │ [离线▾][🖥控制台]  │ │
│  v3.2.1 ●更新 │                          └─────────────────┘ │
└──────────────┴─────────────────────────────────────────────┘
  200px           1040px (右下 360×160 为启动面板)
```

**区域组件与交互流程：**
- 首页：启动面板固定右下（360×160）。实例切换下拉=最近 5 个+搜索；版本下拉=当前实例的已装版本+“管理版本…”（跳实例详情-版本与加载器）；启动按钮按 §4.5 状态机；控制台图标切换底部抽屉。空态（0 实例）：面板变 “开始游戏”（自动装最新正式版，HMCL 模式）+ 次级 “创建实例”。
- 实例列表页：顶部 56px 工具条（搜索 280 / 排序 / 卡片⇄列表切换 / “新建实例”主色按钮）；卡片 252×148，4 列（间距 16）：图标 48、名称、版本+加载器 chip、最近游玩、状态点（运行=绿脉冲）、悬停浮出 [启动][⋯]（⋯=重命名/图标/打开文件夹/复制/删除）。
- 实例详情页：顶条 64px（返回 / 图标+可编辑名称 / 版本 chip / 账号 chip / 右侧常驻 Play 140×44 + 控制台按钮）；左子菜单 180px 六项；内容区承载 §1-b 的实例级功能；底部控制台抽屉与首页共享同一实例。
- 下载中心页：顶部 Tab 5 个（游戏版本/模组/光影/资源包/世界）；左过滤栏 200px（来源 CF/MR 单选+“双源”、类别树、目标版本默认当前实例可改、加载器默认当前实例可改）；结果行 64px（图标 40 / 名称+作者 / 两行描述 / 下载量+更新时间 / 来源徽章 / 兼容徽章 / [安装到▾][🔗]）。整合包结果用 320 宽卡片（banner+“创建实例”）。
- 设置：独立页（非对话框），左分组导航 200px + 内容；组：通用 / 数据目录 / Java / 网络与代理 / 账号 / 日志 / 外观 / 关于。
- 全局下载托盘：右下角 320×N 堆叠卡片，每任务：名称+阶段（下载 x/y、SHA-1 校验、解压）+进度条+速度+✕取消；全部完成自动收起。

**优劣与适用：**
- 优：CTA 常驻右下（与官方/HMCL/TL 肌肉记忆一致）；两级 IA 与实例中心功能集完全对齐；侧栏天然容纳 6+ 页且深色适配好；控制台/下载托盘全局共享，状态不丢。
- 劣：侧栏占 200px 宽，主区 1040，模组列表列数受限（实测 6–7 列足够）；首页右下面板信息偏多，需克制（版本下拉默认收起）。
- 适用：1280×800 默认尺寸、面向“多实例+模组”混合用户的桌面启动器（**本项目默认方案**）。窗口 <1000px 时侧栏自动收为 56px 图标 rail（保留 A 骨架）。

### 方案 B：顶 Tab + 实例中心（ATLauncher / CurseForge App 混合）

```
┌────────────────────────────────────────────────────────────┐
│ ◇ NovaLauncher                              [🧑 Steve·MS] ? ─□× │
├────────────────────────────────────────────────────────────┤
│ [ 实例 ] [ 创建实例 ] [ 下载中心 ] [ 设置 ]                   │ 44px Tab 条
├────────────────────────────────────────────────────────────┤
│ ┌─左 320px──────────┐ ┌─右 960px──────────────────────────┐ │
│ │ 搜索 + 排序 + ➕    │ │ banner(实例截图/版本art, 960×220)  │ │
│ │ ▸ 1.21.1·Fabric    │ │   [名称+版本chip+账号chip]         │ │
│ │   1.21.1 生存       │ │                    ┌────────────┐ │ │
│ │ ▸ 1.20.1 整合包X    │ │                    │ ▶ 启动 220×56│ │ │
│ │   2026-11-02        │ │                    └────────────┘ │ │
│ │ ▸ 1.19.4 光影版     │ ├──────────────────────────────────┤ │
│ │                     │ │ [模组][游戏文件][版本/加载器][设置] │ │
│ │ (列表行 56px × N)    │ │  ── 模组快览 top8(可展开进全屏)──  │ │
│ └─────────────────────┘ └──────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

- 交互：左列表点选→右详情即时切换（无页面跳转，Master-Detail 单屏化）；banner 上直接挂大 Play；Tab 切换=全局上下文切换。
- 优：单屏同时看到“列表+详情+大按钮”，无侧栏、内容最宽；banner 视觉冲击强，最接近 CurseForge App 的“详情页+大 Play”范式，适合“商店感”品牌；实现上 Tab 只有 4 个，1280 宽无压力。
- 劣：Play 在 banner 内（右上/右中），与行业右下惯例有偏差；“创建/下载”切 Tab 后丢失当前实例上下文（需左列表保持选中回跳）；设置仍要左分组导航，等于内置方案 A 的局部；banner 在 800px 高下吃掉 220px，模组列表高度被压缩（CF App 同类抱怨）。
- 适用：定位偏“整合包商店+品牌门面”、实例数中低（≤15）的场景。

### 方案 C：三栏 Master-Detail（Prism / CF App 混合，面向重度用户）

```
┌────────────────────────────────────────────────────────────┐
│ 56px 图标rail        300px 实例列表         924px 实例详情      │
│ [📦][🌐][⚙][🧑]     搜索/排序/➕           [图标 名称 版本chip]  │
│  v3.2.1             ▸行: 图标+名+版本     [账号]   ┌────────┐  │
│                   │   徽章+状态点           (64px)  │▶启动    │  │
│                   ├──────────────────────┤         │ 160×48  │  │
│                   │ Tabs: 模组|文件|版本|设置|控制台  │        │  │
│                   │ 模组行: ☐ 图标 名称 版本▾ 更新点 ⋯   └────────┘ │
│                   │ 底部操作条: [启用][禁用][删除][检查更新] (AT 模式) │
│                   │ 控制台 200px 常驻可折叠                        │
└────────────────────────────────────────────────────────────┘
```
- 优：列表+详情永远同屏，10+ 实例效率最高；图标 rail 省横向空间；模组编辑区最宽，贴近 CF App/ATLauncher 的专业工具形态。
- 劣：三栏在 1280×800 下最拥挤（详情列仅 ~900，扣除子边距模组行只剩 5 列信息）；Play 在详情头部右上，偏离右下惯例；空态（无实例）时中间+右侧大片空白，首启体验弱于 A/B。
- 适用：窗口放大到 ≥1440 的专业形态，或作为方案 A 的“实例列表页-列表视图”的增强形态（A 的首页≈C 的详情栏，二者可融合：**A 为主，C 为宽窗/列表视图变体**）。

**结论：方案 A 作为默认设计基线；方案 C 的模组编辑区（行+底部操作条）吸收进 A 的“实例详情-模组管理”；方案 B 的 banner 首页可作为 A 首页背景层的可选样式。**

---

## 4. 通用 UX 模式清单（本项目落地规格）

1. **实例卡片 vs 列表**
   - 卡片（默认，≤20 实例）：252×148；图标 48（可自定义 png/128×128，官方安装对话框规范）；名称 1 行截断；第 2 行：`1.21.1 · Fabric` 版本+加载器 chip；第 3 行：最近游玩+磁盘占用（可选）；右上角状态点（绿=运行中脉冲，橙=有可更新模组，灰=异常）；悬停浮出 [▶ 启动] [⋯]。
   - 列表（可切换，>20 实例）：行高 56；列：图标 32 / 名称 / 版本+加载器 / 账号 / 最近游玩 / 状态 / ⋯。
   - 视图选择持久化；两种视图共享同一数据源与过滤（搜索按名称+版本子串）。
2. **模组搜索 / 筛选 / 分类**
   - 浏览态（下载中心/模组对话框）：四重过滤——来源（CurseForge/Modrinth，单选+“双源”默认 MR 优先，ATLauncher 双下拉模式）、内容类型（模组/光影/资源包/世界/插件）、类别（随来源变化，用 chip 行+可搜索下拉，**chip 必须是可点按钮**——CF-I-4226 教训）、目标版本+加载器（默认锁定当前实例，显式徽章，可改）。搜索框 debounce 300ms，支持中文（HMCL 支持中英文搜索是本地化优势）。
   - 结果行：图标 40 / 名称+作者 / 描述 2 行 / 下载量·更新 / 来源徽章 / **兼容性徽章**（与当前实例版本+加载器匹配=绿√，不匹配=灰并说明原因，TLauncher 的“兼容性检查”诉求 + CF-I-5021 客户端/服务端标记）。
   - 操作：`[安装到▾]`（当前实例/选实例）与 `[🔗 网站]` 并列可见（**不要**把 .jar 直链藏在箭头里——CF-I-3648 高票）。
   - 编辑态（实例内，ATLauncher Edit Mods 范式）：全屏列表区 ≥55% 视口高；行=复选框+图标+名称+版本下拉（可切版本）+更新点+启停 toggle+⋯；**底部固定操作条**：[启用选中][禁用选中][删除选中][检查更新][重装选中]（禁用=移入 disabled 文件夹不删文件，HMCL/AT 一致做法）；支持拖入 .jar 安装（HMCL 支持）。
3. **账号切换器**
   - 顶栏右 chip：头像 24（MS=皮肤/离线=默认 Steve 系头像）+ 昵称 + 类型徽标（MS/离线）；点击展开菜单：账号列表（单选 radio，带“默认”星标）、[＋ 登录微软账号]（OAuth→系统浏览器→回调）、[＋ 离线账号]（弹窗仅一个输入框：昵称，可选皮肤 URL）、[账号设置…→设置/账号页]、[登出]。
   - 快捷：菜单打开时滚轮切换（HMCL 验证过的最快路径）；切换后启动面板立即更新“用 X 启动”提示。
4. **启动按钮状态机**（全局唯一 CTA，160–220×48–56）
   ```
   S0 未登录        ──点击──▶ 账号登录页（按钮保持可点，文案“登录并游玩”，不要禁用）
   S1 无实例/选版本  ──▶ “开始游戏”=自动装最新正式版+启动（HMCL 零配置路径）
   S2 文件下载中     ──▶ 按钮内嵌进度条：“下载 37% · 12/42”，旁挂 ✕ 取消
   S3 SHA-1 校验中   ──▶ “校验文件…”（可并入 S2 同一按钮的阶段文案）
   S4 缺 Java       ──▶ “下载 Java 17 并启动”（Prism/HMCL 一键补装；已选版本映射：8/11/17/21）
   S5 可启动        ──▶ 主色“启动游戏”，旁挂 ▾（离线启动 / 打开控制台 / 以管理员…）
   S6 运行中        ──▶ 降饱和“运行中…”禁用 + 独立 [⏹ 停止] [🖥 控制台]（AT 卡上 Play 运行中禁用；官方允许多开→在 ▾ 里提供“再开一个”）
   S7 崩溃/异常退出  ──▶ 橙色“启动失败” + [查看日志] + [重试]，自动弹出崩溃摘要框（HMCL 模式，含“导出游戏日志”zip）
   任意态 ──▶ 由 [重新校验]（游戏文件页）进入 S3→S2 修复
   ```
   规则：任何阶段按钮不消失、不换位（只变文案/颜色/内嵌进度），避免用户找按钮；下载/Java 任务同时进入全局下载托盘。
5. **版本选择器（下拉 vs 侧栏常驻）**
   - 双轨制：① 创建实例/编辑版本 = 全屏“版本与加载器”页——左轨道 Tab：`Release | Snapshot | old_beta | old_alpha`（官方四类全暴露，**不要**像官方那样把 historical 藏进设置开关）+ 搜索框 + 右侧列表行（版本号/发布日期/大小/所需 Java 徽章），点击行=选中；② 首页 = 只读 chip 下拉“当前版本·加载器 ▾”（最近 5 条+“管理版本…”）。
   - 加载器选择同页：图标行 Fabric / Forge / NeoForge / OptiFine（+Quilt 可选），点击展开版本下拉（默认最新稳定，Fabric 默认勾选 Fabric API——HMCL 官方教程强调），**每个加载器右侧显示“该版本可用”**（1.20.1+ 推 NeoForge、≤1.20.1 推 Forge，Prism 文档建议逻辑）；互斥单选（HMCL：一个实例一种加载器）。
6. **日志面板**
   - 形态：全局底部抽屉 0↔220px，主内容区下压（不遮挡启动面板时自动避开右下 360×160 区域）；
   - 内容：`stdout | stderr` 两个页（MC 崩溃栈多在 stderr，分开可快速定位）；级别过滤（INFO/WARN/ERROR）+ 搜索框 + 时间戳开关；
   - 行为：自动滚动，用户上滑时暂停并显示“↓ 回到底部”悬浮按钮；新 ERROR 行高亮；抽屉顶条：[复制][导出 .log][清空]；
   - 策略（Prism Settings>Console 范式）：设置里可选“启动时显示 / 仅出错时显示 / 手动”；
   - 崩溃联动：游戏进程退出码≠0 → 抽屉自动展开 stderr + 崩溃弹窗（[导出日志 zip] 含 crash 文件+log，HMCL 的 minecraft-exported-crash-info 模式）。
7. **设置入口**
   - 双入口：标题栏 ⚙ + 侧栏“设置”（同一目标页）；独立整页（HMCL/CF 模式）而非模态对话框（Prism 对话框模式在 800px 高下内容局促）。
   - 左分组导航 8 组，每组落地功能集：通用（语言/启动后驻留/最小化到托盘/动画/硬件加速——官方 General 项全集）、数据目录（主目录/实例目录/缓存 + 打开资源管理器）、Java（检测列表/下载 Temurin 8·11·17·21/版本映射表/逐实例覆盖说明链接）、网络与代理（直连/HTTP/SOCKS5 主机端口/自动检测/下载源优先级/并发/SHA-1 校验开关默认开）、账号（见模式 3 的管理页）、日志（见模式 6 的策略）、外观（深色默认/强调色/首页背景图/卡片⇄列表默认值——HMCL 个性化主题能力）、关于（版本/检查更新/开源协议/反馈）。
8. **整合包（modpack）导入**（功能集 3 的延伸，Prism 六平台侧栏是标杆）
   - 创建实例页左侧平台栏：`Modrinth | CurseForge | 导入文件(.zip/.mrpack)`；浏览→卡片→[创建实例]→进入同一安装流水线（S2/S3/S4 状态机复用）。CF App 的痛点（下载前看不到包内模组，CF-I-5128）→ 卡片展开区列出前 20 个模组图标+“等 N 个”。

---

## 5. 参考截图 / 演示 URL 列表

**官方 Minecraft Launcher**
- Wiki 条目（含全部界面截图图库：登录页、Java Play 页、Installations、New installation、Settings 等）: https://minecraft.wiki/w/Minecraft_Launcher
- 官方下载/介绍页: https://www.minecraft.net/en-us/download
- 社区重设计讨论（导航/账号/安装/UX 话题，Cloudflare 拦截需浏览器打开）: https://feedback.minecraft.net/hc/en-us/community/posts/25492482424461-Redesign-for-the-Minecraft-Launcher-to-match-up-more-with-the-game

**HMCL**
- 界面功能介绍（官方 2026 文档，含顶部工具栏/首页/侧栏/启动面板/设置全套截图）: https://docs.hmcl.net/launcher/gui-features.html
- 截图直链: https://docs.hmcl.net/assets/img/docs/launcher/gui-features/global.png 、 topbar.png 、 home.png 、 home-sidebar.png 、 home-launch.png 、 settings.png 、 settings-global.png
- 自动安装/模组流程截图: https://docs.hmcl.net/launcher/auto-installing.html （Auto_Install_Page.png / AutoInstaller_ModLoader.png / AutoInstaller_ModAutoAdding.png / AutoInstaller_ModManualAdding.png / Crash_Report_Page.png，均在 https://docs.hmcl.net/assets/img/docs/auto-installing/ 下）
- 下载页流程: https://docs.hmcl.net/faq.html （img1–img4.png 于 /assets/img/docs/faq/）
- 版本隔离: https://docs.hmcl.net/launcher/isolation.html
- 官网（新界面+主题页）: https://hmcl.huangyuhui.net （assets/img/installer_page.webp 、 personalization_page.webp）
- GitHub Releases: https://github.com/HMCL-dev/HMCL/releases

**TLauncher**
- 官网: https://tlauncher.org/en/ （本次被 Cloudflare 拦截）
- 官方镜像站（界面营销图 front_page/*.png + 帮助/教程）: https://tlauncher.ua/ru/
- 启动流程截图: https://tlauncher.org/img/login-tlauncher-2-how-start.png 、 https://tlauncher.org/img/install-tlauncher-2-how-start.png
- 模组系统（TL MODS）教程+截图: https://tlauncher.ua/ru/news_26/modpack-system_5100.html （i.tlauncher.org/images/list-modpacks-on-tlauncher.png 、 list-mods-tlauncher.png 、 categories-mods-tlauncher.png 、 create-modpack-on-tlauncher.png 、 manual-install-on-modpack-tlauncher.png 、 backup-on-tlauncher.png 、 full-story-modpack-tl.png 、 tl-mods-active.png）
- 帮助目录（版本/快照/模组/Fabric/NeoForge/Java 安装）: https://tlauncher.ua/ru/help.html

**CurseForge App**
- Overwolf 商店页（4 张应用截图 + 演示视频 + 功能清单）: https://overwolf.com/app/overwolf-curseforge
- 截图直链: https://console-apps.overwolf.com/prod/apps/cchhcaiapeikjbdbpfplgmpobbcdkdaphclbmkbj/assets/48d8ea46-e628-41c8-84a8-d8e4a8f5d3b6.webp 、 d725e3b4-59e3-4a94-b4b4-e31bc79f7a89.webp 、 ef0e0406-3b6a-4d00-a218-77b8f32d7e85.webp 、 0b10dd56-c32d-47d2-b144-5e66064f5336.webp （同路径前缀）
- 演示视频封面: https://i.ytimg.com/vi/ZQOrgbHqfkY/mqdefault.jpg
- UI/UX 痛点板（含用户截图附件）: https://curseforge-ideas.overwolf.com/ideas/CF-I-4226 ；同类: CF-I-3648（下载按钮藏箭头）、CF-I-3817（整合包文件夹）、CF-I-6819（按模组搜包）、CF-I-5128（下载前看包内模组）、CF-I-3506（冲突检测）、CF-I-5021（客户端/服务端标记）

**Prism Launcher / MultiMC**
- 官网+Wiki: https://prismlauncher.org/ （wiki 源: prismlauncher.org/wiki/*）
- 关键 wiki 文档: 创建实例 https://prismlauncher.org/wiki/getting-started/create-instance ；模组下载 https://prismlauncher.org/wiki/getting-started/download-mods ；Java https://prismlauncher.org/wiki/getting-started/installing-java ；Java Wizard https://prismlauncher.org/wiki/help-pages/Java-wizard ；启动器设置 https://prismlauncher.org/wiki/help-pages/Launcher-settings
- 界面截图（深色/浅色全套，raw 直链前缀 https://raw.githubusercontent.com/PrismLauncher/prismlauncher.org/main/public/img/screenshots/ ）: LauncherDark.png 、 windows/LauncherDark.png 、 NewInstanceVanillaDark.png 、 NewInstanceModrinthDark.png 、 NewInstanceCurseForgeDark.png 、 NewInstanceATLauncherDark.png 、 NewInstanceImportFromZipDark.png 、 PropertiesDark.png 、 InstanceVersionDark.png 、 LoaderModsDark.png 、 ModInstallDark.png 、 ModUpdateDark.png 、 ModpackInstallDark.png 、 ModpackUpdateDark.png 、 InstanceNotesDark.png 、 InstanceScreenshotsDark.png 、 InstanceWorldsDark.png 、 CopyInstanceDark.png 、 JavaWizardDark.png 、 JavaSettingsDark.png 、 SettingsLauncherUserInterfaceDark.png 、 SettingsLauncherConsoleDark.png 、 SettingsProxyDark.png 、 SettingsAPIsAPIKeysDark.png
- MultiMC 官网（界面同源，本次未达）: https://multimc.org/
- GitHub Releases: https://github.com/PrismLauncher/PrismLauncher/releases

**ATLauncher**
- Wiki（每步配界面截图）: https://wiki.atlauncher.com/ ；创建实例 https://wiki.atlauncher.com/getting-started/creating-an-instance/ ；登录 https://wiki.atlauncher.com/getting-started/logging-in/ ；下载内容 https://wiki.atlauncher.com/getting-started/downloading-content/ ；管理内容 https://wiki.atlauncher.com/getting-started/managing-content/ ；启动 https://wiki.atlauncher.com/getting-started/launching-minecraft/
- 官网: https://atlauncher.com/ ；下载: https://atlauncher.com/downloads

**GDLauncher（摘要，官网未达）**
- https://gdlauncher.com/ ；Fabric 官方安装教程（含截图）: https://fabricmc.net/wiki/player:tutorials:install_gdlauncher:windows

---

### 附：调研限制说明
- minecraft.net、tlauncher.org（主域）、multimc.org、prismlauncher.org（直连）、gdlauncher.com、feedback.minecraft.net、youtube.com 在本调研网络环境均被 Cloudflare/网络策略拦截；对应信息取自：Minecraft Wiki（官方启动器条目）、docs.hmcl.net 与 hmcl.huangyuhui.net（HMCL 官方文档/官网）、tlauncher.ua（TLauncher 官方镜像，与 tlauncher.org 同源）、prismlauncher.org 网站仓库 raw 源码（Prism 官方 Astro 站点源）、overwolf.com 与 curseforge-ideas.overwolf.com（CF App 官方商店/反馈板）、wiki.atlauncher.com（ATLauncher 官方 wiki，含 raw 源）。
- GDLauncher 因官网与仓库均不可达，仅给出商店摘要级信息，未纳入 a–f 详表主体。
