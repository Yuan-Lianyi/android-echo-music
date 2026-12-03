package com.example.android_echo_music.data.local

import com.example.android_echo_music.data.download.MusicDownloadRepository
import com.example.android_echo_music.data.model.LocalSong

/**
 * 网络下载目录对应的本地数据源（[C] 维护）。
 *
 * 下载完成的歌曲以 [LocalSong] 形式并入本地曲库，`folder` 固定为「我的下载」，
 * 本地音乐页会自动把它渲染成一个独立文件夹。
 */
class DownloadedMusicDataSource(
    private val downloadRepository: MusicDownloadRepository
) : LocalMusicDataSource {

    override suspend fun scanSongs(): List<LocalSong> = downloadRepository.scanSongs()
}