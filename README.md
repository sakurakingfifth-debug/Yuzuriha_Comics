# Yuzuriha  Comics · Miuix Edition

基于 [raoxwup/haka_comic](https://github.com/raoxwup/haka_comic) 的第三方哔咔漫画客户端 fork，当前仓库为 [sakurakingfifth-debug/Yuzuriha_Comics](https://github.com/sakurakingfifth-debug/Yuzuriha_Comics)。项目保留 Flutter 跨平台架构与全部业务功能（账号、漫画、搜索、详情、章节下载、评论、阅读器、本地收藏与设置持久化等）。

> 本仓库的 UI 实现基于 [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) 的 Flutter 移植版 [`flutter_miuix`](https://pub.dev/packages/flutter_miuix) 1.4.0。原版 miuix 是 Compose Multiplatform 组件库，无法被 Flutter 直接依赖，因此这里使用其社区移植。
>
> 本轮（v2）以官方示例 **Miuix v0.9.5-beta02（`top.yukonga.miuix.uitest`，versionName `1.1.0.66248bac`）** 及其 APK 为唯一视觉基准，**推倒重写整个 UI 层**：页面骨架、底栏/顶栏、卡片层级、字体字重、配色、间距与控件尺寸都按示例重做，而不是在旧页面结构上替换控件。

> **Android Compose 原生重写（进行中）**：根据用户确认，正在以 Kotlin + Jetpack Compose + 官方 Miuix Compose 组件重建 Android 客户端，代码位于 [compose/](compose/README.md)。当前 Flutter 1.2.21（Debug 包与精简 Release 包）继续保留作为回退基线；原生开发版使用独立包名 `com.yuzuriha.inori.comics.compose`、标签 `Yuzuriha  Comics Dev`，可与 Flutter 版同时安装。原生版第一阶段已完成工程接入、miuix 主题/登录页、登录协议、DataStore 会话、三 tab 主框架、设置与关于/更新检查，并已实机验证断网进入主页与设置/关于页面。

## 界面预览

| 首页 · 浅色 | 首页 · 滚动后的玻璃顶栏 | 搜索 |
| --- | --- | --- |
| ![首页](screenshots/miuix-v2/home-light.png) | ![首页滚动](screenshots/miuix-v2/home-scrolled.png) | ![搜索](screenshots/miuix-v2/search-light.png) |
| **我的** | **设置 · 浅色** | **设置 · 深色** |
| ![我的](screenshots/miuix-v2/mine-light.png) | ![设置浅色](screenshots/miuix-v2/settings-light.png) | ![设置深色](screenshots/miuix-v2/settings-dark.png) |
| **主题模式下拉菜单 · 深色** | **设置 · 滚动后的玻璃顶栏** | **登录** |
| ![主题模式下拉菜单](screenshots/miuix-v2/dropdown-dark.png) | ![设置滚动](screenshots/miuix-v2/settings-scrolled.png) | ![登录](screenshots/miuix-v2/login-light.png) |

以上截图均由安装本轮 Debug APK 的 **OPPO PLG110（1272×2772，Android 17，density 560）** 真机采集。为在离线环境走查未登录页面，首页/我的/设置使用了本地预览登录态，因此部分网络卡片显示加载或错误占位；设置页、资源与主题切换均为真实运行界面。

![示例设置页（左）与新版设置页（右）对照](screenshots/miuix-v2/compare-settings.png)

## Android 应用信息

| 项目 | 值 |
| --- | --- |
| 应用名称 | `Yuzuriha  Comics`（按要求保留 `Yuzuriha` 与 `Comics` 之间的两个空格） |
| 当前版本 | `1.2.21`（`pubspec.yaml` 为 `1.2.21+3`，Android `versionCode` 3；关于页与设置页显示 `1.2.21`） |
| Android 包名 / namespace | `com.yuzuriha.inori.comics` |
| targetSdk | 37（Android 17） |
| minSdk | 28（Android 9） |
| compileSdk | 37.0（AGP 9 `release(37) { minorApiLevel = 0 }`） |
| 桌面图标 | 使用仓库内 [app_icon_source.png](assets/app_icon_source.png) 生成；支持 Android 8+ 自适应图标（背景/前景/单色主题图标），经典与现代两套动态图标均使用该头像 |

图标由 [generate_brand_icons.py](tool/generate_brand_icons.py) 脚本从原图生成并写入 Android 各密度资源（需 Python + Pillow + numpy）：

- 自适应前景为圆形头像，中心直径约 64dp，位于 66dp 安全区内；经典款为深灰背景 + 粉色描边，现代款为浅粉背景 + 玫瑰描边。
- `mipmap-anydpi-v26/ic_launcher.xml` 与 `ic_launcher_modern.xml` 分别组合背景、前景与 `monochrome`（Android 13+ 主题图标）。
- 旧版 `mipmap-*/ic_launcher.png`、应用内图标选择预览、登录页圆形 Logo、各平台 `assets/icons/*` 及 Fastlane 图标均已同步为新头像。

![图标预览](screenshots/miuix/preview_icons.png)

## 版本迭代约定

- 每次迭代将版本号增加 `0.0.01`：版本名最后一段按两位小数加一，例如 `1.2.21` → `1.2.22` → `1.2.23`。
- 同时把 `pubspec.yaml` 中 `+` 后面的 Flutter 构建号加一（当前 `1.2.21+3`，下一次为 `1.2.22+4`），保证 Android `versionCode` 单调递增。
- 关于页的 `Version` 与设置页标题副标题只展示版本名（`1.2.21`），不显示构建号；提交前同步更新本节与「验证结果」中的 APK 信息。

## 本轮重设计（v2）

### 1. 主题、字体与色彩

- **不再使用壁纸 Monet 取色**：`System` / `Blue` 直接使用 Miuix 官方 `lightColorScheme()` / `darkColorScheme()`（浅色主色 `#3482FF`、深色 `#277AF7`、浅灰页面底 `#F7F7F7`、纯白卡片）；红/粉/绿/黄/橙/紫使用示例 KeyColors 色板并派生按钮、滑块与禁用色。
- **示例字重还原**：官方示例在实机上呈现统一的粗体效果。Android 端改用系统字族 `sys-sans-en`（ColorOS SysSans；用标题区域与示例截图逐像素比对，匹配度约 0.97，而 Roboto 仅约 0.48），并通过 `fontWeightAdjustment` 对齐示例的标题/行标题/值/标签字重（有效约 w700）。桌面端保持默认字族与正常字重。
- 深浅色、跟随系统与 8 种主题色（System、Red、Pink、Green、Blue、Yellow、Orange、Purple）全部保留。
- **枚举选择行改为示例同款锚定下拉菜单**：主题模式、主题颜色、应用图标、图片质量、漫画块、分页模式不再弹出底部操作表。点击后在该行下方弹出 `MiuixOverlayDropdownPopup`（无标题、无取消按钮，选中项为主色 + 勾选，其他项为普通文字），行保持 17sp 当前值 + 上下双箭头并高亮。这与示例中 `Color Mode` 下拉的形态一致。
- 底部弹层与下拉弹层都从路由当前上下文读取主题 token，切换浅/深色时颜色即时变化。

### 2. 页面骨架与玻璃效果

- 所有页面使用 `MiuixPageScaffold`（`lib/ui/miuix_kit.dart`）：32sp 左对齐大标题 + 副标题、滚动后收缩为居中 20sp 小标题、玻璃返回/操作按钮、渐进模糊顶栏（`MiuixGlassTopAppBar` + `progressiveBlur`）。
- 顶栏滚动后叠加示例风格的薄染色渐变（surface 约 38% → 28% → 0）与渐进模糊：背景的色块/开关颜色仍然透出来，但形状被高斯模糊糊开，接近示例 App 的磨砂玻璃观感。
- 首页手机端底部为 `MiuixGlassNavigationBar` 悬浮胶囊（漫画 / 搜索 / 我的），宽屏为 `MiuixNavigationRail`；分类、搜索、我的三个 tab 使用同一玻璃顶栏但**各自保留滚动位置与折叠状态**。
- 修复 `flutter_miuix 1.4.0` 的 `GlassTopAppBar` 对 `contentOffset` 符号的假设：`HakaScrollBehavior` 通过翻转 `state.contentOffset` 使滚动后的模糊带与玻璃按钮生效，同时不改变 `heightOffset` 的折叠逻辑。
- 移除没有消费者的整页 `MiuixLayerBackdropCapture`，避免首页与每个子页每帧多一次整页离屏快照。

### 3. 版式与组件规范（对照示例）

- 页面左右 **12dp**，卡片 **16dp** 圆角，分组间距 **12dp**；卡片内默认**无分隔线**。
- 分组标题使用蓝灰 14sp 粗体（`MiuixSectionTitle`），与 28dp 左侧标题网格对齐。
- 偏好行文本优先（17sp，无彩色图标徽章）；导航行用右箭头，弹层枚举行用上下双箭头（`MenuListTile.withAction(selection: true)` / `.withValue`）。
- 主按钮 52dp 高 / 16dp 圆角 / 17sp 粗体；搜索与输入框为 22–26dp 全圆角灰色胶囊。
- 矢量图标统一来自 `AppIcons`（OS4 / Extended）；对话框、底部弹层、操作表、右键菜单、Toast 全部统一到 `lib/widgets/miuix_dialogs.dart` 的 Miuix 实现。

### 4. 全部页面重做

- **首页/分类**：搜索胶囊 → 文本快捷入口卡（排行榜/留言板/最近更新/随机本子）→ 三列分组海报网格（16dp 圆角卡片、宽屏自适应列数）；加载/错误改用 Miuix 状态卡。
- **搜索**：内嵌首页第三个 tab；胶囊搜索框、右侧筛选入口（启用筛选时高亮）、搜索历史与热门搜索标签、筛选底部弹层；独立 `/search` 路由同样可用。
- **我的**：移除模糊头像背景头部，改为 72dp 头像资料卡 + 最近浏览/收藏预览卡 + 文本菜单组；历史、收藏、我的评论、编辑资料全部改为玻璃大标题页。
- **设置**：重排为「账号与外观 / 哔咔 / 阅读与浏览 / 数据与备份 / 其他」5 组；设置首页带版本副标题；全部子页接入 `SettingsPageScaffold`（玻璃大标题页）；主题模式、主题颜色、应用图标与各枚举项使用锚定下拉菜单。
- **漫画详情与评论**：封面信息卡、4 个 52dp 操作按钮、阅读进度卡、分类/标签/作者卡、目录网格、简介与推荐；评论改为卡片列表与 52dp 胶囊输入条。
- **列表/排行/随机/本地收藏**：`MiuixPageScaffold` + 卡片化列表/海报卡；排行把 `MiuixTabRow` 放进顶栏 `bottomContent`；本地收藏在手机上使用页内 `MiuixSurface` 文件夹覆盖面板。
- **下载**：大标题「我的下载」+ 副标题任务数/速度；筛选/排序/批量选择动作移入玻璃顶栏；任务以单张 16dp 卡片行展示，选择态使用底部操作栏；公共 `Empty`、`ErrorPage`、`Tag`、`BasePage`、`Button`、`Toast`、`UiImage` 同步 Miuix 化。
- **阅读器**：阅读画布与手势、进度、章节切换逻辑不变；顶栏/底栏改为悬浮玻璃胶囊，章节抽屉、阅读设置分组卡片、页码胶囊、菜单锁与下一章按钮改为 Miuix 风格。
- **登录/注册**：92dp 品牌图标、品牌大标题与副标题、22dp 圆角输入框、52dp `MiuixPrimaryButton`；保留顶栏设置 ActionSheet、一键注册、凭据弹窗与全部校验/重试逻辑。
- **关于/通知**：关于页含品牌图标、更新卡、链接卡与 Miuix 更新对话框；通知页为头像 + 文案卡片列表。
- **关于页的项目信息**：简介文案改为 `Yuzuriha  Comics`；GitHub 链接指向 `sakurakingfifth-debug/Yuzuriha_Comics`；启动/手动检查更新读取该项目 `main` 分支的版本清单（jsDelivr 优先、GitHub raw 兜底），更新对话框的「前往」打开该仓库 Releases 页面。

### 5. 兼容与基础设施保留

以下内容不参与视觉绘制，或为 Flutter/Miuix 内部运行所需，因此保留：

- `MaterialApp.router`、`ThemeData`、`ColorScheme`：路由、Overlay、`MediaQuery` 与颜色桥接；实际颜色由 `HakaMiuixThemeHost` 映射为 Miuix token。
- `Material(type: transparency)` 与 `MaterialUiCompatibilityBridge`：`flutter_miuix` 1.4.0 的 `MiuixTextField` 内部使用 Flutter SDK 的 legacy `TextField`，需要一个透明的 legacy `Material` 与 `MaterialLocalizations` 祖先；不绘制任何 Material 表面。
- 文本选择 `SelectionArea`、桌面路由转场、导航/Overlay 基础设施。
- Material 图标仅剩 3 处，均为既有测试锁定的阅读器字形：`Icons.refresh`（图片重试）与 `Icons.keyboard_double_arrow_down`（平滑滚动按钮）。UI 层其他位置全部改为 Miuix 矢量图标或自绘图标。
- 全部业务逻辑、Provider、路由、本地数据库、下载/导出与阅读器状态管理未改动；旧测试依赖的 Key、Semantics 与文案均保留。

## 主要目录

```
lib/
  ui/haka_miuix_theme.dart          # 主题宿主、示例色板、系统字体与字重、Material 桥
  ui/miuix_kit.dart                 # MiuixPageScaffold、玻璃滚动修正、搜索胶囊、状态/按钮组件
  views/home/                       # 玻璃首页壳与悬浮导航
  views/categories/categories.dart  # 首页分类 tab
  views/search/                     # 搜索 tab、胶囊搜索框、筛选面板
  views/mine/                       # 我的、资料卡、历史/收藏/评论/编辑
  views/settings/                   # 设置首页与全部子页
  views/settings/widgets/           # Block 分组卡、MenuListTile 偏好行
  views/comic_details/              # 详情页与下载器/推荐/收藏夹
  views/comments/                   # 评论与子评论
  views/reader/                     # 阅读器与悬浮控制层
  views/download/downloads_ui.dart  # 下载管理页
  widgets/miuix_dialogs.dart        # 对话框/底部弹层/操作表/右键菜单统一 API
  widgets/                          # Miuix 化的 Toast/Empty/ErrorPage/Tag/UiImage 等
test/helpers/miuix_test_host.dart   # 测试用 legacy Material + Miuix 桥
```

## 开发与验证

环境要求：Flutter `3.50.1`、Dart `3.14.0`、JDK 21，以及与仓库配置一致的 Android SDK/NDK。项目位于非 C 盘路径；Flutter/pub/Gradle 缓存可重定向（`PUB_CACHE`、`GRADLE_USER_HOME`、`ANDROID_HOME`、`JAVA_HOME`、`CARGO_HOME`、`RUSTUP_HOME` 等）。

```bash
flutter pub get
flutter analyze --no-pub lib test
flutter test --no-pub
flutter build apk --debug
# 精简 Release（仅 arm64，R8/资源压缩 + Dart 混淆，符号表另存）
flutter build apk --release --target-platform android-arm64 --obfuscate --split-debug-info=build/symbols
```

说明：

- `flutter analyze` 全库（含 `rust_builder/cargokit/build_tool`）会命中上游 fork 自带的构建脚本问题；只分析 `lib test` 可直接得到干净结果。
- 涉及 Miuix 文本输入/浮层的 Widget 测试使用 `test/helpers/miuix_test_host.dart` 的 `miuixTestApp` / `miuixTestAppBuilder`，以复刻 `main.dart` 中 Miuix 输入框所需的 legacy Material 祖先。
- 本机使用 Rust 交叉编译工具链构建 Android 原生库；Cargo 缓存与 Gradle 缓存均在非 C 盘 NTFS 卷。`cargokit` 针对 AGP 9 `compileSdk 37.0` 的解析问题（`plugin.gradle`）以及 Windows 批处理吞掉失败退出码的问题（`run_build_tool.cmd`）已修复。
- Windows 主机若没有 MSVC，`nativeapi` 的 host native-assets hook 会让 `flutter test` 在构建前失败；可临时在 `pubspec.yaml` 添加 `hooks.user_defines.cnativeapi.skip_platforms: [windows]` 后再跑测试（不要提交该临时配置）。Android 构建不受影响。
- Debug 包保留全部 ABI（arm64-v8a / armeabi-v7a / x86_64）；Release 包只打包 arm64-v8a，`androidComponents` 会剔除插件残留的其他 ABI 库，避免 APK 宣称不支持的 ABI。`--split-debug-info` 生成的符号表不随 APK 发布，需与构建产物一起归档用于还原崩溃堆栈。

## 验证结果

- `flutter analyze --no-pub lib test`：**0 error / 0 warning**（仅 13 个既有 info：12 个 `network/models.dart` 字段命名、1 个测试脚本 `print`）。
- `flutter test --no-pub`：**132 passed / 0 failed**（在主机测试临时跳过 `cnativeapi` Windows hook 后运行；测试结束后已移除该临时配置）。
- 最终 Debug APK（保留）：`YuzurihaComics-miuix-debug.apk`，124,444,140 bytes，SHA-256 `27ce8ccac39aa78ac7d6fc3e0d75f9c42e22d46890f8b1b45239e4939134529d`（构建产物同步到 `E:\haka-work\artifacts`）。`aapt2 dump badging` 确认 `package='com.yuzuriha.inori.comics'`、`versionCode='3'`、`versionName='1.2.21'`、`application-label:'Yuzuriha  Comics'`（双空格）、`minSdkVersion:'28'`、`targetSdkVersion:'37'`、`compileSdkVersion:'37'`；APK 内包含 arm64-v8a / armeabi-v7a / x86_64 三个 ABI 的 `librust_lib_haka_comic.so`，`apksigner verify` 通过（debug 签名），图标入口为 `res/mipmap-anydpi-v26/ic_launcher.xml`。
- 实机走查（OPPO PLG110，1272×2772，Android 17）：安装并逐页查看首页/搜索/我的/设置首页及滚动、排行榜、主题模式/图片质量等锚定下拉菜单的浅/深色表现与选择、登录页；验证玻璃顶栏滚动后的磨砂模糊与玻璃操作按钮、三段式底栏、字体字重与主题色、切换 tab 后滚动位置/顶栏折叠保持。查看期间 logcat 无 Flutter 异常或布局溢出。离线预览用了本地预览登录态，因此账号数据相关卡片显示加载/错误占位；详情、阅读器、下载等需登录数据的页面由 132 项测试覆盖。
- 关于页与版本实机验证（见 [about.png](screenshots/miuix-v2/about.png)）：标题、简介为 `Yuzuriha  Comics`，版本行显示 `Version 1.2.21`；设置页标题下显示 `v1.2.21`；GitHub 入口指向 `sakurakingfifth-debug/Yuzuriha_Comics`；联网点击「检查更新」成功读取本项目 `main` 分支版本清单并提示「当前已是最新版本」。
- 精简 Release APK：`YuzurihaComics-1.2.21-arm64-release.apk`，**15,881,445 bytes（约 15.15 MB）**，SHA-256 `4ba94fd8f689e0f890f408e4320d687ed7e2a52516b73af54294e9cac1561bfe`，相比 Debug 包（124,444,140 bytes）减少约 **87.2%**。`aapt2` 确认 `versionCode='3'`、`versionName='1.2.21'`、`native-code: 'arm64-v8a'`、`minSdk 28 / targetSdk 37`；`apksigner` 确认为 debug 证书的 v2 签名（与 Debug 包同一证书，可相互覆盖安装）；APK 内无 `kernel_blob.bin`（AOT `libapp.so` 替代），`classes.dex` 约 0.66 MB，已开启 R8 minify + `shrinkResources`，Rust 库为 release 构建（约 3.3 MB 未压缩）。混淆符号表：`artifacts/symbols/1.2.21-arm64-final/app.android-arm64.symbols`（4,776,432 bytes）。
- Release 实机回归（OPPO PLG110）：安装精简 Release 包后验证首页、设置、主题模式锚定下拉（System/Light/Dark）、切换 Light 后杀进程重启仍保持、关于页版本与联网检查更新；logcat 无 Flutter 异常、`ClassNotFoundException`/`NoSuchMethodError`。随后 `pm clear` 清除预览数据，设备恢复联网并停在干净登录页。Release 包当前复用 Debug 签名证书，正式发布前应配置 `android/key.properties` 使用独立发布密钥；Debug 包 `YuzurihaComics-miuix-debug.apk` 已保留。
- 视觉对照：示例 APK 与新版设置页的对照图见 [compare-settings.png](screenshots/miuix-v2/compare-settings.png)；示例原图来自设备实采（`E:\haka-work\device\sample`）。

## 许可与致谢

- UI 组件：[flutter_miuix](https://github.com/ChuxinNeko/flutter_miuix)（Apache-2.0，miuix 的 Flutter 移植）。
- 设计语言：[compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）。
- 原项目：[raoxwup/haka_comic](https://github.com/raoxwup/haka_comic)。

本 fork 与原项目、miuix 上游及小米公司无从属或背书关系；`HyperOS`、`MIUI` 等商标归其权利人所有。
