# Echo Music 界面与工程化工作文档（C）

> 适用项目：android-echo-music（本地文件夹扫描 + 网络推荐曲库）
> 角色：成员 C（界面与工程化）
> 负责范围：`app/src/main/java/com/example/android_echo_music/ui/**`、`MainActivity.kt`、`AppContainer.kt` 接线、`res/**`、`AndroidManifest.xml`、Gradle 构建与 Release 打包
> 依据：`DEVELOPMENT.md` v0.2、`PROJECT_STRUCTURE.md` v2.0、`ADR 0001`
> 更新：2026-11-30（对应 `main` 提交 `f8edaf1`）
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

## 3. 当前进度（2026-11-30）

| 模块 | 现状 | 位置 | 下一步 |
|---|---|---|---|
| 工程底座 | 完成：Gradle KTS、Version Catalog、ViewBinding、单 Activity + Navigation | 根目录 / `MainActivity.kt` | 维持 |
| 首页 | 可用（演示数据源）：网络推荐曲库、加载/空/错误/重试、刷新 | `ui/home/HomeFragment.kt`、`HomeViewModel.kt` | 接入 B 的真实网络数据源 |
| 媒体库 | 可用（演示数据源）：本地音乐列表 + 数量 + 空态 | `ui/library/SongListFragment.kt` | W3 接 SAF 文件夹授权与扫描 |
| 播放页 | 完成（W2）：唱片旋转、进度拖动、上下首、模式切换 | `ui/player/PlayerFragment.kt` | 已适配 `Playable`；补缓冲/网络错误提示 |
| 歌单 | 完成（W2）：列表、详情、新建/改名/删除、加入/移出 | `ui/playlist/**` | 已适配 `mediaId + source`；收藏/历史 UI 待接 |
| 搜索 | 可用（演示数据源）：本地实时过滤 | `ui/search/SearchFragment.kt` | W3 后合并网络搜索 |
| 设置 | 占位：深色模式静态文案 + 版本号 | `ui/settings/SettingsFragment.kt` | W3 补齐 F22 |
| 主题 | 部分：Material 3 DayNight，无手动切换/动态取色 | `res/values/themes.xml`、`values-night` | W4 打磨 |
| 空/错误状态 | 部分：首页/媒体库/搜索/歌单有空态，无错误/重试 | 各 Fragment | W3 统一 |
| 歌词 | 未开始 | — | 待排期 |
| 桌面小组件 | 未开始 | — | 待排期（P2） |
| Release | 未配置签名；`optimization.enable=false` | `app/build.gradle.kts` | W4 打包 |
| 构建验证 | `assembleDebug` / `testDebugUnitTest` / `lintDebug` / `assembleDebugAndroidTest` 通过 | — | 每次提交重跑 |

> 说明：`Playable`、`LocalSong`、`RemoteSong`、Room v2 与 `mediaId + source` 已合入；首页网络曲库与媒体库本地列表已按数据源分离。
> 当前本地扫描与网络曲库由 `FakeLocalMusicDataSource` / `FakeRemoteMusicDataSource` 提供演示数据，真实 SAF 与网络服务接入后 UI 不需要改。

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
│   ├── SettingsFragment.kt      ＋ 主题、默认模式、授权文件夹
│   └── SettingsViewModel.kt     ＋ 持久化与文件夹列表
├── theme/
│   └── ThemeController.kt       ＋ 深色模式/动态取色（W4）
└── common/
    ├── ViewExt.kt
    └── EmptyStateView.kt        ＋ 统一空/错误/重试组件
