package com.example.android_echo_music.data.remote

import androidx.core.net.toUri
import com.example.android_echo_music.BuildConfig
import com.example.android_echo_music.R
import com.example.android_echo_music.data.model.RemoteSong
import kotlinx.coroutines.delay

/**
 * 网络曲库演示数据源（[B] 维护，接入自建 Java 服务后删除）。
 *
 * 模拟服务端的分页行为（延迟 + 按页切片），因此首页可以按真实网络接口的方式开发：
 * 首屏 page = 0，滚动加载 page + 1。音频暂时复用内置示例音频，
 * 网络接通后只需把 [demoUri] 换成服务端返回的音频 URL。
 */
class FakeRemoteMusicDataSource : RemoteMusicDataSource {

    private val demoUri: String =
        "android.resource://${BuildConfig.APPLICATION_ID}/${R.raw.demo_tone}".toUri().toString()

    private val remoteSongs: List<RemoteSong> = listOf(
        remoteSong(1001, "晚风电台", "林间乐队", "城市回声"),
        remoteSong(1002, "城市霓虹", "North Light", "Slow Motion"),
        remoteSong(1003, "云端漫步", "纸飞机", "纸飞机"),
        remoteSong(1004, "落日飞车", "陈小满", "雨停之前"),
        remoteSong(1005, "星河入梦", "林间乐队", "城市回声"),
        remoteSong(1006, "清晨的第一班地铁", "North Light", "Slow Motion"),
        remoteSong(1007, "橘子汽水", "纸飞机", "纸飞机"),
        remoteSong(1008, "远方来信", "陈小满", "雨停之前"),
        remoteSong(1009, "月光便利店", "林间乐队", "城市回声"),
        remoteSong(1010, "第七个夏天", "North Light", "Slow Motion")
    )

    override suspend fun fetchPage(page: Int, size: Int): List<RemoteSong> {
        if (page < 0 || size <= 0) return emptyList()
        delay(NETWORK_DELAY_MS)
        val from = page * size
        if (from >= remoteSongs.size) return emptyList()
        val to = minOf(from + size, remoteSongs.size)
        return remoteSongs.subList(from, to)
    }

    private fun remoteSong(
        serverId: Int,
        title: String,
        artist: String,
        album: String
    ): RemoteSong = RemoteSong(
        mediaId = RemoteSong.mediaIdOf(serverId.toString()),
        title = title,
        artist = artist,
        album = album,
        durationMs = DEMO_DURATION_MS,
        mediaUri = demoUri,
        albumArtUri = null,
        folder = "/网络推荐"
    )

    private companion object {
        const val DEMO_DURATION_MS = 8_000L

        /** 模拟一次网络往返，让首页能真实呈现 loading 状态。 */
        const val NETWORK_DELAY_MS = 500L
    }
}