package com.example.android_echo_music.common

import android.content.Context
import androidx.core.content.edit

/**
 * 轻量偏好存储（[C] 维护）。
 *
 * W3 只存主题与默认播放模式，用 SharedPreferences 足够；
 * 播放模式以枚举名保存，避免 common 包反向依赖 playback 包。
 */
class AppPreferences(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        FILE_NAME,
        Context.MODE_PRIVATE
    )

    var themeMode: ThemeMode
        get() = preferences.getString(KEY_THEME, null)
            ?.let { saved -> ThemeMode.entries.firstOrNull { it.name == saved } }
            ?: ThemeMode.FOLLOW_SYSTEM
        set(value) {
            preferences.edit { putString(KEY_THEME, value.name) }
        }

    /** 默认播放模式名（`SEQUENTIAL` / `REPEAT_ONE` / `SHUFFLE`）。 */
    var defaultPlayModeName: String
        get() = preferences.getString(KEY_DEFAULT_PLAY_MODE, DEFAULT_PLAY_MODE)
            ?: DEFAULT_PLAY_MODE
        set(value) {
            preferences.edit { putString(KEY_DEFAULT_PLAY_MODE, value) }
        }

    /**
     * Android 12+ 动态取色开关（W4）。
     *
     * 默认关闭，保证浅色 / 深色下的品牌色一致；开启后由系统壁纸取色覆盖品牌色。
     * 低版本系统读取该值也没有副作用，只是不生效。
     */
    var dynamicColor: Boolean
        get() = preferences.getBoolean(KEY_DYNAMIC_COLOR, false)
        set(value) {
            preferences.edit { putBoolean(KEY_DYNAMIC_COLOR, value) }
        }

    private companion object {
        const val FILE_NAME = "echo_music_preferences"
        const val KEY_THEME = "theme_mode"
        const val KEY_DEFAULT_PLAY_MODE = "default_play_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
        const val DEFAULT_PLAY_MODE = "SEQUENTIAL"
    }
}