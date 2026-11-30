package com.example.android_echo_music.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * 歌单与歌曲的多对多关联表。
 *
 * 歌曲用 `mediaId + source` 标识（ADR 0001），既能指向 SAF 文档，也能指向网络歌曲；
 * 这两类歌曲都不是 Room 表，因此不能建歌曲外键。
 * 删除歌单时，关联记录通过外键级联删除。
 */
@Entity(
    tableName = "playlist_song",
    primaryKeys = ["playlistId", "mediaId"],
    indices = [
        Index(value = ["playlistId", "orderIndex"], unique = true),
        Index(value = ["mediaId"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val mediaId: String,
    /** `MusicSource.name`：`LOCAL` 或 `REMOTE`。 */
    val source: String,
    val orderIndex: Int
)