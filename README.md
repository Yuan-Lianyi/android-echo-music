# Echo Music

Android 音乐播放器课程项目，目标架构为「**本地文件夹扫描 + 首页网络推荐曲库**」。需求与分工见 [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md)，数据层设计见 [`docs/DATA_LAYER.md`](docs/DATA_LAYER.md)，文件落位见 [`docs/PROJECT_STRUCTURE.md`](docs/PROJECT_STRUCTURE.md)。

## 当前进度

### 已完成

- **工程底座**：Gradle KTS、Version Catalog、ViewBinding、单 Activity + Navigation Component。
- **播放模块**：Media3 ExoPlayer、MediaSessionService、MediaController、通知栏控制、播放队列、播放模式、音频焦点和拔耳机暂停；播放契约已统一为 `Playable`。
- **公共播放契约**：`MusicSource`、`Playable`、`LocalSong`、`RemoteSong`，本地 ID 为 `local:<documentId>`，网络 ID 为 `remote:<serverSongId>`。
- **本地 / 网络歌单分离**：首页「网络推荐」只加载网络歌曲；底部导航「本地音乐」只展示本地歌曲；搜索覆盖本地歌曲，歌单可同时收录两类歌曲。
- **Room v2 数据层**：`scan_folder`、`playlist`、`playlist_song`、`favorite`、`play_history` 五张表，用户数据统一用 `mediaId + source` 标识，并提供 v1 → v2 Migration。
- **数据源拆分**：`data/local/LocalMusicDataSource`、`data/remote/RemoteMusicDataSource` 与 `MusicRepositoryImpl`；当前由演示数据源提供数据，替换为 SAF / Retrofit 实现时 UI 与播放层不用改。
- **UI 状态**：首页具备加载 / 空 / 错误 / 重试四态，本地列表带数量与空态。
- **Schema 管理**：Room v1、v2 schema 均导出到 `app/schemas/`。

### 下一阶段

1. 使用 SAF 让用户主动选择音乐文件夹，接入 `scan_folder` 并实现 `SafMusicSource`。
2. 新增 Retrofit/OkHttp 与自建 Java 服务，把 `FakeRemoteMusicDataSource` 换成真实网络曲库。
3. 收藏 / 最近播放页面接入已有 Repository 能力。
4. 搜索合并网络结果；补齐设置页的授权文件夹管理。

## 运行

```bash
# 确认 local.properties 中的 sdk.dir 指向本机 Android SDK
./gradlew :app:assembleDebug

# 安装到已连接的设备或模拟器
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

当前本地扫描与网络曲库仍由演示数据源提供，但接口、播放契约和 Room 表结构已按 ADR 0001 落地；接入真实 SAF 与网络服务时只需替换 `data/local`、`data/remote` 下的实现。

## 代码结构

```text
app/src/main/java/com/example/android_echo_music/
├── AppContainer.kt          手写依赖容器
├── MainActivity.kt          单 Activity + NavHost
├── data/
│   ├── model/               公共数据契约（Playable / LocalSong / RemoteSong / Playlist）
│   ├── local/               SAF 文件夹选择与本地扫描（当前为演示数据源）
│   ├── remote/              网络歌曲数据源（当前为演示数据源）
│   ├── db/                  Room Entity / DAO / Database
│   └── repository/          Repository 接口与实现
├── playback/                Media3 播放核心
├── ui/                      Fragment / ViewModel / Adapter
└── common/                  通用工具
```

依赖方向固定为：`ui → PlayerController / Repository 接口 → data/model`。UI 层不直接依赖 Room、SAF、Retrofit 或 ExoPlayer 实现。

## 验证记录

已验证通过：

- `./gradlew :app:assembleDebug`
- `./gradlew :app:testDebugUnitTest`（12 个单元测试）
- `./gradlew :app:assembleDebugAndroidTest`

`lintDebug` 与 `connectedDebugAndroidTest` 待本机环境允许时再执行；此前检查时没有连接真机或模拟器，因此 Room 仪器测试仅完成编译。
