# StarPet 星伴 · 离线二次元桌宠养成应用

> 完全离线运行的 Android 桌面宠物：创建、培养、换装、互动、成长，
> 全部数据保存在本地。无云服务、无账号、无网络接口、无第三方付费 SDK。

![主题](./docs/assets_preview.png)

---

## 一、功能总览

| 功能 | 说明 |
| --- | --- |
| 🧒 像素角色 | 5 个 96×96 高清像素角色（×3 渲染为 288px）：小男孩 / 小女孩 / 小鸡 / 小狗 / 小猫咪，**深色描边 + 奶油肤色**（#FCE5BD），4-6 层色阶 + 精致高光（参考线稿角色设计） |
| 🏃 三种形态 | 每个角色 3 种形态（影响桌面动画）：男孩举哑铃/办公、女孩跳绳/唱歌、小鸡吃玉米/太阳鸣叫、小狗啃骨头/追球、小猫玩毛线/打盹；桌宠会随机展示其它形态，灵动活泼 |
| 🪟 悬浮桌宠 | 小巧的 WindowManager 悬浮窗（`TYPE_APPLICATION_OVERLAY`），可拖动、单击互动、双击唤醒应用，空闲自动靠边停靠；**只在 StarPet 应用内 + 桌面主屏幕显示**（打开其他应用时自动隐藏，绝不遮挡/影响其他应用；桌面显示需在设置中授予"使用情况访问"权限） |
| 🐾 精灵动画 | Canvas + 像素帧序列（idle/happy/sleep/touch + 2 个活动形态），Choreographer 驱动，息屏自动暂停 |
| 💬 语言气泡 | 事件 + 性格权重 + 等级 加权随机台词（72 条内置 + 用户自定义），3 秒自动消失，带进出动画 |
| 🧠 性格系统 | 温柔 / 活泼 / 傲娇 / 高冷 四维（0-100），主导类型判定，性格化台词加权 |
| 📈 养成系统 | 等级 1-100（每 100 经验升级），打开 +5 / 点击 +1 / 陪伴 +2/min，亲密度 0-100，离线衰减 |
| 🎨 换装系统 | 图层合成（base → hair → clothes → accessory）；头饰：兔子耳朵 / 小帽子 / 狐狸耳朵；服装：蓝色 / 黄色 / 绿色纯色上衣；升级解锁新外观 |
| ✍️ 台词管理 | 设置页可**自定义添加台词**（按事件：害羞/开心/入睡/升级/问候/日常），与内置台词一起加权随机出现在气泡中，可删除/清空 |
| 🖼️ 自定义头像 | SAF 图片选择 → 拖拽裁剪 → 缩放生成头像；**头像会成为悬浮桌宠的新形象**（呼吸动画），原角色数据保留，随时可切回像素角色 |
| 🗂️ 本地语言库 | `assets/language/*.json`，6 类事件 72 条台词，性格标签加权 |
| 💾 备份恢复 | 单 JSON 文件导出/导入（含宠物、设置、自定义头像 base64、**自定义台词**） |
| 🎨 主题 | 深空星海（默认暗黑科技）/ 极简纯黑（OLED 省电）/ 晨光治愈（浅色） |

## 二、技术栈

- **语言**：Kotlin 2.0.20
- **最低系统**：Android 7.0（minSdk 24）；单个 APK 同时兼容 Android 7.0 ~ 15+（含 Android 11 / 15），无需分版本安装包
- **UI**：Jetpack Compose（BOM 2024.09.03，Material 3）
- **架构**：MVVM + Clean Architecture（多模块）
- **数据库**：Room 2.6.1（SQLite 本地）
- **异步**：Kotlin Coroutines + Flow（StateFlow 管理 UI 状态）
- **动画**：Canvas + SpriteAnimationController（Bitmap 帧序列）
- **本地文件**：Storage Access Framework（SAF）
- **权限**：SYSTEM_ALERT_WINDOW（悬浮窗）、前台服务（specialUse）、PACKAGE_USAGE_STATS（可选，桌面显示检测）
- **构建**：Gradle 8.8（Kotlin DSL）+ AGP 8.5.2 + JDK 17

## 三、项目结构（多模块 Clean Architecture）

