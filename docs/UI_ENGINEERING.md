# Echo Music 界面与工程化工作文档（C）

> 适用项目：android-echo-music（本地文件夹扫描 + 网络推荐曲库）
> 角色：成员 C（界面与工程化）
> 负责范围：`app/src/main/java/com/example/android_echo_music/ui/**`、`MainActivity.kt`、`AppContainer.kt` 接线、`res/**`、`AndroidManifest.xml`、Gradle 构建与 Release 打包
> 依据：`DEVELOPMENT.md` v0.2、`PROJECT_STRUCTURE.md` v2.0、`ADR 0001`
> 更新：2026-12-02（`feature/w4-ui`，基于 `origin/main` `6153a77` 合并 SAF / Jamendo 后叠加 C 的 W4 收尾）
> 对等文档：A 的 [`PLAYBACK_ENV.md`](PLAYBACK_ENV.md)、B 的 [`DATA_LAYER.md`](DATA_LAYER.md)

---

## 1. 文档定位

团队级需求、里程碑与协作规范以 [`DEVELOPMENT.md`](DEVELOPMENT.md) 为准；本文只回答 C 的三件事：

1. 我负责哪些页面和文件；
2. W3/W4 具体做什么、按什么顺序做；
3. 与 A/B 的接口边界、验收标准和提交方式。

## 2. 职责边界

**负责**：

- `ui/**` 全部页面、ViewModel、Adapter、导航参数
- `MainActivity`、`AppContainer` 的接线（不实现 A/B 内部逻辑）
- `res/layout`、`res/values*`、`res/navigation`、`res/drawable`、主题与深色资源
- `AndroidManifest.xml`（权限、Activity/Service 声明）、`network_security_config`
- `build.gradle.kts`、`settings.gradle.kts`、`gradle/libs.versions.toml`、Release 打包
- README、DEVELOPMENT 中与 UI/构建相关的更新

**不负责**：

- `data/**`（B）：SAF 扫描、Room、Retrofit、Repository 实现
- `playback/**`（A）：Media3、MediaSession、队列与播放模式内部实现
- 公共契约（`Playable`、`PlayerController`、`MusicRepository`）的单方面修改

**约定**：

- 公共契约改动先提 ADR/PR，A/B/C 确认后再改 UI。
- `strings.xml`、`nav_main.xml`、`build.gradle.kts`、`libs.versions.toml` 由 C 单人修改，改动前在群里说一声。
- UI 层不出现 `DocumentsContract`、`Room`、`Retrofit`、`ExoPlayer` 类型，只依赖 Repository/PlayerController 接口和 `data/model`。

## 3. 当前进度（2026-12-02）

| 模块 | 现状 | 位置 | 下一步 |
|---|---|---|---|
| 工程底座 | 完成：Gradle KTS、Version Catalog、ViewBinding、单 Activity + Navigation | 根目录 / `MainActivity.kt` | 维持 |
| 首页 | 完成（C W3）：网络推荐曲库、首屏四态、滚动分页、加载更多失败重试、刷新；已接 Jamendo | `ui/home/HomeFragment.kt`、`HomeViewModel.kt` | 需在 `local.properties` 配 `JAMENDO_CLIENT_ID` |
| 媒体库 | 完成（C W3）：SAF 选择文件夹、授权持久化、扫描、空态、刷新 | `ui/library/SongListFragment.kt`、`SongListViewModel.kt` | 设置页补已授权文件夹管理列表 |
| 播放页 | 完成（C W3）：唱片旋转、进度拖动、上下首、模式切换、缓冲提示 | `ui/player/PlayerFragment.kt` | 失败重试待 A 的 `PlaybackState` 扩展 |
| 歌单 | 完成（W2）：列表、详情、新建/改名/删除、加入/移出 | `ui/playlist/**` | 已适配 `mediaId + source`；收藏/历史 UI 待接 |
| 搜索 | 完成（C W3/W4）：本地实时过滤 + 空态插图；入口改到首页 / 本地音乐顶部搜索条，底部导航不再保留「搜索」标签（W4 后迭代） | `ui/search/SearchFragment.kt`、`ui/common/SearchEntryView.kt` | 网络结果合并待 B |
| 全局正在播放条 | 完成（W4 后迭代）：底部导航空上方常驻迷你播放条，封面 / 歌名 / 进度 / 播放暂停，点击进播放页，播放页隐藏 | `MainActivity.kt`、`res/layout/activity_main.xml` | 队列入口待排期 |
| 设置 | 完成（C W3/W4）：主题、动态取色、默认播放模式、版本号 | `ui/settings/SettingsFragment.kt`、`SettingsViewModel.kt` | 文件夹管理列表待补 |
| 主题 | 完成（C W3/W4）：跟随系统 / 浅色 / 深色；品牌色板 + `values-night`；Android 12+ 动态取色 | `res/values/themes.xml`、`values-night/`、`ui/theme/ThemeController.kt` | 维持 |
| 空/错误状态 | 完成（C W4）：`EmptyStateView` 统一插图 + 标题 + 说明 + 重试 | `ui/common/EmptyStateView.kt` | 维持 |
| 歌词 | 未开始 | — | 待排期 |
| 桌面小组件 | 未开始 | — | 待排期（P2） |
| Release | 完成（C W4）：R8 + 资源优化 + 本地签名，APK 3.13 MB | `app/build.gradle.kts`、`docs/RELEASE.md` | 答辩前按 RELEASE.md 重新打包 |
| 构建验证 | `assembleDebug` / `assembleRelease` / `testDebugUnitTest`（20 个）/ `lintDebug`（0 error，3 warning）通过 | — | 每次提交重跑 |

