# 数据层说明（B 维护）

> 范围：SAF 文件夹扫描、网络歌曲数据源、Room 数据库、Repository 边界与数据库迁移。
> 架构决策：见 [ADR 0001](adr/0001-playable-hybrid-music-architecture.md)。
> 当前代码状态（2026-12-03 校正）：Room v5（收藏元数据 + 回退掉临时喜欢表）、`Playable` 契约、`scan_folder`、v1 → v5 迁移均已合入；
> SAF 扫描（`SafLocalMusicDataSource`）、Jamendo 网络数据源（`JamendoRemoteMusicDataSource`）、Repository 聚合全部落地，`FakeLocalMusicDataSource` 已不再挂载。
> 分层边界：`data/**` 与契约由 B 维护，`ui/**` 由 C 维护；本文件只讨论数据层，不涉及界面实现。

## 1. 数据来源边界

应用采用本地文件夹与网络推荐混合架构，数据分成三类。

### 1.1 本地音频与本地元数据

- 来源：用户通过 SAF 主动选择的文件夹。
- 使用 `ACTION_OPEN_DOCUMENT_TREE` 获取 tree URI。
- 调用 `takePersistableUriPermission` 持久化只读授权。
- 使用 `DocumentsContract` 递归列出文件夹及子文件夹中的音频。
- 使用 `MediaMetadataRetriever` 补充时长、标题、艺术家、专辑和封面等元数据。
- 音频文件仍保存在用户设备原目录，App 不复制、不迁移、不入库。
- 播放时使用 SAF 返回的 `content://...` URI，由 Media3/ExoPlayer 直接读取。

### 1.2 网络歌曲

- 来源：Jamendo 公开 API（`https://api.jamendo.com/v3.0/tracks/`），取代原规划的“自建 Spring Boot 服务”。
- 请求栈：**Retrofit 2.12 + Gson（converter-gson）**，OkHttp 负责连接池与 10s 超时；对外仍是 `RemoteMusicDataSource` 接口，内部由声明式 `JamendoApi` 发起请求，不再手写 `URLEncoder` 与 `HttpURLConnection`。
- 响应由 `JamendoResponse` / `JamendoTrackDto` 通过 Gson 反序列化（`@SerializedName` 映射字段，`@Keep` 保证 R8 后仍可反射），`tracksOrThrow()` 校验 `headers.code == 0` 后映射为 `RemoteSong`。
- 2026-12-03 变更说明：此前为“零依赖”曾用 `HttpURLConnection` + 手写 `JSONObject`；为对齐课程实验 8 的技术栈（Retrofit/Volley + Gson），在不改接口签名的前提下替换了实现。`listFrom(json)` 保留为离线解析入口，DTO 仪器测试未改动。
- `JAMENDO_CLIENT_ID` 放 `local.properties`，经 `BuildConfig` 注入，不入库。
- 分页协议：`offset = page * size`、`limit = size`，默认每页 20 首（`MusicRepository.DEFAULT_PAGE_SIZE`）。
- 播放时使用接口返回的音频 URL（`audio`），由 ExoPlayer 流式播放。
- 后续若换其他公开曲库或自建服务，只需替换 `RemoteMusicDataSource` 实现，上层不变。

### 1.3 用户产生的结构化数据

- 来源：Room（SQLite 抽象层）。
- 保存：授权文件夹、歌单、歌单-歌曲关联、收藏、播放历史。
- Room 使用 `mediaId + source` 标识歌曲，不保存音频文件，也不长期冗余完整歌曲元数据。

数据库文件位于应用私有目录：

```text
/data/data/com.example.android_echo_music/databases/echo_music.db
```

## 2. 公共播放模型

数据层、播放层和 UI 统一使用 `Playable`，不再以 `Song(Long id)` 作为长期契约。

```kotlin
enum class MusicSource {
    LOCAL,
    REMOTE
}

interface Playable {
    val mediaId: String
    val source: MusicSource
    val title: String
    val artist: String
    val album: String
    val durationMs: Long
    val mediaUri: String
    val albumArtUri: String?
    val folder: String
}
```

实现类：

