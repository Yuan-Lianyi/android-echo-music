# Echo Music

Android 音乐播放器课程项目，架构为「**本地文件夹扫描 + 首页网络推荐曲库**」。需求与分工见 [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md)，数据层设计见 [`docs/DATA_LAYER.md`](docs/DATA_LAYER.md)，文件落位见 [`docs/PROJECT_STRUCTURE.md`](docs/PROJECT_STRUCTURE.md)，Release 打包见 [`docs/RELEASE.md`](docs/RELEASE.md)。

> **当前分支**：`feature/w4-ui`，基于 `origin/main`（`6153a77`，已合入 A/B 的 W3 数据层与播放契约）叠加 C 的 W3/W4 界面与工程化改动。
> 本分支已接入 **SAF 本地文件夹扫描** 与 **Jamendo 远程曲库**；首页网络歌曲需要在 `local.properties` 配置 `JAMENDO_CLIENT_ID`，未配置时会展示错误态与重试入口。

## 当前进度

### 已完成

- **工程底座**：Gradle KTS、Version Catalog、ViewBinding、单 Activity + Navigation Component。
- **播放（A）**：Media3 ExoPlayer、MediaSessionService、MediaController、通知栏控制、播放队列、播放模式、音频焦点和拔耳机暂停；播放契约统一为 `Playable`。
- **数据层（B）**：`MusicSource` / `Playable` / `LocalSong` / `RemoteSong`；Room v2 五张表与 v1 → v2 迁移；`SafLocalMusicDataSource` 递归扫描授权文件夹；`JamendoRemoteMusicDataSource` 分页拉取远程歌曲；歌单、收藏、历史按 `mediaId + source` 持久化。
- **界面（C，W3）**：
  - 首页网络曲库：首屏四态、滚动分页、刷新、加载更多失败重试；
  - 媒体库：SAF 选择文件夹、授权持久化、本地列表与空态；
  - 播放页：网络歌曲缓冲提示、唱片旋转、进度拖动、模式切换；
  - 搜索：本地实时过滤 + 空态；
  - 搜索入口与全局正在播放条（仿 QQ 音乐）：搜索改到首页 / 本地音乐顶部搜索条，底部导航收敛为 4 项，搜索页带返回；底部导航空上方常驻迷你播放条（封面 / 歌名 / 进度 / 播放暂停），点击进入播放页，播放页内隐藏；
  - 设置页：主题、动态取色、默认播放模式、版本号；
  - Android 13+ 首次播放前通过 ActivityResult API 请求通知权限。
- **工程化（C，W3/W4）**：`AppPreferences`、`ThemeMode`、`ThemeController`、`PermissionExt`、`EmptyStateView`；品牌色板与深色资源；Android 12+ 动态取色；应用图标重绘；R8 + 本地签名的 Release 打包；lint 检查。

### 已知待办

1. A 的播放失败重试与 `PlaybackState.playbackError` 尚未合入，播放页失败重试仍待补。
2. 设置页的「已授权文件夹管理列表」尚未实现，文件夹选择入口目前在媒体库。
3. 搜索尚未合并网络结果；收藏 / 最近播放页面待接 B 的 Repository。
4. 歌词（F14）与桌面小组件（F20）未排期。

## 运行

```bash
# 1. local.properties 需要 sdk.dir，首页还需要 Jamendo Client ID
#    sdk.dir=D\:\\Android\\sdk
#    JAMENDO_CLIENT_ID=你的_client_id

# 2. 编译调试包
./gradlew :app:assembleDebug

# 3. 安装
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Release（答辩 / 演示用）

```bash
# 首次需要按 docs/RELEASE.md 配置本地 keystore.properties 与 keystore/*.jks
./gradlew :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

## 代码结构

```text
app/src/main/java/com/example/android_echo_music/
├── AppContainer.kt          手写依赖容器：SAF + Jamendo + Room + PlayerController
├── EchoMusicApplication.kt  进程入口：容器初始化 + 主题恢复
├── MainActivity.kt          单 Activity + NavHost + 动态取色
├── common/                  AppPreferences、ThemeMode、TimeFormat
├── data/
│   ├── model/               Playable / LocalSong / RemoteSong / Playlist / ScanFolder
│   ├── local/               SAF 文件夹选择、权限持久化、递归扫描
│   ├── remote/              Jamendo 数据源、DTO 映射
│   ├── db/                  Room Entity / DAO / Database
│   └── repository/          MusicRepository、PlaylistRepository、ScanFolderRepository
├── playback/                Media3 播放核心（A）
└── ui/                      Fragment / ViewModel / Adapter
    ├── common/              EmptyStateView、ViewExt、PermissionExt
    └── theme/               ThemeController（跟随系统 / 浅色 / 深色 / 动态取色）
```

依赖方向固定为：`ui → PlayerController / Repository 接口 → data/model`。UI 层不直接依赖 Room、SAF、Retrofit 或 ExoPlayer 实现。

## 验证记录

已在本机验证通过（`feature/w4-ui` 分支）：

- `:app:assembleDebug`（APK 约 14.2 MB）
- `:app:assembleRelease`（R8 + 资源优化 + release 签名，APK **3.13 MB**，`apksigner verify` 通过）
- `:app:testDebugUnitTest`（20 个单元测试，0 失败）
- `:app:assembleDebugAndroidTest`（Room / Jamendo 仪器测试编译通过）
- `:app:lintDebug`（0 error，3 个既有 warning：2 处 overdraw + 1 处 Jamendo 代码 `UseKtx`）

未执行：

- `:app:connectedDebugAndroidTest`：迁移时手机未连接，Room 仪器测试仅完成编译。
- 真机回归：W4 的浅色 / 深色 / 动态取色、空态与播放页已在迁移前的旧分支通过 Xiaomi 14（Android 16）验收；合并 SAF / Jamendo 后尚未重新跑完整真机流程，建议按 [`docs/DEMO_SCRIPT.md`](docs/DEMO_SCRIPT.md) 过一遍。