```
StarPet
├── app                      # 壳工程：组合根（手动 DI 容器）、导航、主题、清单、图标
├── core
│   ├── model                # 领域模型（纯 Kotlin JVM）：Pet / 性格 / 养成 / 互动 / 语言 / 解锁
│   ├── database             # 数据层：Room 实体/DAO、仓库、DataStore 设置、备份恢复
│   ├── animation            # 能力层：SpriteAnimationController 精灵动画
│   └── utils                # 能力层：位图工具、换装合成器、语言管理器、设计系统（主题/组件）
├── feature
│   ├── home                 # 首页：宠物展示、等级/亲密度、快捷互动、经验进度
│   ├── pet                  # 宠物页：属性、性格雷达图、成长档案、改名
│   ├── customize            # 外观页：角色选择、图层换装、保存皮肤、自定义头像裁剪
│   ├── growth               # 成长页：等级经验、养成规则、解锁里程碑时间线
│   └── setting              # 设置页：权限、悬浮开关、自动隐藏、气泡、台词管理、主题、备份、数据管理
├── service
│   └── floatingpet          # 悬浮桌宠前台服务：悬浮窗管理、宠物视图、语言气泡、陪伴结算、桌面/应用页显示策略
├── assets                   # 素材（app/src/main/assets）
│   ├── character            # 像素角色图层：boy/girl/chick/puppy/kitty + 头饰×3（兔耳/帽/狐耳）+ 服装×3（蓝/黄/绿）+ 配饰×3
│   ├── animation            # 动画帧：每个角色 idle(4) / happy(4) / sleep(3) / touch(4)
│   └── language             # 语言库：touch / happy / sleep / level / greet / idle（JSON）
└── tools
    └── generate_assets.ps1  # 像素素材生成脚本（PowerShell + System.Drawing，96×96 网格，可重跑）
```

**依赖方向**：`app → feature/* → core/*`，`service` 独立供 `app` 与部分 feature 使用；
`core:model` 零 Android 依赖（纯 Kotlin），全部养成/性格/语言/互动规则可单元测试。

## 四、构建与运行

