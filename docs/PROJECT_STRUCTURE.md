# Echo Music 项目结构（v2.0）

> 依据：`docs/DEVELOPMENT.md` v0.2 与 [ADR 0001](adr/0001-playable-hybrid-music-architecture.md)
> 作用：给三人一份统一的「文件落位图」，明确谁在哪个包写什么、能依赖谁，减少合并冲突。
> 包名：`com.example.android_echo_music`　模块：单 `:app`（课程项目不拆多模块）
> 图例：`✔` 已存在　`＋` 待新建　`★` 公共契约（改动需三人确认）　`[A]/[B]/[C]` 模块负责人　`[P2]` 加分项

> **落地状态**：`Playable`、`LocalSong`、`RemoteSong`、Room v2、SAF 文件夹扫描、Jamendo 远程曲库和首页/媒体库已落地；
> C 的 W4 也已合入：品牌色与深色资源、动态取色、`EmptyStateView`、应用图标、Release 1.0.0（R8 + 本地签名）。
> 首页需要在 `local.properties` 配置 `JAMENDO_CLIENT_ID`，未配置时展示错误态与重试。

---

## 1. 仓库顶层

```
android-echo-music/
├── build.gradle.kts              ✔ 根构建脚本（C 维护）
├── settings.gradle.kts           ✔ 模块注册 + 仓库配置（C 维护）
├── gradle.properties             ✔ 全局构建参数（C 维护）
├── gradlew / gradlew.bat         ✔ 构建入口
├── gradle/
│   ├── libs.versions.toml        ✔ 版本目录：所有依赖只能从这里加（C 单人修改）
│   └── wrapper/                  ✔ Gradle Wrapper
├── app/                          ✔ 唯一 Android 业务模块
├── server/                       ＋ 可选：自建 Spring Boot 模拟服务（位置待评审）
├── docs/
│   ├── DEVELOPMENT.md            ✔ 开发文档（需求 / 计划 / 协作规范）
│   ├── DATA_LAYER.md             ✔ 数据层说明
│   ├── PROJECT_STRUCTURE.md      ✔ 本文档（结构 / 落位 / 依赖规则）
│   ├── UI_ENGINEERING.md         ✔ C 的界面与工程化记录
│   ├── RELEASE.md                ✔ Release 签名 / 打包 / 验收（C W4）
│   ├── DEMO_SCRIPT.md            ✔ 演示视频脚本与文案检查（C W4）
│   └── adr/                      ＋ 架构决策记录
│       └── 0001-playable-hybrid-music-architecture.md
└── .gitignore                    ✔ 忽略 build/、.idea/、local.properties、*.jks
```

---

## 2. 源码包结构（`app/src/main/java/com/example/android_echo_music/`）

