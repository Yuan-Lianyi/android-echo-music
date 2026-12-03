package com.example.android_echo_music.data.remote

import android.util.Log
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
        // Jamendo tracks 的自由文本检索参数是 search，会同时匹配歌名 / 专辑 / 艺术家 / 标签；
        // 注意没有 fuzzysearch 参数（fuzzytags 只用于标签），传错会退化成默认热门列表。
        return request(
            buildUrl(page, size, extraParams = mapOf("search" to trimmedKeyword))
        )
    }

    private suspend fun request(url: String): List<RemoteSong> =
        withContext(Dispatchers.IO) {
            if (BuildConfig.JAMENDO_CLIENT_ID.isBlank()) {
                val error = IllegalStateException(
                    "JAMENDO_CLIENT_ID is missing：local.properties 未配置或未重新构建"
                )
                Log.e(TAG, "request failed: url=$url", error)
                throw error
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
                    val body = connection.errorStream?.bufferedReader()?.use { it.readText() }
                        .orEmpty()
                        .take(300)
                    throw IOException("HTTP ${connection.responseCode} $body")
                }
                val body = connection.inputStream.bufferedReader().readText()
                JamendoTrackDto.listFrom(body).map { it.toRemoteSong() }
            } catch (e: Exception) {
                // 首页只显示统一错误态，这里把真实原因打进 logcat，便于定位
                Log.e(TAG, "request failed: url=$url", e)
                throw e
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
        const val TAG = "JamendoRemote"
        const val BASE_URL = "https://api.jamendo.com/v3.0/tracks/"
    }
}
