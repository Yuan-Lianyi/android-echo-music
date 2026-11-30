package com.example.android_echo_music.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 收藏表：一行代表一首被收藏的歌曲。
 *
 * 歌曲用 `mediaId + source` 标识（ADR 0001），歌曲详情仍由 MusicRepository 实时提供。
 */
@Entity(tableName = "favorite")
data class FavoriteEntity(
    @PrimaryKey val mediaId: String,
    /** `MusicSource.name`：`LOCAL` 或 `REMOTE`。 */
    val source: String,
    val createdAt: Long
)