```
com.example.android_echo_music/
├── EchoMusicApplication.kt       ✔ 进程入口：初始化 AppContainer + 恢复主题 [C]
├── AppContainer.kt               ✔ 手写单例容器：提供 Repository / PlayerController [C 维护，A/B 加 provider]
├── MainActivity.kt               ✔ 单 Activity：NavHostFragment 宿主 [C]
│
├── data/                         # 【B】数据层：只关心数据从哪来、怎么存，不碰 UI
│   ├── model/                    # 全组共享的数据契约（只放不可变纯 Kotlin 类型）
│   │   ├── Playable.kt           ★ ✔ Playable 接口、MusicSource
│   │   ├── LocalSong.kt          ★ ✔ 本地歌曲模型（local: 前缀）
│   │   ├── RemoteSong.kt         ★ ✔ 网络歌曲模型（remote: 前缀）
│   │   ├── Playlist.kt           ★ 歌单模型
│   │   ├── Favorite.kt           ✔ 收藏歌曲（含元数据，v3）
│   │   └── PlayHistory.kt        ★ 播放历史模型（mediaId + source）
│   ├── local/                    # 本地歌曲数据源
│   │   ├── LocalMusicDataSource.kt    ✔ 本地扫描契约
│   │   ├── CompositeLocalMusicDataSource.kt ✔ 合并 SAF + 下载目录
│   │   ├── DownloadedMusicDataSource.kt ✔ 下载目录 → LocalSong
│   │   ├── FakeLocalMusicDataSource.kt ✔ 演示数据（保留作兜底）
│   │   ├── FolderPermissionManager.kt  ✔ SAF 授权持久化与显示名解析
│   │   ├── SafLocalMusicDataSource.kt  ✔ DocumentsContract 递归扫描
│   │   └── AudioFileFilter.kt          ✔ 音频 MIME、扩展名、时长过滤（可单测）
│   ├── download/                 # 网络歌曲下载
│   │   ├── DownloadRepository.kt      ✔ 下载契约 + 下载状态
│   │   └── MusicDownloadRepository.kt ✔ 文件下载、进度、下载目录扫描
│   ├── remote/                   # 网络曲库
│   │   ├── RemoteMusicDataSource.kt   ✔ 网络分页契约
│   │   ├── JamendoRemoteMusicDataSource.kt ✔ Jamendo 分页拉取
│   │   └── JamendoTrackDto.kt          ✔ Jamendo DTO → RemoteSong 映射
│   ├── db/                       # Room：只存授权文件夹和用户产生的数据
│   │   ├── EchoMusicDatabase.kt        Database 定义 + 单例构建
│   │   ├── entity/
│   │   │   ├── ScanFolderEntity.kt     ✔ 授权文件夹
│   │   │   ├── PlaylistEntity.kt       ✔ 歌单
│   │   │   ├── PlaylistSongEntity.kt   ✔ 歌单关联（v2：mediaId + source）
│   │   │   ├── FavoriteEntity.kt       ✔ 收藏（v3：mediaId + source + 元数据）
│   │   │   └── PlayHistoryEntity.kt    ✔ 历史（v2：mediaId + source）
│   │   └── dao/
│   │       ├── ScanFolderDao.kt        ✔ 授权文件夹 DAO
│   │       ├── PlaylistDao.kt          ✔ 歌单 CRUD、排序更新、关联增删
│   │       ├── FavoriteDao.kt          ✔ 收藏 DAO
│   │       └── PlayHistoryDao.kt       ✔ upsert 播放次数、按时间倒序
│   └── repository/
│       ├── MusicRepository.kt       ★ ✔ 本地/远程 Playable 数据接口
│       ├── MusicRepositoryImpl.kt   ✔ 聚合两个数据源 + 内存 Flow
│       ├── PlaylistRepository.kt    ✔ 歌单 / 收藏 / 历史接口（mediaId + source）
│       ├── PlaylistRepositoryImpl.kt ✔ Room 实现
│       ├── ScanFolderRepository.kt   ✔ 授权文件夹记录
│       └── ScanFolderRepositoryImpl.kt ✔ Room 实现
│
├── playback/                     # 【A】播放核心：不依赖 ui 包，不直接读 Room
│   ├── PlaybackService.kt        ✔ MediaSessionService：ExoPlayer + MediaSession
│   ├── PlayerController.kt       ★ ✔ Playable 控制接口
│   ├── PlaybackState.kt          ★ ✔ 当前播放项为 Playable，保留缓冲状态
│   ├── PlayMode.kt               ★ 顺序 / 单曲循环 / 随机
│   ├── MediaSessionPlayerController.kt ✔ MediaController 封装
│   ├── queue/
│   │   ├── PlayQueue.kt          ✔ 队列 List<Playable>
│   │   └── QueueSnapshot.kt      ✔ 队列对外快照
│   ├── SleepTimer.kt             [P2] 睡眠定时器
│   └── equalizer/EqualizerController.kt [P2] 五段均衡器
│
├── ui/                           # 【C】界面层：只通过接口拿数据，不直接 new Room/SAF/Retrofit
│   ├── home/
│   │   ├── HomeFragment.kt       首页：网络推荐曲库（加载/空/错误/重试）
│   │   └── HomeViewModel.kt      网络歌曲 StateFlow 与刷新
│   ├── library/
│   │   ├── SongListFragment.kt   本地音乐：按扫描文件夹分组展示
│   │   ├── SongListViewModel.kt  文件夹分组 StateFlow、扫描、授权
│   │   ├── FolderAdapter.kt      文件夹卡片适配器（W5）
│   │   ├── FolderSongsFragment.kt 文件夹内歌曲列表（W5）
│   │   ├── FolderSongsViewModel.kt 按文件夹过滤本地歌曲（W5）
│   │   ├── LocalFolder.kt        文件夹分组 UI 模型（W5）
│   │   ├── SongAdapter.kt        列表适配器（Playable + 收藏红心）
│   │   ├── AlbumFragment.kt      [P2] 专辑聚合
│   │   └── ArtistFragment.kt     [P2] 艺术家聚合
│   ├── player/
│   │   ├── PlayerFragment.kt     播放页：本地/网络歌曲统一展示、收藏红心（W5）
│   │   ├── PlayerViewModel.kt    订阅 PlayerController.state + 收藏状态
│   │   └── lyrics/
│   │       ├── LrcParser.kt
│   │       ├── LyricLine.kt
│   │       └── LyricView.kt
│   ├── favorites/
│   │   ├── FavoritesFragment.kt  我喜欢的音乐：收藏列表 / 取消收藏（W5）
│   │   └── FavoritesViewModel.kt 收藏 mediaId 与歌曲缓存合并
│   ├── queue/
│   │   └── QueueFragment.kt      播放队列 [A]
│   ├── playlist/
│   │   ├── PlaylistListFragment.kt
│   │   ├── PlaylistDetailFragment.kt
│   │   ├── PlaylistAdapter.kt
│   │   ├── PlaylistViewModel.kt
│   │   └── AddToPlaylistSheet.kt
│   ├── search/
│   │   ├── SearchFragment.kt     按来源搜索：首页搜网络、本地页搜本地（W5）
│   │   └── SearchViewModel.kt    防抖 + 本地过滤 / 网络 search + 失败重试
│   ├── settings/
│   │   ├── SettingsFragment.kt   主题、动态取色、默认播放模式、版本号
│   │   └── SettingsViewModel.kt  偏好持久化（文件夹管理列表待补）
│   ├── theme/
│   │   └── ThemeController.kt    ✔ 跟随系统 / 浅色 / 深色 / 动态取色（W4）
│   └── common/
│       ├── ViewExt.kt
│       ├── PermissionExt.kt      ✔ 通知权限请求（W3）
│       ├── EmptyStateView.kt     ✔ 统一空态/错误态插图 + 重试（W4）
│       └── SearchEntryView.kt    ✔ 首页 / 本地音乐顶部搜索入口（W4 后迭代）
│
├── common/                       # 三方共用工具（改动前在群里说一声）
│   ├── TimeFormat.kt
│   ├── AppPreferences.kt         ✔ 主题 / 动态取色 / 默认播放模式（C W3/W4）
│   ├── ThemeMode.kt              ✔ 主题模式枚举
│   ├── AppDispatchers.kt
│   └── Result.kt
│
└── widget/                       # [P2] 桌面小组件 [C]
    └── PlayerWidgetProvider.kt
```

