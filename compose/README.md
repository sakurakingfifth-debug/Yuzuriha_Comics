# Yuzuriha  Comics · Android Compose 原生版（开发中）

本目录是沿用 **Android 原生 Kotlin + Jetpack Compose + 官方 `top.yukonga.miuix.kmp`（Miuix 0.9.5-beta02）** 重写的新客户端。它与仓库根目录的 Flutter 版并行开发：Flutter 版继续作为 1.2.21 的可回退基线，原生版在功能对等前使用独立包名 `com.yuzuriha.inori.comics.compose`、图标标签 `Yuzuriha  Comics Dev`，可同时安装。

## 当前状态（认证、设置与目录接入）

已实现并实机验证：

- **工程与主题**：AGP 9.3.1 内置 Kotlin + 固定 KGP 2.4.21；`compileSdk 37.2`（Miuix AAR 硬性要求）、`minSdk 28`、`targetSdk 37`；官方 miuix 的 `ui / preference / icons / glass-icons / glass / blur / nav / material` 模块。`miuix-blur` AAR 声明 minSdk 33，这里按官方示例的做法在 Manifest 中 `tools:overrideLibrary="top.yukonga.miuix.kmp.blur"`，并在运行时用 `isRuntimeShaderSupported()` 判断；Android 13+ 使用真实模糊背景，低版本自动回退不透明菜单。
- **主题配色**：使用 Compose 版 `MiuixTheme(colors = ...)` 与 `lightColorScheme()/darkColorScheme()`；System/Light/Dark 与 System/Red/Pink/Green/Blue/Yellow/Orange/Purple 8 套强调色，色板算法与 Flutter 版 `hakaMiuixTheme` 一致；状态栏/导航栏图标深浅随主题更新。
- **登录/注册页**：miuix 大标题 `TopAppBar`、Logo、账号/密码 `TextField`、主按钮、Snackbar 错误提示；注册页包含昵称、用户名、密码、确认密码、性别（男/女/机器人）与同 Flutter 版一致的校验文案；支持「一键注册」（随机 base36 凭据、失败指数退避重试最多 6 次、成功弹窗展示用户名/密码并支持复制或直接带凭据返回登录页）。
- **登录协议**：移植 Flutter 版的 HMAC-SHA256 请求签名（14 个头、固定 nonce、Unix 秒时间戳、`go2778` 默认线路），`POST auth/sign-in` 成功后把 `email`、`password`、`token` 写入同名 DataStore 文件 `FlutterSharedPreferences`（键名与 Flutter 版一致，便于将来切换正式包名时承接数据）；`token` 非空即进入主界面。GET 请求按最终编码后的 path+query 签名；需登录接口返回 HTTP 401 时通过 `unauthorizedEvents` 统一清除 token 并回到登录页。
- **线路切换**：登录页右上角「更多」弹窗与设置页「哔咔」分组均可选择 7 条 API 线路（官方直连、分流 2–6、分流 1 备选），写回 Flutter 兼容的 `api` 键；登录请求实时读取当前线路。
- **主框架**：miuix 大标题顶栏 + `NavigationBar` 三 tab（漫画/搜索/我的）；首页为搜索入口 + 快捷入口 + 真实分类网格；我的页展示登录邮箱并提供设置入口；搜索 tab 仍为占位，等待下一阶段接入。
- **漫画目录（进行中）**：接入 `GET categories`（过滤 `isWeb`）、`GET comics`（分类/分页/排序）与 `GET comics/leaderboard`（日榜/周榜/月榜），使用 Coil 3 加载封面图；首页分类网格带加载/失败/重试状态，点击分类进入漫画列表；「最近更新」进入全部漫画列表，支持新到旧/旧到新/最多喜欢/最多观看排序与分页「加载更多」；「排行榜」页面可切换日/周/月榜并展示带名次的漫画卡片。漫画详情跳转仍为占位提示。
- **搜索**：搜索 tab 提供搜索框、排序筛选弹窗（排序按钮在非默认排序时高亮）、`GET keywords` 热门搜索词（加载/失败重试）；搜索历史保存在 DataStore 的 `search_history` 键（与 Flutter 版相同的 `VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGxpc3Qu!`+JSON 数组编码，最多 20 条、去重置顶、可确认清除）。提交后进入搜索结果页，调用 `POST comics/advanced-search?page=N`，支持排序切换、分页「加载更多」、加载/失败重试/空结果状态。分类筛选暂未接入。
- **漫画详情（进行中）**：`GET comics/{id}` 获取详情、`GET comics/{id}/eps` 分页拉取全部章节、`GET comics/{id}/comments` 分页获取评论；详情页展示封面、标题、作者/汉化组、状态/话数/页数/浏览量、分类标签、简介、「开始阅读」按钮、章节列表与评论列表（支持加载更多评论、各区域独立加载/失败重试）。漫画列表、排行榜、搜索结果中的卡片均已接入详情跳转并按来源返回；「开始阅读」/章节点击已接入阅读器，并按已保存的章节/页码恢复进度。
- **阅读器（进行中）**：`GET comics/{id}/order/{order}/pages` 分页拉取章节全部图片，使用 Coil 加载；支持 5 种翻页模式（连续从上到下、单页从左到右/右到左、双页从左到右/右到左），底部栏可切换上一话/下一话并显示页码与模式；右上角可切换翻页模式与打开章节列表；阅读进度写入 DataStore `read_progress`（按漫画 ID 保存标题/章节 order/页码/更新时间），设置页新增「阅读 → 翻页模式」并与 `readMode` 键保持 Flutter 兼容。进入阅读器时临时将系统栏图标设为浅色，退出恢复。
- **设置与关于**：主题模式/主题颜色/线路/翻页模式使用 miuix `GlassDropdownPreference` + `rememberLayerBackdrop` 玻璃下拉（弹层背景会采样并模糊当前页面内容，与官方示例一致；选择即时生效并持久化）；排行榜筛选也使用玻璃下拉。关于页显示版本 `1.2.21`、项目简介、自有仓库 GitHub 链接、`SwitchPreference`「启动时检查更新」与手动检查更新（jsDelivr → GitHub raw，版本比较忽略 `+build`；离线/失败提示「获取版本信息失败」，最新提示「当前已是最新版本」）。启动时若开启开关且远端版本更新，会弹出 miuix `WindowDialog` 提供取消/前往 Releases。
- **我的与阅读历史（Flutter 兼容数据库）**：`GET users/profile` 展示头像、昵称、头衔/签名/等级（离线或失败时回退显示登录邮箱并可刷新重试）。阅读历史与进度直接读写 Flutter 版使用的 `files/history.db`（schema v3：`history` 表 + `idx_history_updated_at_cid` 索引）与 `files/read_record.db`（schema v1：`read_record` 表，保存 `chapter_id/chapter_title/page_no`）：详情成功加载时 upsert 浏览历史（`updated_at` 刷新），阅读器防抖/退出时保存阅读记录，详情「开始阅读」/章节点击按记录恢复章节与页码（支持旧 `order:N` 迁移记录）。「我的」页展示最近 2 条「最近浏览」与「查看全部最近浏览」；独立「最近浏览」页按 `updated_at DESC, cid DESC` 分页（每页 20）、展示封面/标题/进度标签（如「第2话 相遇 · 第 5 页」/「尚未开始阅读」）与本地时间、支持单条删除与「清除最近浏览」确认；启动时自动把旧版 Compose `read_progress` 迁移到两个数据库并清除旧键。
- **在线收藏（进行中）**：详情页新增「收藏/已收藏」按钮，点击乐观更新并调用 `POST comics/{id}/favourite`，失败回滚并提示；「我的」页新增「收藏漫画」入口，收藏列表页调用 `GET users/favourite?page=N&s=dd|da`，支持「新到旧 / 旧到新」排序弹窗、分页加载更多、空态与失败重试，卡片可进入详情并按来源返回。
- **离线下载（进行中）**：详情页新增「下载」按钮进入章节选择页（`CheckboxPreference`，支持全选/取消全选、「下载全部/下载未下载」与「下载所选」，已加入下载的章节自动勾选并禁用）。下载任务保存在 `files/download_tasks.json`，图片保存在 `<应用外部专属目录>/downloads/<漫画名>/<order>_<章节名>/0001.jpg`（与 Flutter 版目录结构一致，沿用 FAT 文件名合法化与自然排序）。下载管理器支持暂停/继续/重试/删除、进度持久化，进程重启后未完成任务恢复为「已暂停」可续传（跳过已存在图片）。「我的」页新增「下载管理」入口，任务卡片展示状态与进度条，已完成任务可「离线阅读」；阅读器加载章节时优先读取本地已下载图片（通过 `file://` URI 由 Coil 加载），否则回退远程接口。
- **本地收藏夹（进行中）**：使用原生 `SQLiteOpenHelper` 读写与 Flutter 版兼容的 `files/local_favorites.db`（相同的 `local_folders` / `local_favorite_comics` / `local_folder_comic_refs` 表、索引、触发器与外键）。「我的」页新增「本地收藏夹」入口：页面提供文件夹筛选标签（全部 + 各收藏夹）、漫画列表、按文件夹移除漫画（无任何关联时触发器自动清理漫画记录），顶栏可新建收藏夹、打开收藏夹列表（重命名 / 删除 / 新建 / 调整顺序）；漫画详情页右上角新增文件夹图标，弹出「本地收藏夹」弹窗可勾选/取消勾选文件夹并内联新建文件夹。
- **WebDAV 备份与恢复（进行中）**：设置页新增「WebDAV 备份」入口（`ui/webdav/WebDavScreen.kt`），配置字段与 Flutter 键名一致（`webdavUrl`、`webdavUser`、`webdavPassword`）；支持「上传备份」「从备份恢复」（带覆盖确认弹窗）与「保存配置」，凭据输入框可切换显示/隐藏。上传时对各数据库执行 `VACUUM INTO` 一致性快照，打包为与 Flutter 通用的 `/HaKa Comic/backup.zip`（根目录四个文件：`images.db`、`history.db`、`read_record.db`、`local_favorites.db`），经 WebDAV `MKCOL` + `PUT`（OkHttp、Basic 认证、支持明文 HTTP，与 Flutter 的 `network_security_config` 一致）上传；恢复时下载并校验 SQLite 文件头、`PRAGMA quick_check` 与必需表结构，先全部校验通过再覆盖本机数据库，并关闭/重开各数据库连接；网络/认证/校验失败时保留原数据并展示错误信息。
  - **单元测试**：`PicaProtocolTest` 校验 POST/GET 签名测试向量及 SemVer 版本比较；`CatalogProtocolTest` 校验分类/漫画/排行 JSON 解析、宽松默认值、查询参数与图片线路重写；`SearchProtocolTest` 校验搜索响应解析（忽略字符串型 likesCount/totalLikes）与 Flutter 字符串列表编码；`DetailProtocolTest` 校验详情/章节/评论 JSON 解析与默认值；`ReaderProtocolTest` 校验章节图片 JSON/URL、ReadMode 名称兼容与阅读进度序列化；`ProfileProtocolTest` 校验个人资料解析与最小字段默认值；`FavoriteProtocolTest` 校验收藏列表、收藏/取消收藏动作响应与排序值；`DownloadUtilsTest` 校验文件名合法化、章节目录与图片文件命名、图片自然排序、章节去重合并与下载任务 JSON 序列化；`LocalFavoritesModelTest` 校验本地收藏漫画到列表模型的字段映射；`ReadingHistoryUtilsTest` 校验章节/页码恢复匹配（uid/id/旧 `order:N` 记录）、进度标签与 SQLite UTC 时间格式；`BackupArchiveTest` 校验 ZIP 根级条目、嵌套路径解压与忽略未知文件；`WebDavUtilsTest` 校验远程 URL 拼接（空格编码、子路径、目录末尾斜杠与非法地址）。

