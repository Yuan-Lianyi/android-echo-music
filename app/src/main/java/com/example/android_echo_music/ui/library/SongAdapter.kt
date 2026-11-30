package com.example.android_echo_music.ui.library

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.android_echo_music.R
import com.example.android_echo_music.common.TimeFormat
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.databinding.ItemSongBinding
import com.example.android_echo_music.ui.common.loadCoverArt

/**
 * 歌曲列表适配器：标题 / 艺术家 / 时长 / 封面。
 *
 * 数据项是统一的 [Playable]，本地歌单与网络歌单共用同一个 Adapter；
 * 用 [Playable.mediaId] 做 DiffUtil 主键，本地与网络 ID 不会互相冲突。
 *
 * [onSongLongClick] 供「添加到歌单」等长按操作使用，不传则只响应点击。
 */
class SongAdapter(
    private val onSongClick: (Playable) -> Unit,
    private val onSongLongClick: ((Playable) -> Unit)? = null
) : ListAdapter<Playable, SongAdapter.SongViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val binding = ItemSongBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SongViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SongViewHolder(
        private val binding: ItemSongBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(song: Playable) {
            binding.titleText.text = song.title
            binding.artistText.text = binding.root.context.getString(
                R.string.song_artist_album,
                song.artist,
                song.album
            )
            binding.durationText.text = TimeFormat.formatDuration(song.durationMs)

            // 有专辑封面就显示封面，否则保留音符占位图标
            binding.coverArt.loadCoverArt(song.albumArtUri)
            binding.coverNote.isVisible = song.albumArtUri.isNullOrBlank()

            binding.root.setOnClickListener { onSongClick(song) }
            binding.root.setOnLongClickListener {
                onSongLongClick?.invoke(song)
                onSongLongClick != null
            }
        }
    }

    private companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Playable>() {
            override fun areItemsTheSame(oldItem: Playable, newItem: Playable): Boolean =
                oldItem.mediaId == newItem.mediaId

            // Playable 是接口（实现为 data class），这里显式比较全部展示字段，
            // 避免 DiffUtil 拿到接口引用相等而漏掉元数据更新。
            override fun areContentsTheSame(oldItem: Playable, newItem: Playable): Boolean =
                oldItem.source == newItem.source &&
                    oldItem.title == newItem.title &&
                    oldItem.artist == newItem.artist &&
                    oldItem.album == newItem.album &&
                    oldItem.durationMs == newItem.durationMs &&
                    oldItem.mediaUri == newItem.mediaUri &&
                    oldItem.albumArtUri == newItem.albumArtUri &&
                    oldItem.folder == newItem.folder
        }
    }
}