---

## 3. 资源与配置

```
app/src/main/
├── res/
│   ├── layout/                 页面、列表项、空状态布局
│   ├── navigation/nav_main.xml 单 Activity 导航图
│   ├── menu/                   底部导航、歌曲更多菜单
│   ├── drawable/               图标、空态插图与自适应图标图层
│   ├── mipmap-*/               全密度启动图标（PNG）+ anydpi-v26 自适应图标
│   ├── values/                 strings/colors/themes/dimens/attrs
│   └── values-night/           深色主题与深色品牌色
└── xml/
    ├── network_security_config.xml  ＋ Debug 明文 HTTP 配置（如需要）
    ├── backup_rules.xml
    └── data_extraction_rules.xml
```

Manifest 需要同步：

- 新增 `android.permission.INTERNET`。
- 本地文件夹授权通过 SAF 完成，不默认申请全设备音频读取权限。
- 保留 Media3 前台服务、通知和 `mediaPlayback` 类型声明。

---

## 4. 分层依赖规则

```
        ui/**  ──────────►  PlayerController（接口）/ PlaybackState / PlayMode
          │  │
          │  └───────────►  MusicRepository / PlaylistRepository（接口）+ data/model
          │
          └─────────────►  common/**

   playback/**  ────────►  data/model + common/**        （禁止依赖 ui、禁止直接查 Room）
   data/**      ────────►  data/model + common/**        （禁止依赖 ui / playback）
   common/**    ────────►  仅 Android SDK 与三方库       （禁止依赖业务包）
```