## 验证记录

- `gradlew :app:testDebugUnitTest :app:assembleDebug` 通过（Gradle 9.5.0，JDK 21，平台 `android-37.2`）。
- 实机 OPPO PLG110（Android 17，1272×2772）：安装 Debug APK 后验证登录页、主题切换（System→Dark 即时生效）、断网（飞行模式）凭本地 DataStore 会话直接进入主页，主页/设置/主题下拉/关于页均可离线打开；恢复联网后关于页检查更新提示「当前已是最新版本」；logcat 无 `FATAL EXCEPTION`。
- 实机注册页与启动更新：登录页「注册」进入原生注册页，四输入框、性别单选、注册按钮与一键注册入口均正常渲染；空表单点击注册提示「请填写完整信息」；关于页显示 `SwitchPreference`「启动时检查更新」（默认开启）与手动检查更新。启动时的自动检查在后台执行，当前远端与本地均为 1.2.21，因此不弹窗、不打扰。
- 登录接口：设备经 Clash 出口访问 `go2778` 及切换到官方直连 `picacomic` 时服务端均返回 HTTP 429 `too many requests`（App 已原样展示该消息，logcat 记录 `PicaApi : HTTP 429`）；同一签名请求从无代理主机直连返回 400 `invalid email or password`，签名测试向量与 Dart 实现一致。线路切换本身已实机验证生效，真实账号登录待用户凭据/可用出口验证。
- 401 统一登出：用预览 token 注入会话后启动，首页请求 `GET categories` 返回 HTTP 401（logcat 记录 `PicaApi : HTTP 401`），应用自动清除 token 并回到登录页，原邮箱保持回填；未出现崩溃。
- 目录页面离线验证：飞行模式下进入主页，分类区域显示「正在加载分类」（离线重试超时后切换失败卡片），可正常进入「排行榜」（日榜/周榜/月榜）与「最近更新」页面；请求失败后正确显示「排行榜加载失败 / 漫画加载失败」与「重新加载」按钮，漫画列表右上角排序弹窗可正常展开并显示当前选中项，返回键正常。真实分类/漫画/排行数据渲染与图片加载因缺少可用账号 token 尚未实机确认，协议解析由单元测试覆盖。
- 搜索离线验证：飞行模式 + 预览 token 进入搜索 tab，搜索框、筛选按钮与热门搜索加载/失败重试卡片显示正常；输入 `test` 并通过搜索图标提交后进入「正在搜索 test」结果页，返回后搜索历史出现 `test` 标签；清除历史确认弹窗可用，确认后历史标签与「搜索历史」分组消失。真实搜索结果/热门词数据渲染与图片加载同样待有效 token 验证。
- 详情模块验证：`gradlew :app:testDebugUnitTest :app:assembleDebug` 通过（新增详情/章节/评论解析单测）；安装最新 Debug 包后干净启动登录页正常、无崩溃。由于进入详情页需要真实漫画卡片 ID，而当前无有效账号 token，详情页/章节/评论的真实数据渲染尚未实机走查，协议解析由单元测试覆盖。
- 阅读器相关验证：设置页新增「阅读 → 翻页模式」显示正常，展开下拉可见 5 种模式（连续从上到下、单页从左到右/右到左、双页从左到右/右到左），选择「单页从左到右」后设置行更新（写回 DataStore `readMode`）。阅读器页面需要详情页的真实章节与图片数据，当前无有效 token，阅读器画面/翻页手势/进度恢复尚未实机走查，协议与模式/进度序列化由单测覆盖。
- 玻璃下拉实机验证（OPPO PLG110，Android 17）：设置页「主题颜色」改为 `GlassDropdownPreference` 后，弹出菜单背景可见被采样的页面内容模糊与半透明玻璃化效果，外观与官方示例的 Color Mode 下拉一致；选择 `Red` 后菜单收起、设置行更新为 Red，无崩溃；其余主题模式/线路/翻页模式与排行榜榜单下拉同样使用该玻璃组件。低版本设备（无 runtime shader 支持）由 `rememberMiuixBackdrop()` 返回 null 回退不透明菜单。
  - 「我的」页离线验证：预览会话进入「我的」tab，资料卡显示本地邮箱与「正在加载个人资料…」并带刷新按钮（离线请求失败后可重试），阅读历史显示空态卡片，设置入口与底部提示正常，无布局溢出。真实个人资料与历史列表渲染（有进度数据时）待有效 token / 实际阅读后验证。
  - 在线收藏离线验证：预览会话进入「我的」tab，新增「收藏漫画」入口渲染正常；进入收藏页显示标题、排序按钮与加载卡片，离线请求失败后正确显示「收藏加载失败 / connection closed / 重新加载」；排序弹窗正常显示「新到旧（已选）/旧到新」；返回键回到「我的」页。真实收藏列表数据、详情页收藏按钮切换与收藏成功提示仍待有效 token 验证，协议解析由 `FavoriteProtocolTest` 覆盖。
  - 离线下载与离线阅读实机验证（OPPO PLG110，Android 17，飞行模式）：向应用外部专属目录注入 2 话共 5 张测试 PNG（目录名与 Flutter 规则一致：`测试漫画/1_第1话/0001.png…`）及 `download_tasks.json`（已完成、已暂停 3/10、出错 2/8 三个任务）并加载预览会话。验证：「我的 → 下载管理」入口与 3 个任务卡片、状态文案、进度条、`离线阅读/继续/重试/删除` 按钮均正常；点击「离线阅读」进入阅读器，第 1 话显示 3 页本地图片（`1 / 3`）、上滑后页码更新为 `2 / 3` 且渲染第 2 页；点击「下一话」切换至第 2 话并加载其 2 张本地图片（`1 / 2`、「下一话」禁用）；返回键回到下载管理页。对已暂停任务点击「继续」先显示「下载中」与暂停按钮，离线失败后转为「下载出错」并保留 `3/10` 进度，持久化文件同步为 `error`；对出错任务「删除」弹出确认弹窗，确认后任务与记录移除（持久化剩 2 项）。强制停止并重启应用后任务恢复为 2 项且状态保持。真实联网下载链路的图片抓取与写入步骤（需有效 token 获取章节图片列表）尚未实机走查，由协议/工具单测与上述本地文件路径验证覆盖。
  - 本地收藏夹实机验证（OPPO PLG110，Android 17，飞行模式 + 注入 Flutter 结构 `local_favorites.db` 与预览会话）：测试库含 2 个文件夹（纯爱精选 / 科幻）、3 部漫画与 4 条关联。验证通过：「我的」页新增「本地收藏夹」入口；页面读取到 全部（3）/纯爱精选（2）/科幻（2）标签与 3 部漫画卡片（作者、分类、状态、话数、浏览量）；切换纯爱精选后显示 2 部；移除本地测试漫画A 后界面计数同步为 全部（2）/纯爱精选（1），数据库经 `cleanup_unused_comics` 触发器清理后仅剩 B、C 与 3 条关联；新建收藏夹（输入 `folder2` 确认）后数据库新增 `sort_order=2.0` 记录；收藏夹列表弹窗展示全部漫画与 3 个文件夹（编辑/删除图标）、新建收藏夹与调整收藏夹顺序；重命名 `folder2→folder3` 后 `updated_at` 由触发器更新；上移排序后 `sort_order` 变为 纯爱精选 0、folder3 1、科幻 2；删除 `folder3` 经确认弹窗后数据库移除该文件夹并保留其余数据。每次操作后拉取的数据库 `integrity_check=ok`、`foreign_key_check` 无违规、触发器与索引结构保持。详情页「本地收藏夹」勾选弹窗与真实联网场景下的收藏夹添加漫画流程尚未实机走查（详情页需要有效 token 加载漫画数据），由 SQLite 层复用同一组方法（已在页面操作中验证增删改查与触发器）与编译覆盖。
  - 阅读历史 Flutter 兼容实机验证（OPPO PLG110，Android 17，飞行模式 + 注入 Flutter 结构 `history.db` v3 / `read_record.db` v1 与含旧 `read_progress` 的预览会话）：种子数据含 3 条浏览记录（hist-1/2/3）与 2 条阅读记录（hist-1 第2话 相遇 page 4；hist-3 order:3 page 1）及旧版 `legacy-1`（chapterOrder 3 / page 1 / 指定时间戳）。启动后旧进度被迁移：`history` 新增 `legacy-1`（`updated_at=2026-12-29 02:00:00` 保留），`read_record` 新增 `legacy-1 / order:3 / page_no=1`，两份数据库完整性 ok、版本分别为 3 与 1、索引正确且无多余触发器；「我的」页「最近浏览」显示 旧版记录漫画（第 2 页 · 2026-12-29 10:00）与 历史漫画B（尚未开始阅读 · 2026-12-29 09:00），下方「查看全部最近浏览（4）」；列表页按 UTC→本地时间显示 4 条：旧版记录漫画（第 2 页）、历史漫画B（尚未开始阅读）、历史漫画A（第2话 相遇 · 第 5 页）、历史漫画C（第 2 页），顺序与 `updated_at DESC, cid DESC` 一致；单条删除 历史漫画B 后界面变 3 条且数据库仅移除该行；顶栏「清除最近浏览」确认弹窗确认后界面空态、`history` 0 行而 `read_record` 3 行保留。随后注入离线下载数据进入阅读器，翻到第 2 页（`2 / 3`）后 `read_record.db` 新增 `comic-offline-1 / ch-1 / 第1话 / page_no=1`，`history` 仍为空（未打开详情，与 Flutter 行为一致）。**未实机走查**：联网打开详情时 `touchHistory` 的 upsert 刷新与详情页按 `read_record` 恢复「继续阅读」章节/页码（需有效 token 加载漫画数据），由同一 SQLite 层方法、`ReadingHistoryUtilsTest` 与编译覆盖。截图：`E:\haka-work\device\final\compose-mine-history-db.png`、`compose-history-list.png`、`compose-history-after-delete.png`、`compose-history-clear-dialog.png`、`compose-history-after-clear.png`、`compose-reader-history-save.png`。
  - WebDAV 备份/恢复实机验证（OPPO PLG110，Android 17，飞行模式 + `adb reverse tcp:8765` 连接 PC 上的 Python WebDAV 测试服务器，Basic 认证 test/test，通过注入的预览会话预填 `http://127.0.0.1:8765/`；本机注入 `history.db`（3 条）、`read_record.db`（2 条）、`local_favorites.db`（2 文件夹/3 漫画/4 关联））：设置页显示「WebDAV 备份」入口，页面 URL/用户名预填、密码掩码、三个操作按钮与说明卡正常。点击「上传备份」后界面提示「备份已上传到 /HaKa Comic/backup.zip（4 个数据库）」，服务器日志记录 `MKCOL /HaKa%20Comic/ 201` 与 `PUT /HaKa%20Comic/backup.zip 201`；服务器侧 `backup.zip`（3,863 字节）根级条目为 `images.db`、`history.db`、`read_record.db`、`local_favorites.db`，解压后均为有效 SQLite（images v1 0 行、history v3 3 行、read_record v1 2 行、local_favorites v1 2 文件夹/3 漫画/4 关联，`integrity_check=ok`）。随后强停应用并删除本机 `history.db`/`read_record.db`/`local_favorites.db`，重启后「我的」页浏览历史为空（确认本地数据已清空），重新进入 WebDAV 页面（配置持久化，URL/用户名仍预填），点击「从备份恢复」→ 确认弹窗（标题/覆盖说明/取消/恢复）→ 确认后提示「恢复成功，已覆盖本机数据（4 个数据库）」；拉取本机四个数据库均为 v3/v1/v1/v1、行数 3/2/2 文件夹/0 且完整性 ok；返回「我的」页重新显示 历史漫画B / 历史漫画A 与「查看全部最近浏览（3）」，「本地收藏夹」恢复显示 全部（3）/纯爱精选（2）/科幻（2）与漫画卡片。最后停止 WebDAV 服务器再次上传，界面显示「无法连接 WebDAV…」错误提示且无成功文案、无崩溃。**未实机走查**：与 Flutter 客户端互通的真实远端 WebDAV 服务（自建测试服务器仅覆盖 MKCOL/PUT/GET/OPTIONS/PROPFIND/DELETE 与 Basic 认证）、表单手动编辑输入的保存流程；`WebDavClient` 仅实现 Basic 认证（未实现 Digest）。截图：`E:\haka-work\device\final\compose-settings-webdav-entry.png`、`compose-webdav-screen.png`、`compose-webdav-upload-success.png`、`compose-webdav-restore-confirm.png`、`compose-webdav-restore-success.png`、`compose-webdav-local-wiped.png`、`compose-webdav-restored-mine.png`、`compose-webdav-restored-localfav.png`、`compose-webdav-upload-error.png`。