> 说明：`feature/w4-ui` 从 `origin/main` 拉出，已包含 B 的 SAF / Jamendo 与 A 的播放契约；
> C 的 W3/W4 页面直接消费真实 Repository，不再有 Fake 数据源接线。
> 首页需要本机 `local.properties` 里的 `JAMENDO_CLIENT_ID`，未配置会进入错误态 + 重试。

## 4. 目标页面与文件落位

```text
ui/
├── home/
│   ├── HomeFragment.kt          首页：网络推荐曲库（W3）
│   └── HomeViewModel.kt         ＋ 分页、加载/空/错误状态
├── library/
│   ├── SongListFragment.kt      媒体库：本地歌曲 + 授权引导
│   ├── SongListViewModel.kt     扫描进度、歌曲流
│   └── SongAdapter.kt           数据项改为 Playable
├── player/
│   ├── PlayerFragment.kt        播放页：本地/网络统一
│   ├── PlayerViewModel.kt
│   └── lyrics/                  ＋ LrcParser、LyricView（待排期）
├── playlist/                    列表 / 详情 / 加入歌单（适配 mediaId）
├── search/                      本地搜索 → 合并网络搜索
├── settings/
│   ├── SettingsFragment.kt      主题、默认模式、版本号
│   └── SettingsViewModel.kt     偏好持久化（文件夹列表待补）
├── theme/
│   └── ThemeController.kt       跟随系统 / 浅色 / 深色（动态取色 W4）
└── common/
    ├── ViewExt.kt
    ├── EmptyStateView.kt        ＋ 统一空/错误/重试组件
    └── SearchEntryView.kt       ＋ 首页 / 本地音乐顶部搜索入口
```

新增文件遵循 [`PROJECT_STRUCTURE.md`](PROJECT_STRUCTURE.md) §6 的决策表；页面级 ViewModel 放在对应 `ui/<域>/` 下。

## 5. 任务清单

### 5.1 W3（本周必须完成）

| 编号 | 任务 | 对应需求 | 状态 |
|---|---|---|---|
| C-W3-1 | 首页网络推荐曲库（列表/分页/刷新） | F23、F24 | 完成，已接 Jamendo |
| C-W3-2 | 授权文件夹入口与引导 | F01、F03 | 完成：媒体库接入 SAF 选择 / 持久化 / 扫描 |
| C-W3-3 | 加载/空/错误/重试状态统一 | F16 | 完成：EmptyStateView 覆盖五个页面 |
| C-W3-4 | 设置页补齐 | F22 | 主题 / 动态取色 / 默认模式 / 版本完成；文件夹管理列表待补 |

#### W3 落地记录（C 侧）

