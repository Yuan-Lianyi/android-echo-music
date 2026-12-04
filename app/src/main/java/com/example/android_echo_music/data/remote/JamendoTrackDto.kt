package com.example.android_echo_music.data.remote

import androidx.annotation.Keep
import com.example.android_echo_music.data.model.RemoteSong
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.IOException

/**
 * Jamendo `tracks` 响应体：`headers` 为业务状态，`results` 为歌曲数组。
 *
 * 解析改由 Gson 完成（对齐课程实验 8）：字段名通过 [SerializedName] 映射，
 * 缺字段或显式 null 都会落成 Kotlin 的 null，再由各自模型统一兜底。
 * `@Keep` 保证 R8 压缩后字段名仍可被 Gson 反射读取。
 */
@Keep
data class JamendoResponse(
    @SerializedName("headers") val headers: JamendoHeaders? = null,
    @SerializedName("results") val results: List<JamendoTrackDto>? = null
) {

    /** 校验业务码并返回 DTO 列表；`headers.code != 0` 视为接口失败。 */
    fun tracksOrThrow(): List<JamendoTrackDto> {
        val code = headers?.code ?: -1
        if (code != 0) {
            throw IOException("Jamendo API error: ${headers?.errorMessage.orEmpty()}")
        }
        return results.orEmpty()
    }
}

@Keep
data class JamendoHeaders(
    @SerializedName("code") val code: Int? = null,
    @SerializedName("error_message") val errorMessage: String? = null
)

/**
 * Jamendo tracks 接口的单首歌曲 DTO。
 *
 * 全部字段可空：JSON 里缺字段和显式 null 都能安全落库，不会因为一条脏数据整页失败。
 */
@Keep
data class JamendoTrackDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("duration") val durationSeconds: Long? = null,
    @SerializedName("artist_name") val artistName: String? = null,
    @SerializedName("album_name") val albumName: String? = null,
    @SerializedName("audio") val audioUrl: String? = null,
    @SerializedName("image") val imageUrl: String? = null,
    @SerializedName("album_image") val albumImageUrl: String? = null,
    /** 官方下载地址：GET 直接返回 MP3 文件，无签名参数，比 `audio` 流地址稳定。 */
    @SerializedName("audiodownload") val audioDownloadUrl: String? = null,
    /** 版权方是否允许下载；false 时不应提供下载入口。 */
    @SerializedName("audiodownload_allowed") val audioDownloadAllowed: Boolean? = null
) {

    fun toRemoteSong(): RemoteSong {
        // 缺字段按允许处理（老响应兼容），显式 false 才视为禁止。
        val downloadAllowed = audioDownloadAllowed != false
        return RemoteSong(
            mediaId = RemoteSong.mediaIdOf(id.orEmpty()),
            title = name?.takeIf { it.isNotBlank() } ?: "未知歌曲",
            artist = artistName?.takeIf { it.isNotBlank() } ?: "未知艺术家",
            album = albumName?.takeIf { it.isNotBlank() } ?: "单曲",
            durationMs = (durationSeconds ?: 0L) * 1_000L,
            mediaUri = audioUrl.orEmpty(),
            albumArtUri = imageUrl?.takeIf { it.isNotBlank() }
                ?: albumImageUrl?.takeIf { it.isNotBlank() },
            folder = "Jamendo",
            downloadUri = audioDownloadUrl
                ?.takeIf { it.isNotBlank() }
                ?.takeIf { downloadAllowed },
            downloadAllowed = downloadAllowed
        )
    }

    companion object {

        /**
         * 解析完整 Jamendo 响应，返回歌曲列表。
         *
         * 保留该入口供 DTO 仪器测试与离线解析使用；运行时由 Retrofit 直接返回 [JamendoResponse]。
         */
        fun listFrom(json: String): List<JamendoTrackDto> {
            val response = Gson().fromJson(json, JamendoResponse::class.java)
                ?: throw IOException("Empty Jamendo response")
            return response.tracksOrThrow()
        }
    }
}
