package com.example.android_echo_music.data.remote

import com.example.android_echo_music.data.model.RemoteSong
import org.json.JSONObject
import java.io.IOException

/**
 * Jamendo tracks 接口的单首歌曲 DTO。
 */
data class JamendoTrackDto(
    val id: String,
    val name: String,
    val durationSeconds: Long,
    val artistName: String,
    val albumName: String,
    val audioUrl: String,
    val imageUrl: String?
) {

    fun toRemoteSong(): RemoteSong = RemoteSong(
        mediaId = RemoteSong.mediaIdOf(id),
        title = name.ifBlank { "未知歌曲" },
        artist = artistName.ifBlank { "未知艺术家" },
        album = albumName.ifBlank { "单曲" },
        durationMs = durationSeconds * 1_000L,
        mediaUri = audioUrl,
        albumArtUri = imageUrl?.takeIf { it.isNotBlank() },
        folder = "Jamendo"
    )

    companion object {

        /**
         * 解析 Jamendo JSON 响应。
         *
         * 响应头 headers.code 为 0 表示成功，歌曲列表位于 results 数组。
         */
        fun listFrom(json: String): List<JamendoTrackDto> {
            val root = JSONObject(json)
            val headers = root.optJSONObject("headers")
            val code = headers?.optInt("code", -1) ?: -1
            if (code != 0) {
                val message = headers?.optString("error_message").orEmpty()
                throw IOException("Jamendo API error: $message")
            }

            val results = root.optJSONArray("results") ?: return emptyList()
            return buildList {
                for (index in 0 until results.length()) {
                    val item = results.getJSONObject(index)
                    add(
                        JamendoTrackDto(
                            id = item.optString("id"),
                            name = item.optString("name"),
                            durationSeconds = item.optLong("duration"),
                            artistName = item.optString("artist_name"),
                            albumName = item.optString("album_name"),
                            audioUrl = item.optString("audio"),
                            imageUrl = item.optString("image").ifBlank {
                                item.optString("album_image").ifBlank { null }
                            }
                        )
                    )
                }
            }
        }
    }
}
