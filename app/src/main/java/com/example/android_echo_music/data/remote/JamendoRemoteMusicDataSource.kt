package com.example.android_echo_music.data.remote

import com.example.android_echo_music.BuildConfig
import com.example.android_echo_music.data.model.RemoteSong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 基于 Jamendo Tracks 的远程音乐数据源。
 *
 * 不引入 Retrofit/OkHttp，先使用 Android 内置 HttpURLConnection，
 * 保持课程项目依赖简单。
 */
class JamendoRemoteMusicDataSource : RemoteMusicDataSource {

    override suspend fun fetchPage(page: Int, size: Int): List<RemoteSong> {
        if (page < 0 || size <= 0) return emptyList()
        return request(buildUrl(page, size, extraParams = emptyMap()))
    }

    override suspend fun searchSongs(
        keyword: String,
        page: Int,
        size: Int
    ): List<RemoteSong> {
        if (page < 0 || size <= 0) return emptyList()
        val trimmedKeyword = keyword.trim()
        if (trimmedKeyword.isEmpty()) return emptyList()
        // fuzzysearch 跨歌名 / 艺术家 / 专辑做模糊匹配，对应 F12 的数据侧能力
        return request(
            buildUrl(page, size, extraParams = mapOf("fuzzysearch" to trimmedKeyword))
        )
    }

    private suspend fun request(url: String): List<RemoteSong> =
        withContext(Dispatchers.IO) {
            if (BuildConfig.JAMENDO_CLIENT_ID.isBlank()) {
                throw IllegalStateException("JAMENDO_CLIENT_ID is missing")
            }

            val connection = (URL(url).openConnection() as HttpURLConnection)
                .apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/json")
                }

            try {
                if (connection.responseCode !in 200..299) {
                    throw IOException("HTTP ${connection.responseCode}")
                }
                val body = connection.inputStream.bufferedReader().readText()
                JamendoTrackDto.listFrom(body).map { it.toRemoteSong() }
            } finally {
                connection.disconnect()
            }
        }

    private fun buildUrl(
        page: Int,
        size: Int,
        extraParams: Map<String, String>
    ): String {
        val parameters = linkedMapOf(
            "client_id" to BuildConfig.JAMENDO_CLIENT_ID,
            "format" to "json",
            "offset" to (page * size).toString(),
            "limit" to size.toString(),
            "audioformat" to "mp32",
            "imagesize" to "300",
            "type" to "single albumtrack"
        )
        parameters.putAll(extraParams)
        return parameters.entries.joinToString(
            separator = "&",
            prefix = "$BASE_URL?"
        ) { entry ->
            val key = URLEncoder.encode(entry.key, Charsets.UTF_8.name())
            val value = URLEncoder.encode(entry.value, Charsets.UTF_8.name())
            "$key=$value"
        }
    }

    private companion object {
        const val BASE_URL = "https://api.jamendo.com/v3.0/tracks/"
    }
}
