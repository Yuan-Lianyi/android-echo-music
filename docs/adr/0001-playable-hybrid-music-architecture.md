# ADR 0001：采用 Playable 混合音乐架构

- 状态：Accepted
- 日期：2026-11-30
- 负责人：B 发起，A/C 共同评审
- 相关文档：`DEVELOPMENT.md`、`DATA_LAYER.md`、`PROJECT_STRUCTURE.md`

## 1. 背景

初始方案将 Echo Music 定位为离线优先的本地音乐播放器，通过 `MediaStore` 全量扫描设备音频，公共模型 `Song` 使用 `Long` 类型 ID，`PlayerController` 也只接受 `Song`。

当前需求发生两点变化：

1. 本地歌曲不再自动全量扫描，由用户主动选择允许扫描的文件夹。
2. 首页歌曲通过网络服务加载，模拟在线音乐应用的网络曲库；在没有合适公开 API 时，由项目自建简单 Java 服务。

继续使用 `Song(Long id)` 会带来以下问题：

- SAF 选择的是文档 URI，不一定存在稳定的 MediaStore 数字 ID。
- 网络歌曲通常使用字符串 ID，负数 Long ID 只是临时规避，不是长期契约。
- 播放层和 Room 无法从 ID 上可靠区分本地歌曲与远程歌曲。
- 后续接入第三方公开 API 时，不同来源的 ID 规则可能冲突。

## 2. 决策

引入统一播放契约 `Playable`，使用字符串 `mediaId` 表达全局唯一标识，并显式区分歌曲来源。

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

data class LocalSong(
    override val mediaId: String,
    override val title: String,
    override val artist: String,
    override val album: String,
    override val durationMs: Long,
    override val mediaUri: String,
    override val albumArtUri: String?,
    override val folder: String
) : Playable {
    override val source: MusicSource = MusicSource.LOCAL
}

data class RemoteSong(
    override val mediaId: String,
    override val title: String,
    override val artist: String,
    override val album: String,
    override val durationMs: Long,
    override val mediaUri: String,
    override val albumArtUri: String?,
    override val folder: String
) : Playable {
    override val source: MusicSource = MusicSource.REMOTE
}
```

ID 规则：

- 本地歌曲：`local:<documentId>`。
- 网络歌曲：`remote:<serverSongId>`。
- Media3 的 `MediaItem.mediaId` 直接使用 `Playable.mediaId`。

## 3. 本地数据来源

本地歌曲采用 SAF 文件夹授权：

- 使用 `ACTION_OPEN_DOCUMENT_TREE` 让用户选择目录。
- 通过 `takePersistableUriPermission` 持久化只读 URI 授权。
- Room 新增 `scan_folder` 表，记录 tree URI、显示名、选择时间和最近扫描时间。
- 使用 `DocumentsContract` 递归列出所选目录中的音频文件。
- 使用 `MediaMetadataRetriever` 补充时长、艺术家、专辑等元数据。
- App 不复制、不迁移、不入库音频文件，只保存授权 URI 和用户产生的数据。

## 4. 网络数据来源

第一版优先自建 Java 服务，以保证课程演示数据、封面和音频地址可控：

- 服务端建议使用 Spring Boot。
- 第一版使用静态 JSON、静态音频和静态封面，不强制引入 MySQL。
- Android 侧通过 Retrofit/OkHttp 请求服务，DTO 映射为 `RemoteSong`。
- 后续需要后台管理或动态维护曲库时，再引入 MySQL。
- 若后续接入 Jamendo 等公开 API，也通过 RemoteMusicDataSource 适配为 `RemoteSong`。

## 5. 对播放层和 Room 的影响

### 播放层

`PlayerController`、`PlaybackState` 和播放队列统一改为 `Playable`：

```kotlin
interface PlayerController {
    val state: StateFlow<PlaybackState>
    fun play(playable: Playable, queue: List<Playable>)
    fun toggle()
    fun next()
    fun previous()
    fun seekTo(ms: Long)
    fun setMode(mode: PlayMode)
}
```

### Room

用户数据表不再只保存 `Long songId`，改为保存：

- `mediaId: String`
- `source: String`

`playlist_song`、`favorite`、`play_history` 均需要通过数据库迁移升级。Room 不保存音频文件，也不长期冗余完整歌曲元数据。

## 6. 备选方案

### 复用 Song，网络歌曲使用负数 ID

优点是改动小、能快速让现有 UI 和播放器运行。

缺点是 Long ID 无法自然表达 SAF 文档和第三方字符串 ID，来源判断也容易分散到业务代码中，因此不作为长期方案。

### 继续使用 MediaStore 全量扫描

优点是元数据读取快、实现简单。

缺点是违背“用户主动选择文件夹”的需求，也不符合权限最小化原则。

### 非官方抓取 QQ 音乐

不采用。该方式存在版权、接口稳定性和反爬风险，不适合课程项目。

## 7. 实施顺序

1. 新增 `MusicSource`、`Playable`、`LocalSong`、`RemoteSong`，更新播放契约。
2. 新增 `scan_folder` 表与 SAF 文件夹扫描能力。
3. 新增 RemoteMusicDataSource、DTO 和网络权限，接入自建 Java 服务。
4. 升级 Room 用户数据表并编写迁移。
5. UI 列表、播放页、歌单、收藏和搜索统一改为 `Playable`。

## 8. 结果

采用该方案后，本地与网络歌曲可以共享播放、队列、歌单、收藏和历史能力，同时保留不同数据来源的边界。短期会增加 A/B/C 的同步改造量，但可以避免负数 ID、来源判断和多平台 ID 冲突等后续问题。