- 首页 `HomeViewModel` 采用 `PagingState` 去重：首屏失败整页错误 + 重试；翻页失败保留列表并在底部提示「加载更多失败，点击重试」。
- 设置页支持主题与默认播放模式切换，写入 `AppPreferences` 并立即生效；版本号读取 `BuildConfig`。
- 播放页增加缓冲进度圈，直接消费 A 已提供的 `PlaybackState.isBuffering`，不修改播放契约。
- 通知权限改用 ActivityResult API，在首次点歌前请求；拒绝不阻塞播放。
- 已授权文件夹入口在媒体库：`OpenDocumentTree` 选择器 → `FolderPermissionManager` 持久化 → `ScanFolderRepository` 记录 → 重新扫描；空态同时提供「选择音乐文件夹」按钮。
- 设置页的已授权文件夹管理列表、播放失败重试**没有实现**：前者待数据层补列表接口，后者待 A 的 `PlaybackState.playbackError` / `retry()`。

#### C-W3-1 首页网络推荐曲库

目标：首页从「假数据列表」改为「B 的网络数据源」，首屏加载、下拉刷新、滚动加载更多，点歌可播放网络音频。

步骤：

1. 新建 `HomeViewModel`，状态建议：

   ```kotlin
   sealed interface HomeUiState {
       data object Loading : HomeUiState
       data object Empty : HomeUiState
       data class Content(
           val songs: List<Playable>,
           val hasMore: Boolean,
           val loadingMore: Boolean
       ) : HomeUiState
       data class Error(val message: String) : HomeUiState
   }
   ```

2. 调用 `musicRepository.observeRemoteSongs()` 渲染列表，`refreshRemoteSongs(page, size)` 触发翻页/刷新；`hasMore` 由 B 的分页接口返回或按页大小推断，最终以 B 的实现为准。

3. 列表复用 `SongAdapter`，数据项从 `Song` 改为 `Playable`；封面仍用 Coil（`albumArtUri`）。

4. 点击播放：`playerController.play(playable, currentList)`；网络歌与本地歌共用播放页。

5. 长按：`AddToPlaylistSheet` 改为接收 `Playable`（`mediaId + source`），交给 B 的 `PlaylistRepository`。

6. 布局补 `ProgressBar`、错误视图、重试按钮；文案进 `strings.xml`。
7. 下拉刷新若使用 `SwipeRefreshLayout`，需在 `libs.versions.toml` 新增 `androidx.swiperefreshlayout` 依赖（由 C 统一加并锁版本）。

验收：首屏 loading → 列表；下拉刷新；滚动到底加载下一页；断网显示错误 + 重试；点击可播放；封面正常；空列表显示空态。

#### C-W3-2 授权文件夹入口与引导

目标：用户未授权时给出明确入口；授权后可看到扫描进度与本地歌曲；设置页可管理已授权文件夹。

步骤：

1. 媒体库空态改成引导卡片：说明「只扫描你选择的文件夹」，按钮「选择音乐文件夹」。
2. 用 `ActivityResultContracts.OpenDocumentTree` 发起系统选择器，把 `treeUri` 交给 B 的授权/扫描接口（方法名以 B 实现为准），不在 UI 里写 `DocumentsContract`。
3. 扫描中显示进度/状态；扫描完成刷新 `observeLocalSongs()`；失败显示错误 + 重试。
4. 设置页增加「已授权文件夹」列表：显示名称、最近扫描时间；支持移除授权（B 释放持久化权限）与重新扫描。
5. Android 13+ 首次播放前请求 `POST_NOTIFICATIONS`（与 A 的通知栏联调）。

验收：未授权 → 引导页；选择文件夹 → 扫描 → 列表；杀进程重启仍保留授权；移除授权后列表回到引导态；拒绝授权不崩溃。

#### C-W3-3 加载/空/错误/重试状态

目标：所有页面统一四态，不再只判断 `isEmpty`。

- 新建 `ui/common/EmptyStateView.kt`（图标 + 标题 + 说明 + 可选按钮）。
- 每个页面 ViewModel 暴露 `sealed` UI 状态，Fragment 只做渲染。
- 覆盖场景：网络失败、未授权文件夹、扫描失败、文件被删除、播放失败/缓冲、搜索无结果、歌单为空。
- 文案统一放 `strings.xml`，错误文案不直接展示异常堆栈。