- 调试阶段截图在 `E:\haka-work\device\final\`（`compose-login.png`、`compose-offline-home.png`、`compose-offline-settings2.png`、`compose-offline-dropdown2.png`、`compose-offline-about.png`、`compose-online-about-check.png` 等）。

## 构建

```powershell
. E:\haka-work\flutter-env.ps1
Set-Location E:\haka-work\project\compose
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
# 产物：app\build\outputs\apk\debug\app-debug.apk
```

环境要点：

- 必须安装 Android SDK Platform **37.2**（`sdkmanager "platforms;android-37.2"`）；普通 37.0 会被 Miuix AAR 的 `minCompileMinorSdk=2` 拒绝。
- AGP 9 默认启用内置 Kotlin，**不要**再应用 `org.jetbrains.kotlin.android`；根 `build.gradle.kts` 的 `buildscript` classpath 显式固定 `org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21` 以匹配 Miuix 制品。
- Miuix 制品直接来自 Maven Central（`google()` + `mavenCentral()`），不需要 `org.jetbrains.compose` 插件或 Compose BOM。
- 构建/安装后可用 `adb shell run-as com.yuzuriha.inori.comics.compose` 注入调试 DataStore；Release 版不可调试，数据迁移只能通过正式包名或备份流程。

## 后续路线

1. **核心补全**：代理设置、随机本子、留言板、搜索与筛选、真实账号登录成功验证。
2. **漫画目录后续**：真实数据渲染实机确认、搜索分类筛选、随机本子/留言板、详情跳转。
3. **详情与阅读**：详情页与阅读器实机验收（真实 token）、评论发送/点赞/子评论、图片预加载与下载、阅读历史列表。
4. **本地能力**：下载存储路径/导入导出、通知与生物识别锁、评论互动与其它设置项。
5. **对等发布**：R8 精简 Release、版本迭代 0.0.01 规则、正式包名/签名与旧数据迁移、功能对等后替换 Flutter 版。
