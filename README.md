# Yuzuriha  Comics · Miuix Edition

基于 [raoxwup/haka_comic](https://github.com/raoxwup/haka_comic) 的第三方哔咔漫画客户端 fork（仓库/远程名仍为 `haka_comic_miuix`）。项目保留 Flutter 跨平台架构与全部业务功能，界面层已从 Material 3 Expressive（`material_ui`）整体迁移为 **Miuix / HyperOS 风格**，并完成 **Yuzuriha  Comics** 品牌化。

> 本仓库的 UI 实现基于 [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) 的 Flutter 移植版 [`flutter_miuix`](https://pub.dev/packages/flutter_miuix) 1.4.0。原版 miuix 是 Compose Multiplatform 组件库，无法被 Flutter 直接依赖，因此这里使用其社区 Flutter 移植，并按上游 token/交互对齐了主题与组件外观。

## 界面预览

| 设置 · 浅色 | 设置 · 深色 | 登录 |
| --- | --- | --- |
| ![设置浅色](screenshots/miuix/settings-light.png) | ![设置深色](screenshots/miuix/settings-dark.png) | ![登录](screenshots/miuix/login-light.png) |

截图由真实的 `Settings` / `Login` 页面在 Flutter Widget 渲染测试中生成（412×915 逻辑像素、2x 像素密度；测试运行时使用 Noto Sans SC 与 Material Icons 字体）。

## Android 应用信息

| 项目 | 值 |
| --- | --- |
| 应用名称 | `Yuzuriha  Comics`（按要求保留 `Yuzuriha` 与 `Comics` 之间的两个空格） |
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

## 迁移内容

- **主题与配色**：`HakaMiuixThemeHost` 接入 `MiuixThemeController`，支持系统壁纸 Monet 取色与原有 8 种主题色；`hakaHyperOsColors` 将表面/卡片/次级控件恢复为 Miuix 上游的中性灰白层次，并让选中态、标签、图标徽章使用当前强调色。浅色/深色模式与系统跟随均保留。
- **页面骨架**：所有页面由 `MiuixScaffold` + `MiuixTopAppBar` / `MiuixSmallTopAppBar` 构建；移动端底栏与桌面端侧栏分别使用 `MiuixNavigationBar` / `MiuixNavigationRail`。
- **全部业务页面**：首页/分类/我的、漫画列表与筛选、搜索、排行、随机、漫画详情、章节与下载器、评论/子评论、阅读器与阅读设置、设置及全部子页、下载管理、本地收藏夹、历史、个人资料/评论/编辑器、登录/注册、通知、关于等。
- **输入与选择**：`MiuixTextField`、`MiuixSwitch(Preference)`、`MiuixCheckbox(Preference)`、`MiuixRadioButtonPreference`、`MiuixSlider(Preference)`、`MiuixTabRow`、`MiuixBasicComponent`、`MiuixArrowPreference` 等。
- **反馈与浮层**：`MiuixButton` / `MiuixTextButton` / `MiuixIconButton`、`MiuixFloatingActionButton`、`MiuixCircularProgressIndicator`、`MiuixLinearProgressIndicator`、Miuix 风格 Toast、`showMiuixDialog` / `showMiuixBottomSheet` / `showMiuixActionSheet` / `showMiuixContextMenu` 等统一辅助 API（见 `lib/widgets/miuix_dialogs.dart`）。
- **卡片、列表与标签**：`MiuixCard`、`MiuixSurface`、`MiuixPressable` 按压反馈、圆角标签 `Tag`、设置分组 `Block`、`MenuListTile` 等。
- **桌面右键菜单**：原先基于 `flutter_context_menu` 的右键菜单（历史记录、本地收藏夹、下载列表）已替换为鼠标位置锚定的 Miuix 右键菜单，不再依赖该第三方菜单库。
- **阅读器**：顶栏/底栏、章节抽屉、阅读设置、阅读模式选择、菜单锁、下一页按钮、页码浮层、加载/重试界面均改为 Miuix，同时保留原有手势、翻页/滚动模式、进度持久化与菜单锁定逻辑。

### 有意保留的基础设施

以下内容不参与视觉绘制，或为 Flutter/Miuix 内部运行所需，因此保留：

- `MaterialApp.router`、`ThemeData`、`ColorScheme`：作为路由、Overlay、`MediaQuery` 与颜色桥接的基础设施；实际颜色由 `HakaMiuixThemeHost` 统一映射为 Miuix token。
- `Icons` / `IconData` / `Icon`：Miuix 组件库与页面继续使用 Material Icons 字体图标；图标的配色与排版由 Miuix 控制。
- `Material(type: transparency)` 与 `MaterialUiCompatibilityBridge`：`flutter_miuix` 1.4.0 的 `MiuixTextField` 内部使用 Flutter SDK 旧版 `TextField`，需要一个透明的 legacy `Material` 与 `MaterialLocalizations` 祖先；`main.dart` 在 Navigator 之上提供该祖先，不绘制任何 Material 表面。
- 文本选择 `SelectionArea`、少量桌面路由转场等非 Material 视觉组件。

## 主要目录

```
lib/
  ui/haka_miuix_theme.dart          # Miuix 主题宿主、Monet/主题色与 HyperOS 色彩归一
  widgets/miuix_dialogs.dart        # 对话框/底部弹层/操作表/右键菜单统一 API
  widgets/toast.dart                # Miuix 浮层 Toast
  widgets/button.dart               # 兼容旧调用点的 Miuix 加载按钮
  views/settings/widgets/           # Miuix 分组 Block、设置菜单行
  views/settings/settings_page_scaffold.dart
  views/reader/widgets/chapter_drawer.dart
  views/reader/widgets/reader_tooltip.dart
  ...其余业务页面与逻辑保持不变
test/helpers/miuix_test_host.dart   # 测试用 legacy Material + Miuix 桥
```

## 开发与验证

环境要求：Flutter `3.50.1`、Dart `3.14.0`、JDK 21，以及与仓库配置一致的 Android SDK/NDK。项目位于非 C 盘路径；如需重定向 Flutter/pub/Gradle/Cargo 缓存，请在命令行设置 `PUB_CACHE`、`GRADLE_USER_HOME`、`ANDROID_HOME`、`JAVA_HOME`、`CARGO_HOME`、`RUSTUP_HOME` 等环境变量。

```bash
flutter pub get
flutter analyze --no-pub lib test
flutter test --no-pub
flutter build apk --debug
```

说明：

- `flutter analyze` 全库（含 `rust_builder/cargokit/build_tool`）会命中上游 fork 自带的 cargokit 构建脚本问题；只分析 `lib test` 可直接得到干净结果。
- 涉及 Miuix 文本输入/浮层的 Widget 测试使用 `test/helpers/miuix_test_host.dart` 的 `miuixTestApp` / `miuixTestAppBuilder`，以复刻 `main.dart` 中 Miuix 输入框所需的 legacy Material 祖先。
- 本机使用 Rust 交叉编译工具链构建 Android 原生库；Cargo 缓存可放在任意非 C 盘的 NTFS 卷，项目内 Cargo target 与 Gradle 缓存均在非 C 盘。`cargokit` 针对 AGP 9 的 `compileSdk "37.0"` 解析问题（`plugin.gradle`）以及 Windows 批处理吞掉失败退出码的问题（`run_build_tool.cmd`）已修复。
- Windows 主机若没有 MSVC 构建工具，`nativeapi` 的 host native-assets hook 会让 `flutter test` 在构建测试前失败；可临时在 `pubspec.yaml` 添加 `hooks.user_defines.cnativeapi.skip_platforms: [windows]` 后再跑测试（不要提交该临时配置）。Android 构建不受影响。

## 验证结果

- `flutter analyze --no-pub lib test`：0 error / 0 warning（仅 13 个既有 info：12 个 `network/models.dart` 字段命名、1 个测试脚本 `print`）。
- `flutter test --no-pub`：**131 passed / 0 failed**（含新增的 `test/widgets/miuix_context_menu_test.dart`；Windows 主机使用上述临时 host-test override 完成后已移除）。
- 最终 Debug APK：`YuzurihaComics-miuix-debug.apk`，125,441,742 bytes，SHA-256 `FEA0B769E790653C8BA6C999FA2E3CA3DA5D514F9C32C93F18C6F23A1B1A7596`（位于构建工作区 `E:\haka-work\artifacts`）。`aapt2 dump badging` 确认：`package='com.yuzuriha.inori.comics'`、`application-label:'Yuzuriha  Comics'`（双空格）、`minSdkVersion:'28'`、`targetSdkVersion:'37'`、`compileSdkVersion='37'`；APK 内包含 arm64-v8a / armeabi-v7a / x86_64 三个 ABI 的 `librust_lib_haka_comic.so`，`apksigner verify` 通过（debug 签名），图标入口为 `res/mipmap-anydpi-v26/ic_launcher.xml`。
- 视觉检查：真实 `Settings` 页面浅色/深色与 `Login` 页面由 Widget 渲染测试生成截图（见上）；图标预览见「Android 应用信息」。

## 许可与致谢

- UI 组件：[flutter_miuix](https://github.com/ChuxinNeko/flutter_miuix)（Apache-2.0，miuix 的 Flutter 移植）。
- 设计语言：[compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）。
- 原项目：[raoxwup/haka_comic](https://github.com/raoxwup/haka_comic)。

本 fork 与原项目、miuix 上游及小米公司无从属或背书关系；`HyperOS`、`MIUI` 等商标归其权利人所有。