验收：断网、空数据、权限拒绝三种场景均有明确提示和可操作按钮。

#### C-W3-4 设置页（F22）

目标：设置页从占位变为可用。

分组：

1. **播放**：默认播放模式（顺序/单曲/随机），启动时应用到 `PlayerController`。
2. **外观**：主题（跟随系统/浅色/深色），Android 12+ 动态取色。
3. **音乐文件夹**：已授权列表、添加、移除、重新扫描。
4. **关于**：版本号、开源许可（可选）。

实现：

- `SettingsViewModel` + `SharedPreferences` 保存主题/默认模式（不新增 DataStore 依赖，除非团队同意）。
- 主题切换用 `AppCompatDelegate.setDefaultNightMode`；动态取色用 Material 3 `DynamicColors`。
- 版本号继续读 `BuildConfig.VERSION_NAME`。

验收：切换主题立即生效且重启保留；默认模式下次启动生效；文件夹增删与媒体库联动；版本号正确。

### 5.2 W4（收尾，C 侧已完成）

- [x] 深色模式逐页检查（F15）：颜色走主题属性，不硬编码；`values-night/colors.xml` 补齐品牌色。
- [x] 图标/间距/字体统一；空态插图：新增 `EmptyStateView`，五个页面统一空态/错误态。
- [x] 动态取色（Android 12+）：设置页开关 + `DynamicColors` ThemeOverlay，低版本自动隐藏。
- [x] 启动图标重绘：自适应图标（音符 + 声波）+ API 24–25 全密度 PNG。
- [x] Release 打包：`keystore.properties`（不入库）、版本升 1.0.0、R8 + 资源优化、APK 3.13 MB、`apksigner` 校验通过。
- [x] 演示视频入口/文案检查：新增 [`DEMO_SCRIPT.md`](DEMO_SCRIPT.md)。

#### W4 落地记录（C 侧）

- 品牌色只覆盖 Material 3 的 primary / secondary / tertiary 三组，其余中性色沿用 DayNight 默认，避免整套色板抄错；浅色与深色只换 `colors.xml`，主题属性保持一致。
- 动态取色走 `DynamicColors.applyToActivityIfAvailable`，必须在 `MainActivity.onCreate` 的 `super` 之前调用；设置页切换后 `recreate()`，关闭即回到品牌色。
- 空态组件用 `merge` 布局 + 自定义属性（`emptyIcon` / `emptyTitle` / `emptySubtitle` / `emptyActionText`），图标底色用主色容器，深浅色与动态取色都无需改布局。
- 启动图标改为自适应图标（音符 + 两道声波）；旧版（API 24–25）PNG 用同一视觉稿生成，替换模板自带的机器人图标。
- Release 打开 `optimization.enable = true`（R8 + 资源优化），`src/main/keepRules/rules.keep` 保留枚举名、Fragment 类名和 `PlaybackService`；签名配置缺失时仍可打包但产物未签名。
- 真机验收（Xiaomi 14 / Android 16 / API 36）：Release APK 安装成功；浅色、深色、动态取色切换并重启保留；歌单创建写入 Room 正常；播放页与通知权限正常。截图见 [`screenshots/w4/`](screenshots/w4/)。

### 5.3 待排期（P1/P2）

| 任务 | 需求 | 说明 |
|---|---|---|
| 歌词页 | F14 | `LrcParser` + 播放页滚动高亮；需要 B 提供按 `mediaUri` 读取文本的能力或约定读取位置 |
| 收藏/最近播放 UI | F11、F13 | B 的 Repository 已具备收藏/历史能力，UI 未接；等 B 切到 `mediaId + source` 后做 |
| 桌面小组件 | F20（P2） | 4x1 RemoteViews，时间富余再做 |
| 专辑/艺术家/文件夹视图 | F17、F18（P2） | 数据聚合归 B，C 只做页面 |

## 6. 与 A/B 的接口清单（C 侧消费）

