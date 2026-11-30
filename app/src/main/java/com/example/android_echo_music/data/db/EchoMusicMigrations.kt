package com.example.android_echo_music.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room 迁移脚本（[B] 维护）。
 *
 * v1 → v2 对应 ADR 0001：用户数据表从 `Long songId` 改为 `mediaId + source`，
 * 并新增 `scan_folder` 表。v1 里的整数 ID 按 `local:<songId>` 迁移，
 * 来源标记为 `LOCAL`，保证旧歌单/收藏/历史数据不丢失。
 */
object EchoMusicMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            createScanFolderTable(db)
            migratePlaylistSong(db)
            migrateFavorite(db)
            migratePlayHistory(db)
        }
    }

    private fun createScanFolderTable(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `scan_folder` (
                `treeUri` TEXT NOT NULL,
                `displayName` TEXT NOT NULL,
                `selectedAt` INTEGER NOT NULL,
                `lastScannedAt` INTEGER,
                PRIMARY KEY(`treeUri`)
            )
            """.trimIndent()
        )
    }

    private fun migratePlaylistSong(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `playlist_song_new` (
                `playlistId` INTEGER NOT NULL,
                `mediaId` TEXT NOT NULL,
                `source` TEXT NOT NULL,
                `orderIndex` INTEGER NOT NULL,
                PRIMARY KEY(`playlistId`, `mediaId`),
                FOREIGN KEY(`playlistId`) REFERENCES `playlist`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `playlist_song_new` (`playlistId`, `mediaId`, `source`, `orderIndex`)
            SELECT `playlistId`, 'local:' || `songId`, 'LOCAL', `orderIndex`
            FROM `playlist_song`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE `playlist_song`")
        db.execSQL("ALTER TABLE `playlist_song_new` RENAME TO `playlist_song`")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_playlist_song_playlistId_orderIndex` " +
                "ON `playlist_song` (`playlistId`, `orderIndex`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_playlist_song_mediaId` " +
                "ON `playlist_song` (`mediaId`)"
        )
    }

    private fun migrateFavorite(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `favorite_new` (
                `mediaId` TEXT NOT NULL,
                `source` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`mediaId`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `favorite_new` (`mediaId`, `source`, `createdAt`)
            SELECT 'local:' || `songId`, 'LOCAL', `createdAt`
            FROM `favorite`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE `favorite`")
        db.execSQL("ALTER TABLE `favorite_new` RENAME TO `favorite`")
    }

    private fun migratePlayHistory(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `play_history_new` (
                `mediaId` TEXT NOT NULL,
                `source` TEXT NOT NULL,
                `playedAt` INTEGER NOT NULL,
                `playCount` INTEGER NOT NULL,
                PRIMARY KEY(`mediaId`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `play_history_new` (`mediaId`, `source`, `playedAt`, `playCount`)
            SELECT 'local:' || `songId`, 'LOCAL', `playedAt`, `playCount`
            FROM `play_history`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE `play_history`")
        db.execSQL("ALTER TABLE `play_history_new` RENAME TO `play_history`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_play_history_playedAt` " +
                "ON `play_history` (`playedAt`)"
        )
    }
}