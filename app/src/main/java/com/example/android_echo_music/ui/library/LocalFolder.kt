package com.example.android_echo_music.ui.library

import com.example.android_echo_music.data.model.Playable

/**
 * 本地音乐页的文件夹分组（[C] 维护）。
 *
 * [name] 是扫描时拼出的相对路径（根文件夹名 / 子文件夹 / …），
 * 同一个文件夹扫描出的歌曲始终落在同一个分组里。
 */
data class LocalFolder(
    val name: String,
    val songs: List<Playable>
)