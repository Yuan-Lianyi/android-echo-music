package com.example.android_echo_music.ui.theme

import android.app.Activity
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.example.android_echo_music.common.ThemeMode
import com.google.android.material.color.DynamicColors

/** 把 [ThemeMode] 和动态取色落到 Activity 主题上（[C] 维护）。 */
object ThemeController {

    fun apply(mode: ThemeMode) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                ThemeMode.FOLLOW_SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            }
        )
    }

    /** 当前设备是否支持 Material You 动态取色（Android 12+ 且厂商实现可用）。 */
    fun isDynamicColorAvailable(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && DynamicColors.isDynamicColorAvailable()

    /**
     * 在 Activity 创建视图前套用动态取色主题覆盖层。
     *
     * 必须在 `super.onCreate` 之前调用：Material 的 ThemeOverlay 通过
     * `Theme.applyStyle` 生效，晚于布局加载就有页面元素拿不到新颜色。
     * 关闭开关时什么都不做，页面回到 themes.xml 里的品牌色。
     */
    fun applyDynamicColor(activity: Activity, enabled: Boolean) {
        if (!enabled || !isDynamicColorAvailable()) return
        DynamicColors.applyToActivityIfAvailable(activity)
    }
}