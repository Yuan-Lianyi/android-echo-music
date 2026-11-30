package com.example.android_echo_music.data.local

import androidx.core.net.toUri
import com.example.android_echo_music.BuildConfig
import com.example.android_echo_music.R
import com.example.android_echo_music.data.model.LocalSong
import kotlinx.coroutines.delay

/**
 * 本地歌曲演示数据源（[B] 维护，SAF 实现完成后删除）。
 *
 * 所有条目都指向内置 `res/raw/demo_tone.wav`，保证「本地列表 → 播放页 → 出声」可用。
 * `mediaId` 仍按 ADR 的 `local:<documentId>` 规则生成，文档 ID 用演示 ID 占位。
 */
class FakeLocalMusicDataSource : LocalMusicDataSource {

    private val demoUri: String =
        "android.resource://${BuildConfig.APPLICATION_ID}/${R.raw.demo_tone}".toUri().toString()

    private val demoSongs: List<LocalSong> = listOf(
        localSong(1, "Demo Tone", "Echo Music", "示例音频"),
        localSong(2, "夜行列车", "林间乐队", "城市回声"),
        localSong(3, "海边的信号", "林间乐队", "城市回声"),
        localSong(4, "无人的楼梯", "纸飞机", "纸飞机"),
        localSong(5, "夏日回声", "纸飞机", "纸飞机"),
        localSong(6, "Slow Motion", "North Light", "Slow Motion"),
        localSong(7, "雨停之前", "陈小满", "雨停之前"),
        localSong(8, "Midnight Walk", "North Light", "Slow Motion")
    )

    override suspend fun scanSongs(): List<LocalSong> {
        delay(SCAN_DELAY_MS)
        return demoSongs
    }

    private fun localSong(
        documentId: Int,
        title: String,
        artist: String,
        album: String
    ): LocalSong = LocalSong(
        mediaId = LocalSong.mediaIdOf("demo-$documentId"),
        title = title,
        artist = artist,
        album = album,
        // 统一按示例音频时长填写，避免列表时长与播放页进度不一致
        durationMs = DEMO_DURATION_MS,
        mediaUri = demoUri,
        folder = "/Music/Demo"
    )

    private companion object {
        const val DEMO_DURATION_MS = 8_000L
        const val SCAN_DELAY_MS = 150L
    }
}