| 契约 | 提供方 | C 的用法 | 当前状态 |
|---|---|---|---|
| `Playable` / `MusicSource` / `LocalSong` / `RemoteSong` | B | 列表项、导航参数、Intent、Adapter | 已落地，`Song(Long id)` 已删除 |
| `MusicRepository.observeLocalSongs()` / `observeRemoteSongs()` / `refreshLocalSongs()` / `refreshRemoteSongs(page, size)` / `searchLocal(keyword)` | B | 首页、媒体库、搜索 ViewModel | 已落地，本地接 SAF、远程接 Jamendo |
| `ScanFolderRepository` + `FolderPermissionManager` | B | 选择器回调、媒体库授权与扫描 | 已落地 |
| `PlaylistRepository`（`mediaId + source`） | B | 歌单、收藏、历史 UI | 已落地 |
| `PlayerController.state: StateFlow<PlaybackState>`、`play(playable, queue)` | A | 播放页、点击播放 | 已落地；`playbackError` / `retry()` 待 A |
| `BuildConfig.JAMENDO_CLIENT_ID` | B（构建配置） | 不在 UI 直连，仅错误提示 | 已落地；`local.properties` 缺失时首页进入错误态 |

约定：

- C 只消费已合入的契约；B/A 未合入的接口不调用、不伪造。
- 网络错误统一映射成用户可读文案，不把 `IOException` 直接显示。

## 7. 工程化

### 7.1 构建环境（当前实测）

| 项 | 值 |
|---|---|
| Android Studio | 2026.1.3+ |
| Gradle JDK | OpenJDK 25（toolchain 25） |
| Gradle Wrapper | 9.9.1 |
| AGP | 9.3.3 |
| compileSdk / targetSdk | 37 |
| minSdk | 24 |
| Java 兼容级别 | 11 |
| Kotlin | AGP 9 内置，不单独应用 `kotlin-android` |

### 7.2 依赖

现有依赖见 `gradle/libs.versions.toml`（Core 1.19.1、Material 1.14.0、Lifecycle 2.11.1、Navigation 2.10.2、Media3 1.11.1、Coil 2.7.0、Room 2.8.5 等）。C 只在自己确实需要时新增依赖，并同步锁版本；本次 W4 没有新增依赖（Jamendo 数据源用内置 `HttpURLConnection`），首页用已有「刷新」按钮 + 滚动分页。

### 7.3 Manifest 与权限

- `INTERNET` 已声明；SAF 只申请用户选中目录的持久化读权限，不申请 `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`。
- 保留 `POST_NOTIFICATIONS`、前台服务、`mediaPlayback` 类型；Android 13+ 首次播放前通过 ActivityResult API 请求通知权限。
- Jamendo 走 HTTPS，无需 Debug 明文配置。

### 7.4 Release（W4 已落地）

- 版本：`versionName = "1.0.0"`、`versionCode = 2`；APK 实测 **3.13 MB**（< 15 MB）。
- 签名：`keystore.properties`（本地，不入库）+ `signingConfigs.release`；配置缺失时产物不签名，仍可编译。
- R8：`optimization.enable = true`，代码压缩 + 资源优化；keep 规则在 `app/src/main/keepRules/rules.keep`。
- 打包与校验步骤、常见问题见 [`RELEASE.md`](RELEASE.md)；真机安装后按 [`DEMO_SCRIPT.md`](DEMO_SCRIPT.md) 的清单过一遍。

## 8. 验收清单

