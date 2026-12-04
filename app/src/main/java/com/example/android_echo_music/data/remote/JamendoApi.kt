package com.example.android_echo_music.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Jamendo Tracks 的 Retrofit 声明式接口（对齐课程实验 8 的网络访问方式）。
 *
 * 参数通过 [Query] 声明，URL 编码、拼接、超时与连接复用都由 Retrofit / OkHttp 负责，
 * 调用方不再手写 `URLEncoder` 和 `HttpURLConnection`。
 */
interface JamendoApi {

    /**
     * 拉取一页歌曲。
     *
     * @param offset 偏移量，等于 `page * size`（Jamendo 用偏移量而非页码分页）。
     * @param nameSearch 非空时按歌名检索（`namesearch`），只匹配曲目名，不搜艺术家 / 专辑 / 标签。
     *   注意该参数服务端要求至少 2 字节，单字符查询需由调用方补齐（见 `nameSearchParam`）。
     */
    @GET("v3.0/tracks/")
    suspend fun tracks(
        @Query("client_id") clientId: String,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
        @Query("audioformat") audioFormat: String,
        @Query("imagesize") imageSize: Int,
        @Query("type") type: String,
        @Query("namesearch") nameSearch: String? = null
    ): JamendoResponse
}
