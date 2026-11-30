# Echo Music

Android 音乐播放器课程项目，目标架构为「**本地文件夹扫描 + 首页网络推荐曲库**」。需求与分工见 [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md)，数据层设计见 [`docs/DATA_LAYER.md`](docs/DATA_LAYER.md)，文件落位见 [`docs/PROJECT_STRUCTURE.md`](docs/PROJECT_STRUCTURE.md)。

## 当前进度

### 已完成

- **工程底座**：Gradle KTS、Version Catalog、ViewBinding、单 Activity + Navigation Component。
- **播放模块**：Media3 ExoPlayer、MediaSessionService、MediaController、通知栏控制、播放队列、播放模式、音频焦点和拔耳机暂停。
- **Room v1 数据层**：Room 2.8.5 + KSP，已实现 `playlist`、`playlist_song`、`favorite`、`play_history` 四张表。
- **界面模块**：首页、媒体库、播放页、歌单页、搜索页、设置页骨架；歌单管理已接入 `PlaylistRepository`。
- **Schema 管理**：Room v1 schema 已导出到 `app/schemas/`。

### 下一阶段：混合架构改造

根据 [ADR 0001](docs/adr/0001-playable-hybrid-music-architecture.md)，下一步将：

1. 引入 `Playable`、`MusicSource`、`LocalSong`、`RemoteSong`，替换旧的 `Song(Long id)` 长期契约。
2. 使用 SAF 让用户主动选择音乐文件夹，不自动全量扫描设备。
3. 新增 `scan_folder` 表，持久化用户授权的文件夹 URI。
4. 新增 RemoteMusicDataSource，并通过自建 Java 服务加载首页网络歌曲。
5. 升级 Room 表结构，使用 `mediaId + source` 统一标识本地与远程歌曲。

## 运行

```bash
# 确认 local.properties 中的 sdk.dir 指向本机 Android SDK
./gradlew :app:assembleDebug

# 安装到已连接的设备或模拟器
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

当前 Fake 数据仍可用于基础界面联调；真实 SAF 扫描和网络服务接入后，将逐步移除 `FakeMusicRepository`。

## 代码结构

```text
app/src/main/java/com/example/android_echo_music/
├── AppContainer.kt          手写依赖容器
├── MainActivity.kt          单 Activity + NavHost
├── data/
│   ├── model/               公共数据契约
│   ├── local/               目标：SAF 文件夹选择与本地扫描
│   ├── remote/              目标：网络歌曲数据源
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
- `./gradlew :app:testDebugUnitTest`
- `./gradlew :app:lintDebug`
- `./gradlew :app:assembleDebugAndroidTest`

此前检查时没有连接真机或模拟器，因此 Room 仪器测试仅完成编译，`connectedDebugAndroidTest` 待设备可用后执行。