- `LocalSong`：`mediaId = "local:<documentId>"`，`mediaUri` 为 SAF content URI。
- `RemoteSong`：`mediaId = "remote:<serverSongId>"`，`mediaUri` 为网络音频 URL。

## 3. Room 目标表结构

### 3.1 `scan_folder`：授权文件夹

| 字段 | 类型 | 说明 |
|---|---|---|
| `treeUri` | TEXT PK | 用户选择的文件夹 tree URI |
| `displayName` | TEXT NOT NULL | 文件夹显示名 |
| `selectedAt` | INTEGER NOT NULL | 授权时间，毫秒时间戳 |
| `lastScannedAt` | INTEGER? | 最近扫描时间，毫秒时间戳 |

### 3.2 `playlist`：歌单

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | INTEGER PK AUTOINCREMENT | 歌单 ID |
| `name` | TEXT NOT NULL | 歌单名称 |
| `coverUri` | TEXT? | 歌单封面，可为空；也可由歌单内歌曲封面派生 |
| `createdAt` | INTEGER NOT NULL | 创建时间，毫秒时间戳 |

### 3.3 `playlist_song`：歌单-歌曲关联

| 字段 | 类型 | 说明 |
|---|---|---|
| `playlistId` | INTEGER PK, FK | 所属歌单，删除歌单时级联删除关联 |
| `mediaId` | TEXT PK | `Playable.mediaId` |
| `source` | TEXT NOT NULL | `LOCAL` 或 `REMOTE` |
| `orderIndex` | INTEGER NOT NULL | 歌单内顺序，`(playlistId, orderIndex)` 建唯一索引 |

同一首歌在同一个歌单中由联合主键 `(playlistId, mediaId)` 去重。

### 3.4 `favorite`：收藏（黄星）

v3 起收藏同时保存歌曲元数据，`observeFavoriteSongs()` 因此不依赖首页 / 扫描缓存，
搜索结果里直接收藏的网络歌曲也能在「我的收藏」中展示与播放。

| 字段 | 类型 | 说明 |
|---|---|---|
| `mediaId` | TEXT PK | `Playable.mediaId` |
| `source` | TEXT NOT NULL | `LOCAL` 或 `REMOTE` |
| `createdAt` | INTEGER NOT NULL | 收藏时间 |
| `title` / `artist` / `album` | TEXT NOT NULL | 收藏时的歌曲展示信息（v2 旧数据为空串） |
| `durationMs` | INTEGER NOT NULL | 时长，毫秒 |
| `mediaUri` | TEXT NOT NULL | 可播放地址（本地 content/file URI 或网络音频 URL） |
| `albumArtUri` | TEXT NULL | 封面地址，可为空 |
| `folder` | TEXT NOT NULL | 本地歌曲所在文件夹，网络歌曲为空串 |

### 3.5 `play_history`：最近播放

| 字段 | 类型 | 说明 |
|---|---|---|
| `mediaId` | TEXT PK | `Playable.mediaId`，同一首歌只保留一行 |
| `source` | TEXT NOT NULL | `LOCAL` 或 `REMOTE` |
| `playedAt` | INTEGER NOT NULL | 最近一次播放时间，毫秒时间戳；建索引支持倒序查询 |
| `playCount` | INTEGER NOT NULL | 累计播放次数 |

播放同一首歌时执行 upsert：已有记录则 `playedAt = 当前时间`、`playCount + 1`；不存在则插入次数为 1 的新记录。

## 4. 数据源与 Repository 划分

### 4.1 本地数据源

已落地：

