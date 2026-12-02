package com.example.android_echo_music

import android.app.Application
import com.example.android_echo_music.ui.theme.ThemeController

/**
 * 进程入口：初始化容器，并在任何 Activity 创建前应用持久化主题。
 *
 * 默认播放模式的启动恢复需要 A 在 MediaController 连接完成后回调
 * `PlayerController.setMode`；当前 A 的 W3 播放改动未合入，因此这里暂不调用，
 * 避免在控制器尚未连接时静默失效（设置页内的修改仍会立即生效）。
 */
class EchoMusicApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ThemeController.apply(container.appPreferences.themeMode)
    }
}