```bash
# 环境要求
#   JDK 17、Android SDK（platform 35 + build-tools 36.0.0）、网络可访问 google()/mavenCentral()
#   首次构建会自动下载依赖

# 调试包
./gradlew :app:assembleDebug
# 发布包（使用项目内 starpet-release.keystore 签名）
./gradlew :app:assembleRelease
# 单元测试（离线断言运行器，无需 JUnit）
./gradlew :core:model:runLogicTests
# 重跑素材生成
powershell -ExecutionPolicy Bypass -File tools/generate_assets.ps1

# 产物
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

> **版本兼容**：单个 APK 适用于 **Android 7.0（API 24）~ Android 15（API 35）+**，已做版本分支适配——
> 悬浮窗类型（API 26+ 用 `TYPE_APPLICATION_OVERLAY`，7.x 用 `TYPE_PHONE`）、通知渠道（API 26+ 才创建）、
> 前台服务类型（API 34+ 用 specialUse）、通知权限（API 33+ 请求）、使用情况访问（API 29+ 检测）、
> edge-to-edge（Android 15 强制，`enableEdgeToEdge` + Scaffold insets 已处理）、包可见性（Android 11+ `<queries>` 声明）。
> 无原生库（天然兼容 Android 15 的 16KB 页大小）。

安装后：
1. 打开应用 → 首次启动自动孵化一只"星伴"（打开应用 +5 经验、问候台词）。
2. 设置页 → 授予"悬浮窗权限"→ 点击"启动"，桌宠即驻留应用页面。
3. 桌宠互动：
   - **单击**：点头部=开心、摸身体=害羞、长按=特殊动作（+经验/亲密度，弹性格台词气泡）
   - **双击**：唤醒应用（桌宠与软件互相切换）
   - **仅显示在 StarPet 与桌面**：桌宠只在 StarPet 页面与桌面主屏幕出现（设置页可关闭"桌面也显示桌宠"）；打开其他应用时自动隐藏，服务与养成继续运行，回到应用/桌面自动恢复，绝不遮挡其他应用。桌面显示需在系统设置中授予"使用情况访问"权限（设置页有"去授权"入口），未授权时自动降级为"仅应用内显示"
   - **换角色/换形态**：外观页选择角色（5 个）与形态（3 种活动姿势），保存后桌面动画即时同步；桌宠还会随机展示其它形态的动作
   - **换头饰/服装**：外观页切换图层（头饰：兔子耳朵🐰/小帽子🎩/狐狸耳朵🦊；服装：蓝色🔵/黄色🟡/绿色🟢 纯色上衣；配饰），预览即时更新
   - **自定义台词**：设置页"台词管理"选择事件（害羞/开心/入睡/升级/问候/日常）→ 输入台词 → 添加，之后互动气泡会与内置台词一起加权随机出现；可删除或一键清空
   - **自定义头像**：外观页选图裁剪 → 头像即成为桌宠新形象（悬浮宠物直接展示该图片）；想换回像素角色，重新选角色保存即可（原角色数据保留，不丢失）
   - 空闲 60 秒自动靠边停靠（淡出），单击唤醒并还原位置

> **离线构建说明**：本仓库在无网络沙箱中开发验证，`gradle/plugin-repo/` 提供了两个
> 离线缺失的插件 marker（`com.android.library`、`kotlin.jvm`），根 `build.gradle.kts` 中
> 有依赖版本 `force` 钉死段（与本地缓存一致）。联网环境下可删除这两处，使用最新依赖。

## 五、测试方式

- **单元测试**（18 项）：`./gradlew :core:model:runLogicTests`
  - 养成：100 经验升级、溢出保留、连升、满级封顶、属性夹紧、陪伴结算、离线衰减
  - 性格：主导类型判定、维度取值、随机生成边界
  - 互动：点头/摸身/长按的数值与事件映射
  - 语言：等级过滤、空池容错、种子确定性、性格加权（含自定义台词合并池）
  - 解锁：等级门槛、里程碑区间
  - 沙箱无网络无法下载 JUnit，故内置断言运行器；联网后可将各 `testXxx` 迁移为标准 `@Test`。
- **真机/模拟器验证**：见 `docs/` 截图（首页、宠物、外观、成长、设置、悬浮桌宠、气泡、主题）。
  - 已验证：桌宠在应用内与桌面主屏幕显示、打开其他应用时窗口 GONE（不遮挡）、回应用/桌面自动恢复、关闭"桌面显示"开关后桌面不再显示；
  - 已验证：台词管理添加 → Room 持久化 → 互动气泡加权随机出现 → 删除/清空；
  - 已验证：头饰（兔耳/帽/狐耳）与服装（蓝/黄/绿）换装预览与保存。

## 六、性能设计（目标：普通手机流畅）

- 动画：Choreographer 帧驱动 + 帧变化才 `invalidate`（空闲 18fps、睡眠 6fps），息屏自动暂停；
- 位图：256×256 帧序列（约 1.5MB 常驻），换装/头像按需合成，服务销毁统一 `recycle()`；
- 内存：单宠单窗口，头像 256px，预估常驻 < 60MB（目标 < 150MB）；
- 电池：前台服务 + 低重要度通知，悬浮可见时才结算陪伴（每分钟一次写入）；
- 自动隐藏：空闲 60 秒淡出并靠边，降低存在感与功耗。

## 七、数据与隐私

- 宠物数据与**自定义台词**存于 Room（`starpet.db`，v4 含 custom_phrases 表），设置存于 DataStore（Preferences）；
- 备份为单 JSON 文件（SAF 选择保存位置），含宠物、设置、自定义头像 base64 与自定义台词，可随时恢复；
- **零网络权限**：`AndroidManifest.xml` 未声明 `INTERNET`，应用完全离线。

## 八、截图

| 页面 | 文件 |
| --- | --- |
| 首页 | `docs/screenshot_01_home.png` |
| 宠物页 | `docs/screenshot_02_pet.png` |
| 外观页 | `docs/screenshot_03_customize.png` |
| 成长页 | `docs/screenshot_04_growth.png` |
| 设置页 | `docs/screenshot_05_setting.png` |
| 桌面悬浮 | `docs/screenshot_07_floating_desktop.png` |
| 气泡-问候 | `docs/screenshot_08_bubble_greet.png` |
| 气泡-开心 | `docs/screenshot_09_bubble_happy.png` |
| 气泡-害羞 | `docs/screenshot_10_bubble_touch.png` |
| OLED 主题 | `docs/screenshot_11_theme_oled.png` |
| 素材总览 | `docs/assets_preview_pixel.png` |
| 角色×形态总览 | `docs/assets_preview_forms.png`（15 种形态组合） |
| 桌面显示桌宠 | `docs/demo/desktop_pet.png` |

---

*StarPet v1.0.0 · 完全离线的二次元桌宠 · 只属于你的小家伙*
