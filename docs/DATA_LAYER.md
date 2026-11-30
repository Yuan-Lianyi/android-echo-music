# 数据层说明（B 维护）

> 范围：SAF 文件夹扫描、网络歌曲数据源、Room 数据库、Repository 边界与数据库迁移。
> 架构决策：见 [ADR 0001](adr/0001-playable-hybrid-music-architecture.md)。
> 当前代码状态：Room v2 已合入；`Playable`、`scan_folder`、v1 → v2 迁移与本地 / 网络数据源拆分已落地。
> SAF 扫描与 Retrofit 远程实现仍待接入，当前由 `FakeLocalMusicDataSource`、`FakeRemoteMusicDataSource` 提供演示数据。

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

- 来源：自建 Java 服务，第一版建议使用 Spring Boot。
- 服务端第一版使用静态 JSON、静态音频和静态封面，不强制引入 MySQL。
- Android 侧通过 Retrofit/OkHttp 请求接口，并将 DTO 映射为 `RemoteSong`。
- 播放时使用服务端返回的音频 URL，由 ExoPlayer 流式播放。
- 后续接入 Jamendo 等公开 API 时，也通过 RemoteMusicDataSource 统一适配。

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

### 3.4 `favorite`：收藏

| 字段 | 类型 | 说明 |
|---|---|---|
| `mediaId` | TEXT PK | `Playable.mediaId` |
| `source` | TEXT NOT NULL | `LOCAL` 或 `REMOTE` |
| `createdAt` | INTEGER NOT NULL | 收藏时间 |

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

当前：

- `LocalMusicDataSource`：本地扫描契约，只返回 `LocalSong`。
- `FakeLocalMusicDataSource`：演示数据，SAF 实现完成后删除。

待新增：

- `FolderPicker`：封装 SAF 文件夹选择与持久化授权。
- `SafMusicSource`：封装 `DocumentsContract` 递归扫描，实现 `LocalMusicDataSource`。
- `AudioMetadataReader`：基于 `MediaMetadataRetriever` 读取元数据。
- `AudioFileFilter`：封装 MIME、扩展名、时长等过滤规则。

### 4.2 网络数据源

当前：

- `RemoteMusicDataSource`：网络分页契约，只返回 `RemoteSong`。
- `FakeRemoteMusicDataSource`：模拟服务端分页与网络延迟，接入真实服务后删除。

待新增：

- `RemoteMusicApi`：Retrofit 接口定义。
- `RemoteSongDto`：服务端返回对象。
- `RemoteMusicDataSource` 的 Retrofit 实现：分页、搜索、DTO 到 `RemoteSong` 的映射。
- `ServerConfig`：集中管理 Base URL、超时时间和分页大小。

### 4.3 Repository

目标 `MusicRepository` 负责聚合本地与网络数据：

```kotlin
interface MusicRepository {
    fun observeLocalSongs(): Flow<List<Playable>>
    fun observeRemoteSongs(): Flow<List<Playable>>
    suspend fun refreshLocalSongs(): Int
    suspend fun refreshRemoteSongs(page: Int, size: Int): List<Playable>
    fun searchLocal(keyword: String): Flow<List<Playable>>
}
```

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

- 当前已合入版本：`2`。
- Room schema 已导出到 `app/schemas/.../1.json` 与 `2.json`。

从 v1 到 v2 的变化（已通过 `EchoMusicMigrations.MIGRATION_1_2` 实现）：

1. 新增 `scan_folder` 表。
2. `playlist_song`、`favorite`、`play_history` 的 `songId: Long` 改为 `mediaId: String`，并新增 `source: String`。
3. 旧数据按 `local:<songId>`、`source = 'LOCAL'` 迁移，不丢歌单 / 收藏 / 历史。
4. 调整索引和联合主键（`playlist_song` 使用 `(playlistId, mediaId)`）。

迁移通过显式 SQL 完成，不使用 `fallbackToDestructiveMigration`；后续表结构变化继续递增版本并提交 schema。

## 8. B 的后续顺序

1. 新增 `AudioFileFilter` 和纯 JVM 单元测试。
2. 新增 SAF 文件夹选择、持久化授权和 `scan_folder` 表的读写。
3. 实现 `SafMusicSource` 与元数据读取，替换 `FakeLocalMusicDataSource`。
4. 新增网络权限、Retrofit/OkHttp 依赖和 DTO。
5. 搭建 Spring Boot 模拟服务，提供分页歌曲接口和示例音频。
6. 用 Retrofit 实现替换 `FakeRemoteMusicDataSource`。
7. 收藏、历史和搜索统一改为 `Playable` 后接入 UI（数据契约已就绪）。