必须遵守：

1. UI 不碰实现：Fragment/ViewModel 只认 Repository、PlayerController 接口，不出现 `DocumentsContract`、`Room`、`Retrofit`、`ExoPlayer` 类型。
2. 播放不碰界面：`playback/**` 不出现 `Fragment`、`View`，通知文案除外。
3. 数据不碰播放：`data/**` 不引用 Media3。
4. 契约先行：修改 `Playable`、`PlaybackState`、`PlayMode`、公共 Repository 接口，必须通过 ADR/PR 让三人确认。

---

## 5. 公共契约

| 文件 | 内容 | 约定 |
|---|---|---|
| `data/model/Playable.kt` | mediaId、source、title、artist、album、durationMs、mediaUri、albumArtUri、folder | 不包含 UI 状态字段 |
| `data/model/LocalSong.kt` | 本地歌曲 | mediaId 前缀 `local:` |
| `data/model/RemoteSong.kt` | 网络歌曲 | mediaId 前缀 `remote:` |
| `playback/PlaybackState.kt` | currentPlayable、queueIndex、positionMs、durationMs、isPlaying、mode、isBuffering | 不可变 data class |
| `playback/PlayMode.kt` | SEQUENTIAL、REPEAT_ONE、SHUFFLE | 播放模式枚举 |
| `data/repository/MusicRepository.kt` | 本地/远程观察、刷新、分页和本地搜索 | 不暴露 Cursor、Uri 权限细节或 DTO |
| `playback/PlayerController.kt` | play/toggle/next/previous/seekTo/setMode | 统一使用 Playable |

---

## 6. 新文件该放哪（决策表）

| 你要加的东西 | 放到 | 顺带检查 |
|---|---|---|
| SAF 文件夹选择/授权 | `data/local/` | 是否需要持久化 URI 权限 |
| 本地文档扫描/元数据读取 | `data/local/` | 是否在后台线程执行，是否可单测过滤规则 |
| 网络接口/DTO/数据源 | `data/remote/` | Base URL 是否可配置，错误是否统一封装 |
| 新表 / 新查询 | `data/db/entity|dao` | 数据库 version 是否 +1，是否需要 Migration |
| 新业务聚合 | `data/repository/` | 接口先加，实现后补 |
| 新页面 / 弹层 | `ui/<所属域>/` | 布局、导航和 ViewModel 是否同步 |
| 播放状态、队列、模式 | `playback/`（队列进 `playback/queue/`） | 是否使用 Playable |
| 通用工具 | `common/` | 群里说一声，避免重复 |
| 单元测试 | `app/src/test/java/...` | 过滤、映射、解析等纯逻辑优先单测 |
| 仪器测试 | `app/src/androidTest/java/...` | Room DAO、SAF 扫描需真机/模拟器 |

---

## 7. 完成自检

- [x] `./gradlew :app:assembleDebug` / `:app:assembleRelease` 通过；`testDebugUnitTest` 20 个用例通过；`lintDebug` 0 error
- [x] `ui/` 下无 `androidx.room.*`、`androidx.media3.*`、`DocumentsContract`、`Retrofit` 类型
- [x] `playback/` 下无 `androidx.fragment.*` / `ViewModel`
- [x] `data/` 下无 `androidx.media3.*`
- [x] 本地文件只来自用户授权文件夹，未做自动全量扫描
- [x] 网络数据源可配置（`JAMENDO_CLIENT_ID` 来自 `local.properties`），走 HTTPS
- [x] Room 仍为 v2，本次迁移没有新增表或字段
- [ ] 真机复核 SAF 选择、Jamendo 首页与通知栏（迁移后待设备连接）