- [x] 首页：首屏加载、分页、刷新、空/错误/重试、点击播放、封面（需 Jamendo Client ID）
- [x] 媒体库：未授权空态 + 选择文件夹、SAF 授权持久化、扫描、刷新
- [ ] 播放页：失败重试（依赖 A）；缓冲提示已完成
- [x] 歌单：新建/改名/删除、加入/移出、播放全部，歌曲用 `mediaId + source`
- [x] 搜索：顶部搜索条进入（首页 / 本地音乐）+ 左上返回，本地实时搜索 + 空态（网络搜索依赖 B）
- [x] 正在播放条：任意页面底部（播放页除外）常驻，显示封面 / 歌名 / 进度，点击进播放页，播放 / 暂停即时生效
- [ ] 设置：已授权文件夹管理列表（待补）；主题 / 动态取色 / 默认模式 / 版本号已完成
- [x] 深色模式：页面颜色走主题属性，`values-night` 品牌色齐全，无新增硬编码颜色
- [x] 空态：`EmptyStateView` 覆盖首页、媒体库、歌单、歌单详情、搜索
- [x] 应用图标：自适应图标 + API 24–25 全密度 PNG，替换模板图标
- [x] 无障碍：新增图标按钮均有 `contentDescription`，装饰性空态插图标记为 no
- [ ] 性能：1000 条列表滚动不掉帧、1000 首扫描耗时（待真机）
- [x] 构建：`assembleDebug` / `assembleRelease` / `testDebugUnitTest`（20 个）/ `lintDebug` 通过
- [x] Release：R8 + 签名成功，APK 3.13 MB，`apksigner verify` 通过
- [ ] 真机：迁移后需重跑 SAF 选择、Jamendo 首页、播放与通知栏验收（W4 UI 已在旧分支通过 Xiaomi 14 验收）

## 9. 提交与协作

- 分支：`feature/w4-ui`，从 `origin/main`（`6153a77`）拉出；W4 增量单独成一个 PR。
- 提交前缀：`feat(ui):` / `fix(ui):` / `chore(build):` / `docs:`
- 提交范围：`ui/**`、`res/**`、`MainActivity.kt`、`AppContainer.kt`、`AndroidManifest.xml`、构建文件、文档；不夹带 `data/**`、`playback/**` 的实现改动。
- PR 描述写清：改了什么 / 怎么验证 / 影响哪些页面；W4 增量基于 SAF + Jamendo 数据层。
- 合并前至少 A 或 B 一人 review；公共契约变化另附 ADR。

## 10. 风险与依赖

| 风险 | 影响 | 应对 |
|---|---|---|
| `JAMENDO_CLIENT_ID` 未配置 | 首页加载失败 | 在 `local.properties` 配置；页面展示错误态 + 重试 |
| SAF 授权被系统回收 | 本地列表为空 | 媒体库保留「选择音乐文件夹」入口，重新授权后重新扫描 |
| Jamendo 接口限流/网络抖动 | 首页分页失败 | 首屏错误 + 重试；加载更多失败保留列表并底部重试 |
| 分页与刷新状态复杂 | 列表跳动/重复请求 | ViewModel 内做请求去重；单一 UiState |
| 深色模式硬编码颜色 | 夜间显示异常 | 全部走主题属性，逐页检查 |
| Release 体积/签名 | 无法交付 | W4 提前验证签名与包体 |

## 11. 自检命令

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 12. 变更记录

| 日期 | 变更 |
|---|---|
| 2026-11-30 | 创建本文档；按 DEVELOPMENT v0.2 把 W3 范围定为首页网络曲库、授权文件夹入口、空/错误状态、设置页；记录与 A/B 的接口边界 |
| 2026-12-01 | 按分工撤回 A/B 的 W3 改动；C 侧只保留首页分页与四态、设置页主题/默认模式/版本、播放页缓冲、通知权限；更新接口状态与验收清单，媒体库授权/文件夹管理/失败重试标记为待 B/A |
| 2026-12-01 | W4 收尾：品牌色板与深色资源、动态取色开关、EmptyStateView 空态组件、应用图标重绘、间距/字体统一；Release 升级 1.0.0 并开启 R8 + 本地签名；新增 RELEASE.md 与 DEMO_SCRIPT.md，更新验收清单 |
| 2026-12-02 | 解决本地 W3 与 `origin/main` 双实现的分叉：从 `origin/main` 新建 `feature/w4-ui`，保留 SAF / Jamendo 数据层，移植 C 的 W3/W4 页面与工程化改动；媒体库接入 SAF 选择器；构建 20 个单测通过，Release 3.13 MB；真机回归待设备连接后补 |
| 2026-12-02 | 仿 QQ 音乐调两处入口：① 搜索从底部导航移到首页 / 本地音乐顶部胶囊搜索条（新增 `SearchEntryView`），底部导航收敛为 4 项，搜索页作为带返回的子页面；② 底部导航空上方新增全局正在播放条（封面 / 歌名 / 进度 / 播放暂停，点击进播放页，播放页隐藏） |