```

新增文件遵循 [`PROJECT_STRUCTURE.md`](PROJECT_STRUCTURE.md) §6 的决策表；页面级 ViewModel 放在对应 `ui/<域>/` 下。

## 5. 任务清单

### 5.1 W3（本周必须完成）

| 编号 | 任务 | 对应需求 | 状态 |
|---|---|---|---|
| C-W3-1 | 首页网络推荐曲库（列表/分页/刷新） | F23、F24 | 基本完成（演示数据源，待真实网络） |
| C-W3-2 | 授权文件夹入口与引导 | F01、F03 | 未开始 |
| C-W3-3 | 加载/空/错误/重试状态统一 | F16 | 首页完成，其余页面进行中 |
| C-W3-4 | 设置页补齐 | F22 | 未开始 |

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

### 5.2 W4（收尾）

- 深色模式逐页检查（F15）：颜色走主题属性，不硬编码；`values-night` 补齐。
- 图标/间距/字体统一；空态插图。
- Release 打包：`keystore.properties`（不入库）、`versionName` 升级、APK < 15MB、真机安装验证。
- 演示视频所需的入口/文案检查。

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
| `MusicRepository.observeLocalSongs()` / `observeRemoteSongs()` / `refreshLocalSongs()` / `refreshRemoteSongs(page, size)` / `searchLocal(keyword)` | B | 首页、媒体库、搜索 ViewModel | 已落地，当前接演示数据源 |
| 授权文件夹接口（新增/移除/扫描进度） | B | 选择器回调、设置页列表 | `scan_folder` 表与 DAO 已建，SAF 交互待实现 |
| `PlaylistRepository`（`mediaId + source`） | B | 歌单、收藏、历史 UI | 已落地 |
| `PlayerController.state: StateFlow<PlaybackState>`、`play(playable, queue)` 等 | A | 播放页、点击播放 | 已改为 `Playable`，`isBuffering` 字段已有 |
| `ServerConfig`（Base URL/分页） | B | 不在 UI 直连，仅错误提示 | 待网络实现接入 |

约定：

- 契约已落地；后续改动仍须三人确认，C 的 ViewModel 只做消费方。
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

现有依赖见 `gradle/libs.versions.toml`（Core 1.19.1、Material 1.14.0、Lifecycle 2.11.1、Navigation 2.10.2、Media3 1.11.1、Coil 2.7.0、Room 2.8.5 等）。C 只在自己确实需要时新增依赖，并同步锁版本；B 需要的 Retrofit/OkHttp 由 B 提，C 审。W3 可能新增 `androidx.swiperefreshlayout`（首页下拉刷新），加之前先在群里说一声。

### 7.3 Manifest 与权限

- 目标：新增 `INTERNET`；本地文件只用 SAF，不申请全量存储读取。
- 当前 Manifest 仍有 `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`，待 B 的 SAF 落地并确认无 MediaStore 依赖后移除，避免与过渡实现冲突。
- 保留 `POST_NOTIFICATIONS`、前台服务、`mediaPlayback` 类型；Android 13+ 运行时请求通知权限。
- 本地 HTTP 调试：`res/xml/network_security_config.xml` + Debug 专用配置，只对 `10.0.2.2`/局域网地址放行明文；Release 走 HTTPS 或关闭明文。

### 7.4 Release

- 签名：`keystore.properties`（本地，不提交）+ `signingConfigs`。
- `versionCode` / `versionName` 升级；APK < 15MB。
- 当前 `optimization.enable = false`；开启混淆/资源压缩前先验证 Media3、Room、Coil 规则。
- 打包后在真机安装、播放、通知栏、深色模式各过一遍。

## 8. 验收清单

- [ ] 首页：首屏加载、分页、刷新、空/错误/重试、点击播放、封面
- [ ] 媒体库：未授权引导、选择文件夹、扫描进度、列表、移除授权后回到引导
- [ ] 播放页：本地/网络歌曲、缓冲提示、进度拖动、切歌、模式切换
- [ ] 歌单：新建/改名/删除、加入/移出、播放全部，歌曲用 `mediaId + source`
- [ ] 搜索：本地实时搜索；网络搜索按 W4 进度
- [ ] 设置：主题切换并持久化、默认播放模式、授权文件夹管理、版本号
- [ ] 深色模式：所有页面无硬编码颜色
- [ ] 无障碍：图标按钮有 `contentDescription`
- [ ] 性能：1000 条列表滚动不掉帧；播放页进入 < 500ms
- [ ] 构建：`assembleDebug` / `testDebugUnitTest` / `lintDebug` 全绿

## 9. 提交与协作

- 分支：从最新 `main` 拉 `feature/w3-ui`；一个 PR 只做一件事（建议按 C-W3-1～4 拆 2~3 个 PR）。
- 提交前缀：`feat(ui):` / `fix(ui):` / `chore(build):` / `docs:`
- 提交范围：`ui/**`、`res/**`、`MainActivity.kt`、`AppContainer.kt`、`AndroidManifest.xml`、构建文件、文档；不夹带 `data/**`、`playback/**`。
- PR 描述写清：改了什么 / 怎么验证 / 影响哪些页面 / 是否依赖 A/B 未合入的接口。
- 合并前至少 A 或 B 一人 review；公共契约变化另附 ADR。

## 10. 风险与依赖

| 风险 | 影响 | 应对 |
|---|---|---|
| B 的 Playable/远程/SAF 接口未按时合入 | 首页/媒体库无法联调 | 先做布局与状态容器；接口签名提前对齐；必要时用假数据演示 |
| A 的 `PlayerController` 仍用 `Song` | 播放页迁移返工 | 等 A 切到 `Playable` 后一次性改，避免双模型 |
| 本地 HTTP 被系统拦截 | 首页/封面加载失败 | Debug 网络安全配置；真机用局域网 IP，模拟器用 `10.0.2.2` |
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