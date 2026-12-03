package com.example.android_echo_music.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 收藏表：一行代表一首被收藏的歌曲。
 *
 * v3 起除 `mediaId + source` 外同时保存歌曲元数据：搜索页收藏的网络歌曲可能不在
 * 首页缓存里，只存 ID 会导致「我的收藏」解析不到歌曲。元数据列对旧数据有默认值，
 * 旧收藏仍然可以通过本地 / 网络缓存回填展示。
 */
@Entity(tableName = "favorite")
data class FavoriteEntity(
    @PrimaryKey val mediaId: String,
    /** `MusicSource.name`：`LOCAL` 或 `REMOTE`。 */
    val source: String,
    val createdAt: Long,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0L,
    val mediaUri: String = "",
    val albumArtUri: String? = null,
    val folder: String = ""
)