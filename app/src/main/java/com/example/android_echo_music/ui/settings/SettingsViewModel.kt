package com.example.android_echo_music.ui.settings

import androidx.lifecycle.ViewModel
import com.example.android_echo_music.common.AppPreferences
import com.example.android_echo_music.common.ThemeMode
import com.example.android_echo_music.playback.PlayMode
import com.example.android_echo_music.playback.PlayerController
import com.example.android_echo_music.ui.theme.ThemeController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 设置页 ViewModel（[C] 维护）。
 *
 * W3 只负责 C 自己的两项设置：主题与默认播放模式。
 * 已授权文件夹管理依赖 B 的 `LocalFolderRepository`，等 B 合入后再接，
 * 当前不在这里伪造数据层接口。
 */
class SettingsViewModel(
    private val preferences: AppPreferences,
    private val playerController: PlayerController
) : ViewModel() {

    private val _themeMode = MutableStateFlow(preferences.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _defaultPlayMode = MutableStateFlow(readDefaultPlayMode())
    val defaultPlayMode: StateFlow<PlayMode> = _defaultPlayMode.asStateFlow()

    private val _dynamicColor = MutableStateFlow(preferences.dynamicColor)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    /** 主题立即生效并持久化，下次启动在 Application 里恢复。 */
    fun setThemeMode(mode: ThemeMode) {
        preferences.themeMode = mode
        _themeMode.value = mode
        ThemeController.apply(mode)
    }

    /** 动态取色开关：持久化后由 Activity recreate 重新套用主题覆盖层。 */
    fun setDynamicColor(enabled: Boolean) {
        preferences.dynamicColor = enabled
        _dynamicColor.value = enabled
    }

    /** 修改默认播放模式，同时应用到当前播放器。 */
    fun setDefaultPlayMode(mode: PlayMode) {
        preferences.defaultPlayModeName = mode.name
        _defaultPlayMode.value = mode
        playerController.setMode(mode)
    }

    private fun readDefaultPlayMode(): PlayMode = runCatching {
        PlayMode.valueOf(preferences.defaultPlayModeName)
    }.getOrDefault(PlayMode.SEQUENTIAL)
}