# Echo Music 项目结构（v2.0）

> 依据：`docs/DEVELOPMENT.md` v0.2 与 [ADR 0001](adr/0001-playable-hybrid-music-architecture.md)
> 作用：给三人一份统一的「文件落位图」，明确谁在哪个包写什么、能依赖谁，减少合并冲突。
> 包名：`com.example.android_echo_music`　模块：单 `:app`（课程项目不拆多模块）
> 图例：`✔` 已存在　`＋` 待新建　`★` 公共契约（改动需三人确认）　`[A]/[B]/[C]` 模块负责人　`[P2]` 加分项

> **落地状态**：当前已存在 W1/W2 工程骨架、Room v1、UI 页面和 Media3 播放模块；`Playable`、SAF 文件夹扫描和远程数据源为 v2.0 目标结构，实际以仓库代码为准。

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
│   └── adr/                      ＋ 架构决策记录
│       └── 0001-playable-hybrid-music-architecture.md
└── .gitignore                    ✔ 忽略 build/、.idea/、local.properties、*.jks
```

---

## 2. 源码包结构（`app/src/main/java/com/example/android_echo_music/`）

```
com.example.android_echo_music/
├── EchoMusicApplication.kt       ＋ 进程入口：初始化 AppContainer、通知渠道 [C]
├── AppContainer.kt               ✔ 手写单例容器：提供 Repository / PlayerController [C 维护，A/B 加 provider]
├── MainActivity.kt               ✔ 单 Activity：NavHostFragment 宿主 [C]
│
├── data/                         # 【B】数据层：只关心数据从哪来、怎么存，不碰 UI
│   ├── model/                    # 全组共享的数据契约（只放不可变纯 Kotlin 类型）
│   │   ├── Playable.kt           ★ ＋ Playable 接口、MusicSource
│   │   ├── LocalSong.kt          ★ ＋ 本地歌曲模型
│   │   ├── RemoteSong.kt         ★ ＋ 网络歌曲模型
│   │   ├── Song.kt               ✔ 旧模型，迁移到 Playable 后删除或仅作过渡
│   │   ├── Playlist.kt           ★ 歌单模型
│   │   └── PlayHistory.kt        ★ 播放历史模型
│   ├── local/                    # ＋ SAF 授权文件夹与本地扫描
│   │   ├── FolderPicker.kt           ACTION_OPEN_DOCUMENT_TREE 与持久化授权
│   │   ├── SafMusicSource.kt         DocumentsContract 递归扫描
│   │   ├── AudioMetadataReader.kt    MediaMetadataRetriever 元数据读取
│   │   └── AudioFileFilter.kt        音频 MIME、扩展名、时长过滤（可单测）
│   ├── remote/                   # ＋ 网络曲库
│   │   ├── RemoteMusicApi.kt         Retrofit 接口
│   │   ├── RemoteSongDto.kt          服务端 DTO
│   │   ├── RemoteMusicDataSource.kt  分页/搜索/DTO 映射
│   │   └── ServerConfig.kt           Base URL、超时和分页配置
│   ├── db/                       # Room：只存授权文件夹和用户产生的数据
│   │   ├── EchoMusicDatabase.kt        Database 定义 + 单例构建
│   │   ├── entity/
│   │   │   ├── ScanFolderEntity.kt     ＋ 授权文件夹
│   │   │   ├── PlaylistEntity.kt       ✔ 歌单
│   │   │   ├── PlaylistSongEntity.kt   ✔ 歌单关联（v2 改为 mediaId + source）
│   │   │   ├── FavoriteEntity.kt       ✔ 收藏（v2 改为 mediaId + source）
│   │   │   └── PlayHistoryEntity.kt    ✔ 历史（v2 改为 mediaId + source）
│   │   └── dao/
│   │       ├── ScanFolderDao.kt        ＋ 授权文件夹 DAO
│   │       ├── PlaylistDao.kt          ✔ 歌单 CRUD、排序更新、关联增删
│   │       ├── FavoriteDao.kt          ✔ 收藏 DAO
│   │       └── PlayHistoryDao.kt       ✔ upsert 播放次数、按时间倒序
│   └── repository/
│       ├── MusicRepository.kt       ★ 改为本地/远程 Playable 数据接口
│       ├── MusicRepositoryImpl.kt   ＋ SAF + Remote + 内存缓存/Flow 聚合
│       ├── PlaylistRepository.kt    ✔ 歌单 / 收藏 / 历史接口
│       ├── PlaylistRepositoryImpl.kt ✔ Room 实现
│       └── FakeMusicRepository.kt   ✔ 临时假数据，真实实现完成后删除
│
├── playback/                     # 【A】播放核心：不依赖 ui 包，不直接读 Room
│   ├── PlaybackService.kt        ✔ MediaSessionService：ExoPlayer + MediaSession
│   ├── PlayerController.kt       ★ 改为 Playable 控制接口
│   ├── PlaybackState.kt          ★ 当前播放项改为 Playable，保留缓冲状态
│   ├── PlayMode.kt               ★ 顺序 / 单曲循环 / 随机
│   ├── MediaSessionPlayerController.kt ✔ MediaController 封装
│   ├── queue/
│   │   ├── PlayQueue.kt          队列改为 List<Playable>
│   │   └── QueueSnapshot.kt      队列对外快照
│   ├── SleepTimer.kt             [P2] 睡眠定时器
│   └── equalizer/EqualizerController.kt [P2] 五段均衡器
│
├── ui/                           # 【C】界面层：只通过接口拿数据，不直接 new Room/SAF/Retrofit
│   ├── home/
│   │   └── HomeFragment.kt       首页：网络推荐曲库
│   ├── library/
│   │   ├── SongListFragment.kt   媒体库：本地授权文件夹歌曲
│   │   ├── SongListViewModel.kt  本地歌曲 StateFlow、扫描进度
│   │   ├── SongAdapter.kt        列表适配器，数据项改为 Playable
│   │   ├── AlbumFragment.kt      [P2] 专辑聚合
│   │   ├── ArtistFragment.kt     [P2] 艺术家聚合
│   │   └── FolderFragment.kt     [P2] 文件夹浏览
│   ├── player/
│   │   ├── PlayerFragment.kt     播放页：本地/网络歌曲统一展示
│   │   ├── PlayerViewModel.kt    订阅 PlayerController.state
│   │   └── lyrics/
│   │       ├── LrcParser.kt
│   │       ├── LyricLine.kt
│   │       └── LyricView.kt
│   ├── queue/
│   │   └── QueueFragment.kt      播放队列 [A]
│   ├── playlist/
│   │   ├── PlaylistListFragment.kt
│   │   ├── PlaylistDetailFragment.kt
│   │   ├── PlaylistAdapter.kt
│   │   ├── PlaylistViewModel.kt
│   │   └── AddToPlaylistSheet.kt
│   ├── search/
│   │   ├── SearchFragment.kt     本地搜索先落地，后续合并网络搜索
│   │   └── SearchViewModel.kt
│   ├── settings/
│   │   ├── SettingsFragment.kt   已授权文件夹管理、主题、默认播放模式
│   │   └── SettingsViewModel.kt
│   ├── theme/
│   │   └── ThemeController.kt
│   └── common/
│       ├── ViewExt.kt
│       └── EmptyStateView.kt
│
├── common/                       # 三方共用工具（改动前在群里说一声）
│   ├── TimeFormat.kt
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
│   ├── drawable/               图标与占位图
│   ├── values/                 strings/colors/themes/dimens
│   └── values-night/           深色主题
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

- [ ] `./gradlew :app:assembleDebug` 通过，无废弃 API 警告堆积
- [ ] `ui/` 下无 `androidx.room.*`、`androidx.media3.*`、`DocumentsContract`、`Retrofit` 类型
- [ ] `playback/` 下无 `androidx.fragment.*` / `ViewModel`
- [ ] `data/` 下无 `androidx.media3.*`
- [ ] 本地文件只来自用户授权文件夹，未做自动全量扫描
- [ ] 网络 Base URL 可配置，HTTP 明文限制已处理
- [ ] 新表和字段变更已升级数据库版本，且有 Migration 或明确的评审结论
