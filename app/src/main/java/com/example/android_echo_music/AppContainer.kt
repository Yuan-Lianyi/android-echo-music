package com.example.android_echo_music

import android.content.Context
import com.example.android_echo_music.common.AppPreferences
import com.example.android_echo_music.data.db.EchoMusicDatabase
import com.example.android_echo_music.data.download.MusicDownloadRepository
import com.example.android_echo_music.data.local.CompositeLocalMusicDataSource
import com.example.android_echo_music.data.local.DownloadedMusicDataSource
import com.example.android_echo_music.data.local.FolderPermissionManager
import com.example.android_echo_music.data.local.SafLocalMusicDataSource
import com.example.android_echo_music.data.remote.JamendoRemoteMusicDataSource
import com.example.android_echo_music.data.repository.MusicRepository
import com.example.android_echo_music.data.repository.MusicRepositoryImpl
import com.example.android_echo_music.data.repository.PlaylistRepository
import com.example.android_echo_music.data.repository.PlaylistRepositoryImpl
import com.example.android_echo_music.data.repository.ScanFolderRepository
import com.example.android_echo_music.data.repository.ScanFolderRepositoryImpl
import com.example.android_echo_music.playback.PlayerController
import com.example.android_echo_music.playback.createPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 手写依赖容器（不引入 Hilt）。
 *
 * 数据层已按 ADR 0001 拆成本地 / 网络两个数据源：本地接 SAF，远程接 Jamendo；
 * [appPreferences] 是 C 的主题 / 默认播放模式偏好；
 * [playlistRepository] 提供 Room 歌单、收藏和播放历史；
 * [playerController] 是 A 的 MediaSession 封装。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** 下载等长任务使用应用级作用域，离开页面不会被取消。 */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: EchoMusicDatabase by lazy {
        EchoMusicDatabase.getInstance(appContext)
    }

    /** 主题 / 默认播放模式等轻量偏好（C 维护）。 */
    val appPreferences: AppPreferences = AppPreferences(appContext)

    val scanFolderRepository: ScanFolderRepository by lazy {
        ScanFolderRepositoryImpl(database.scanFolderDao())
    }

    val folderPermissionManager: FolderPermissionManager by lazy {
        FolderPermissionManager(appContext)
    }

    /** 网络歌曲下载：完成后刷新本地曲库，让「我的下载」文件夹立即出现。 */
    val downloadRepository: MusicDownloadRepository by lazy {
        MusicDownloadRepository(appContext, appScope) {
            appScope.launch { musicRepository.refreshLocalSongs() }
        }
    }

    val musicRepository: MusicRepository by lazy {
        MusicRepositoryImpl(
            localDataSource = CompositeLocalMusicDataSource(
                sources = listOf(
                    SafLocalMusicDataSource(
                        context = appContext,
                        scanFolderRepository = scanFolderRepository
                    ),
                    DownloadedMusicDataSource(downloadRepository)
                )
            ),
            remoteDataSource = JamendoRemoteMusicDataSource()
        )
    }

    val playlistRepository: PlaylistRepository by lazy {
        PlaylistRepositoryImpl(database)
    }

    val playerController: PlayerController by lazy {
        createPlayerController(appContext)
    }

    init {
        // 启动即建立 MediaController 连接（约 100ms），避免首次点击时播放请求被丢弃
        playerController
    }
}