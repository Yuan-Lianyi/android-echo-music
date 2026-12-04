package com.example.android_echo_music.data.remote

import com.example.android_echo_music.BuildConfig
import com.example.android_echo_music.data.model.RemoteSong
import com.google.gson.JsonSyntaxException
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 基于 Jamendo Tracks 的远程音乐数据源。
 *
 * 请求方式对齐课程实验 8：Retrofit + Gson。
 * - 接口声明见 [JamendoApi]，参数用 `@Query`，URL 拼接与编码交给 Retrofit；
 * - 响应由 `converter-gson` 直接反序列化为 [JamendoResponse]；
 * - `suspend` 方法由 Retrofit 内部调度到 OkHttp 线程池，不再需要手写 `withContext(IO)`。
 *
 * 对上层保持原有契约：构造函数仍是无参，抛出的失败仍是 [IOException]，
 * 因此 [MusicRepositoryImpl] 与 UI 不需要任何改动。
 */
class JamendoRemoteMusicDataSource(
    private val api: JamendoApi = defaultJamendoApi()
) : RemoteMusicDataSource {

    override suspend fun fetchPage(page: Int, size: Int): List<RemoteSong> {
        if (page < 0 || size <= 0) return emptyList()
        return request {
            api.tracks(
                clientId = requireClientId(),
                offset = page * size,
                limit = size,
                audioFormat = AUDIO_FORMAT,
                imageSize = IMAGE_SIZE,
                type = TRACK_TYPE
            )
        }
    }

    override suspend fun searchSongs(
        keyword: String,
        page: Int,
        size: Int
    ): List<RemoteSong> {
        if (page < 0 || size <= 0) return emptyList()
        val query = keyword.trim()
        if (query.isEmpty()) return emptyList()
        // Jamendo 的 namesearch 要求值至少 2 字节：单个 ASCII 字符（如 "a"）会返回
        // code=3「minimum length ... is 2」，被上层当成网络失败。见 [nameSearchParam]。
        val nameSearch = nameSearchParam(query)
        return request {
            api.tracks(
                clientId = requireClientId(),
                offset = page * size,
                limit = size,
                audioFormat = AUDIO_FORMAT,
                imageSize = IMAGE_SIZE,
                type = TRACK_TYPE,
                nameSearch = nameSearch
            )
        }
    }

    /**
     * 统一异常翻译：Retrofit/OkHttp 抛出的框架异常收敛回原契约里的 [IOException]，
     * 使 `MusicRepositoryImpl` 与 ViewModel 的错误处理保持原样。
     */
    private suspend fun request(call: suspend () -> JamendoResponse): List<RemoteSong> =
        try {
            call().tracksOrThrow().map { it.toRemoteSong() }
        } catch (e: HttpException) {
            throw IOException("HTTP ${e.code()}", e)
        } catch (e: JsonSyntaxException) {
            throw IOException("Invalid Jamendo JSON: ${e.message}", e)
        }

    private fun requireClientId(): String {
        val clientId = BuildConfig.JAMENDO_CLIENT_ID
        check(clientId.isNotBlank()) { "JAMENDO_CLIENT_ID is missing" }
        return clientId
    }

    private companion object {
        const val AUDIO_FORMAT = "mp32"
        const val IMAGE_SIZE = 300
        const val TRACK_TYPE = "single albumtrack"
    }
}

private const val JAMENDO_BASE_URL = "https://api.jamendo.com/"
private const val TIMEOUT_SECONDS = 10L

/**
 * 构造 `namesearch` 参数。
 *
 * Jamendo 要求该值至少 2 字节，单字节查询（如 `a` / `1`）会直接返回业务错误；
 * 服务端的 `*` 是子串通配符，补一个 `*` 既满足长度校验，又不改变匹配语义
 * （实测 `namesearch=a*` 与 `namesearch=a` 命中同一批歌名）。
 */
internal fun nameSearchParam(query: String): String =
    if (query.toByteArray(Charsets.UTF_8).size < 2) "$query*" else query

/**
 * 默认 Retrofit 客户端：10s 连接 / 读取超时，Gson 作为转换器。
 *
 * 抽成顶层函数而不是写在类里，方便单元测试注入自定义 [JamendoApi] 实现。
 */
private fun defaultJamendoApi(): JamendoApi {
    val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    return Retrofit.Builder()
        .baseUrl(JAMENDO_BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(JamendoApi::class.java)
}
