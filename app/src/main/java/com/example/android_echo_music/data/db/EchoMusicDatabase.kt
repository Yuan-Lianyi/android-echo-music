package com.example.android_echo_music.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.android_echo_music.data.db.dao.FavoriteDao
import com.example.android_echo_music.data.db.dao.PlayHistoryDao
import com.example.android_echo_music.data.db.dao.PlaylistDao
import com.example.android_echo_music.data.db.dao.ScanFolderDao
import com.example.android_echo_music.data.db.entity.FavoriteEntity
import com.example.android_echo_music.data.db.entity.PlayHistoryEntity
import com.example.android_echo_music.data.db.entity.PlaylistEntity
import com.example.android_echo_music.data.db.entity.PlaylistSongEntity
import com.example.android_echo_music.data.db.entity.ScanFolderEntity

/**
 * 应用唯一的 Room 数据库。
 *
 * 这里只保存用户产生的数据（授权文件夹、歌单、歌单关联、收藏、播放历史）；
 * 歌曲元数据和音频文件本身不入库，本地实时扫描、网络实时请求。
 *
 * v2 起歌曲统一用 `mediaId + source` 标识；v3 给 `favorite` 表补歌曲元数据；
 * v4 曾短暂加入 `liked_song`，v5 按需求回退为只保留「收藏」，迁移中删除该表。
 */
@Database(
    entities = [
        ScanFolderEntity::class,
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        FavoriteEntity::class,
        PlayHistoryEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class EchoMusicDatabase : RoomDatabase() {

    abstract fun scanFolderDao(): ScanFolderDao

    abstract fun playlistDao(): PlaylistDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun playHistoryDao(): PlayHistoryDao

    companion object {
        private const val DATABASE_NAME = "echo_music.db"

        @Volatile
        private var instance: EchoMusicDatabase? = null

        fun getInstance(context: Context): EchoMusicDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    EchoMusicDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(
                        EchoMusicMigrations.MIGRATION_1_2,
                        EchoMusicMigrations.MIGRATION_2_3,
                        EchoMusicMigrations.MIGRATION_3_4,
                        EchoMusicMigrations.MIGRATION_4_5
                    )
                    .build()
                    .also { database ->
                        instance = database
                    }
            }
        }
    }
}