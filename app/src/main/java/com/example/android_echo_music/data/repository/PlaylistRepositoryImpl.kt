package com.example.android_echo_music.data.repository

import com.example.android_echo_music.data.db.EchoMusicDatabase
import com.example.android_echo_music.data.db.dao.FavoriteDao
import com.example.android_echo_music.data.db.dao.PlayHistoryDao
import com.example.android_echo_music.data.db.dao.PlaylistDao
import com.example.android_echo_music.data.db.entity.FavoriteEntity
import com.example.android_echo_music.data.db.entity.PlaylistEntity
import com.example.android_echo_music.data.model.Favorite
import com.example.android_echo_music.data.model.MusicSource
import com.example.android_echo_music.data.model.PlayHistory
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.data.model.Playlist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * 基于 Room 的歌单、收藏和播放历史实现。
 *
 * Room 只存 `mediaId + source`，歌曲详情由 UI 层与 [MusicRepository] 合并。
 */
class PlaylistRepositoryImpl(
    private val database: EchoMusicDatabase,
    private val playlistDao: PlaylistDao = database.playlistDao(),
    private val favoriteDao: FavoriteDao = database.favoriteDao(),
    private val playHistoryDao: PlayHistoryDao = database.playHistoryDao()
) : PlaylistRepository {

    override fun observePlaylists(): Flow<List<Playlist>> {
        return playlistDao.observePlaylistsWithSongCount().map { rows ->
            rows.map { row ->
                row.playlist.toDomain(songCount = row.songCount)
            }
        }
    }

    override fun observePlaylist(playlistId: Long): Flow<Playlist?> {
        return combine(
            playlistDao.observePlaylistById(playlistId),
            playlistDao.observeSongCount(playlistId)
        ) { playlist, songCount ->
            playlist?.toDomain(songCount)
        }
    }

    override suspend fun createPlaylist(name: String, now: Long): Long {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "歌单名称不能为空" }
        return playlistDao.insertPlaylist(
            PlaylistEntity(
                name = normalizedName,
                createdAt = now
            )
        )
    }

    override suspend fun renamePlaylist(playlistId: Long, name: String) {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "歌单名称不能为空" }
        val updatedRows = playlistDao.renamePlaylist(playlistId, normalizedName)
        require(updatedRows > 0) { "歌单不存在：$playlistId" }
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylistById(playlistId)
    }

    override fun observePlaylistSongIds(playlistId: Long): Flow<List<String>> {
        return playlistDao.observeSongIds(playlistId)
    }

    override suspend fun addSongToPlaylist(
        playlistId: Long,
        mediaId: String,
        source: MusicSource
    ) {
        playlistDao.addSongToPlaylist(playlistId, mediaId, source.name)
    }

    override suspend fun removeSongFromPlaylist(playlistId: Long, mediaId: String) {
        playlistDao.removeSong(playlistId, mediaId)
    }

    override fun observeFavoriteMediaIds(): Flow<List<String>> {
        return favoriteDao.observeFavoriteMediaIds()
    }

    override fun observeFavoriteSongs(): Flow<List<Playable>> {
        return favoriteDao.observeFavorites().map { entities -> entities.map { it.toFavorite() } }
    }

    override fun observeIsFavorite(mediaId: String): Flow<Boolean> {
        return favoriteDao.observeIsFavorite(mediaId)
    }

    override suspend fun setFavorite(song: Playable, favorite: Boolean, now: Long) {
        if (favorite) {
            favoriteDao.upsert(song.toFavoriteEntity(now))
        } else {
            favoriteDao.delete(song.mediaId)
        }
    }

    override suspend fun toggleFavorite(song: Playable) {
        favoriteDao.toggle(
            song.toFavoriteEntity(now = System.currentTimeMillis())
        )
    }

    override fun observePlayHistory(): Flow<List<PlayHistory>> {
        return playHistoryDao.observeHistory().map { entities ->
            entities.map { entity ->
                PlayHistory(
                    mediaId = entity.mediaId,
                    source = entity.source.toMusicSource(),
                    playedAt = entity.playedAt,
                    playCount = entity.playCount
                )
            }
        }
    }

    override suspend fun recordPlay(mediaId: String, source: MusicSource, playedAt: Long) {
        playHistoryDao.upsertPlay(mediaId, source.name, playedAt)
    }

    override suspend fun clearPlayHistory() {
        playHistoryDao.clearHistory()
    }

    private fun PlaylistEntity.toDomain(songCount: Int): Playlist {
        return Playlist(
            id = id,
            name = name,
            coverUri = coverUri,
            createdAt = createdAt,
            songCount = songCount
        )
    }

    private fun Playable.toFavoriteEntity(now: Long): FavoriteEntity = FavoriteEntity(
        mediaId = mediaId,
        source = source.name,
        createdAt = now,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        mediaUri = mediaUri,
        albumArtUri = albumArtUri,
        folder = folder
    )

    /** 旧版本收藏没有元数据，标题留空交给 FavoritesViewModel 用缓存回填。 */
    private fun FavoriteEntity.toFavorite(): Favorite = Favorite(
        mediaId = mediaId,
        source = source.toMusicSource(),
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        mediaUri = mediaUri,
        albumArtUri = albumArtUri,
        folder = folder,
        createdAt = createdAt
    )

    /** 历史数据里出现未知来源时按本地处理，避免一处脏数据导致页面崩溃。 */
    private fun String.toMusicSource(): MusicSource =
        MusicSource.values().firstOrNull { it.name == this } ?: MusicSource.LOCAL
}