- `LocalMusicDataSource`：本地扫描契约，只返回 `LocalSong`。
- `SafLocalMusicDataSource`：实现 `DocumentsContract` 递归扫描 + `MediaMetadataRetriever` 读元数据，按标题排序、`distinctBy` 去重；子目录歌曲的 `folder` 记录为相对路径（`根目录/子目录/...`）。
- `FolderPermissionManager`：封装 `takePersistableUriPermission`（只申请读权限）与文件夹显示名解析。
- `AudioFileFilter`：封装 MIME / 扩展名判定与 `< 30s` 短音频过滤，配套 `AudioFileFilterTest`。
- `MusicDownloadRepository`：优先使用 Jamendo 官方 `audiodownload` 直链（`audiodownload_allowed=false` 的曲目直接跳过），旧收藏等没有官方地址时退回流地址；下载到应用私有目录 `Music/我的下载`，写入同名 `.json` 侧车元数据；`DownloadedMusicDataSource` 把目录还原成 `LocalSong`（`folder = "我的下载"`），再由 `CompositeLocalMusicDataSource` 与 SAF 结果合并。
- `FakeLocalMusicDataSource`：W1 时期的演示实现，现已不在 `AppContainer` 中挂载，仅留作接口示例。

### 4.2 网络数据源

已落地：

- `RemoteMusicDataSource`：网络契约，`fetchPage(page, size)` 分页拉取；`searchSongs(keyword, page, size)` 按歌名搜索，只返回 `RemoteSong`。
- `JamendoApi`：Retrofit 声明式接口，`@GET("v3.0/tracks/")` + `@Query`（`client_id / offset / limit / audioformat / imagesize / type / namesearch`，其中 `namesearch` 仅搜索时传），URL 编码由框架完成。
- `JamendoRemoteMusicDataSource`：Retrofit 实现，OkHttp 10s 连接/读取超时；`HttpException` / `JsonSyntaxException` 统一翻译为 `IOException`，`client_id` 缺失时抛 `IllegalStateException`；构造函数保持无参，`AppContainer` 与上层零改动。搜索使用 Jamendo 的 `namesearch`（只匹配曲目名）；`search` 会同时匹配专辑、艺术家和标签，不用于搜索页。`namesearch` 要求值至少 2 字节，单字节关键词（如 `a`）会自动补 `*` 通过校验（`*` 是子串通配符，不改变匹配结果）。
- `JamendoTrackDto` / `JamendoResponse`：Gson 反序列化，字段全可空，空标题/艺术家/专辑给中文兜底；封面取 `image` / `album_image`，官方下载地址取 `audiodownload` 并受 `audiodownload_allowed` 控制；配套 `JamendoTrackDtoTest`（仪器测试，离线 JSON）。
- 自建服务、`ServerConfig`、手写 DTO 解析均已弃用；若后续更换曲库，只需新增一个 `RemoteMusicDataSource` 实现。

### 4.3 Repository

目标 `MusicRepository` 负责聚合本地与网络数据：

```kotlin
interface MusicRepository {
    fun observeLocalSongs(): Flow<List<Playable>>
    fun observeRemoteSongs(): Flow<List<Playable>>
    suspend fun refreshLocalSongs(): Int
    suspend fun refreshRemoteSongs(page: Int, size: Int): List<Playable>
    fun searchLocal(keyword: String): Flow<List<Playable>>
    fun searchRemote(keyword: String): Flow<List<Playable>>
    fun observeFolderGroups(): Flow<Map<String, List<Playable>>>
}
```

- `searchRemote`：网络歌曲按歌名搜索（Jamendo `namesearch`），与 `searchLocal` 是两条独立链路，是否合并展示由 UI 决定；空白关键词发射空列表。
- `observeFolderGroups`：本地歌曲按 `folder` 相对路径分组，key 排序，供文件夹视图使用。

`PlaylistRepository` 继续负责歌单、收藏和历史，UI/ViewModel 只依赖 Repository 接口，不直接使用 DAO、SAF 或 Retrofit。

## 5. UI 如何组装歌单歌曲

Room 返回有序的 `mediaId`，歌曲详情需要与本地或网络数据源合并。

```kotlin
combine(
    playlistRepository.observePlaylistSongIds(playlistId),
    musicRepository.observeLocalSongs(),
    musicRepository.observeRemoteSongs()
) { entries, localSongs, remoteSongs ->
    val playableById = (localSongs + remoteSongs).associateBy { it.mediaId }
    entries.mapNotNull { entry -> playableById[entry.mediaId] }
}
```

如果本地文件已被删除，或网络歌曲当前不可用，应通过状态模型提示；是否自动清理失效关联由后续需求决定。

## 6. 播放历史的接线边界

