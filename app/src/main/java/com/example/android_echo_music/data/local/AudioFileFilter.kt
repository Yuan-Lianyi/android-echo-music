package com.example.android_echo_music.data.local

/**
 * 音频文件过滤规则。
 *
 * 抽成纯 Kotlin 类，便于在没有真机或模拟器的情况下做单元测试。
 */
class AudioFileFilter(
    private val minDurationMs: Long = MIN_DURATION_MS
) {

    /**
     * 判断文件是否可能是音频。
     *
     * 优先信任 MIME；部分文档提供者可能不返回 MIME，此时使用扩展名兜底。
     */
    fun isAudio(mimeType: String?, displayName: String): Boolean {
        if (mimeType?.startsWith(AUDIO_MIME_PREFIX, ignoreCase = true) == true) {
            return true
        }
        val extension = displayName.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase()
        return extension in AUDIO_EXTENSIONS
    }

    /**
     * 判断时长是否满足要求。
     *
     * 时长读取失败时返回 0，为避免误删真实音频，0 时长先保留。
     */
    fun shouldKeep(durationMs: Long): Boolean {
        return durationMs <= 0L || durationMs >= minDurationMs
    }

    companion object {
        const val MIN_DURATION_MS = 30_000L
        private const val AUDIO_MIME_PREFIX = "audio/"
        private val AUDIO_EXTENSIONS = setOf(
            "mp3",
            "wav",
            "flac",
            "aac",
            "m4a",
            "ogg",
            "opus"
        )
    }
}