`playback/**` 不直接依赖 Room。建议由 UI 层或应用级协调器观察 `PlayerController.state.currentPlayable`：

- 当前播放项变化时，调用 `PlaylistRepository.recordPlay(playable.mediaId, playable.source)`。
- 播放服务和播放器只负责播放与状态，不直接操作 DAO。

## 7. 数据库迁移

- 当前已合入版本：`5`。
- Room schema 已导出到 `app/schemas/.../1.json` 至 `5.json`。

从 v1 到 v2 的变化（已通过 `EchoMusicMigrations.MIGRATION_1_2` 实现）：

1. 新增 `scan_folder` 表。
2. `playlist_song`、`favorite`、`play_history` 的 `songId: Long` 改为 `mediaId: String`，并新增 `source: String`。
3. 旧数据按 `local:<songId>`、`source = 'LOCAL'` 迁移，不丢歌单 / 收藏 / 历史。
4. 调整索引和联合主键（`playlist_song` 使用 `(playlistId, mediaId)`）。

从 v2 到 v3 的变化（`EchoMusicMigrations.MIGRATION_2_3`）：

1. 重建 `favorite` 表，新增 `title`、`artist`、`album`、`durationMs`、`mediaUri`、`albumArtUri`、`folder` 列。
2. 旧收藏行保留 `mediaId + source + createdAt`，元数据列留空，由收藏页用缓存回填；之后新写的收藏直接带完整元数据。

从 v3 到 v4 的变化（`EchoMusicMigrations.MIGRATION_3_4`）：

1. 曾新增 `liked_song` 表，用于把红心「喜欢」与黄星「收藏」拆开。
2. 该设计随后按需求回退，v4 仅作为迁移历史保留在 `MIGRATION_3_4` 中。

从 v4 到 v5 的变化（`EchoMusicMigrations.MIGRATION_4_5`）：

1. 删除 `liked_song` 表，应用回到「只保留收藏」的单一体系。
2. 收藏统一用黄星表示；`favorite` 表及其元数据完全保留，旧收藏不受影响。

迁移通过显式 SQL 完成，不使用 `fallbackToDestructiveMigration`；后续表结构变化继续递增版本并提交 schema。

## 8. B 的后续顺序

已完成（截至 2026-12-03）：

1. `AudioFileFilter` 与纯 JVM 单元测试。
2. SAF 文件夹选择、持久化授权与 `scan_folder` 表读写。
3. `SafLocalMusicDataSource`（递归扫描 + 元数据），替换 `FakeLocalMusicDataSource`。
4. Jamendo 网络数据源与 `JamendoTrackDto`，替换假远程源。（2026-12-03 内部实现改为 Retrofit 2.12 + Gson，接口与测试未变）
5. `MusicRepository` 聚合（双缓存、`Mutex` 防重入、分页、`searchLocal`）与单元测试。
6. 歌单 / 收藏 / 播放历史 Repository + Room 迁移（v1 → v2）。
7. 第二批（2026-12-03）：网络搜索 `searchRemote` / `searchSongs`；文件夹分组 `observeFolderGroups` 与 `folder` 相对路径；收藏 `toggleFavorite` 单事务原子翻转。
8. 第三批（2026-12-03）：收藏元数据持久化（Room v3）；网络歌曲下载到 `Music/我的下载` 并通过 `CompositeLocalMusicDataSource` 并入本地曲库。
9. 第四批（2026-12-03）：曾用 `liked_song`（Room v4）把喜欢与收藏拆开，随后按需求在 v5 回退为只保留收藏。

剩余（按优先级）：

1. 本地封面：`albumArtUri` 目前恒为 `null`，可取自 `DocumentsContract` 缩略图或同目录 `cover.jpg`。
2. 扫描进度：改为 Flow 分段 emit 并上报进度，支撑“1000 首不掉帧、可显示进度”的验收项。
3. 失效降级：授权文件夹被删、文档 URI 失效时捕获 `SecurityException` / 空 Cursor 并标记。
4. 专辑 / 艺术家聚合：按 album、artist 分组（folder 分组已完成），供 C 的专辑、艺术家视图消费（界面归 C）。
