package com.example.android_echo_music.ui.library

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.android_echo_music.R
import com.example.android_echo_music.databinding.ItemFolderBinding

/**
 * 文件夹列表适配器：文件夹名 + 歌曲数，点击进入文件夹内的歌曲列表。
 */
class FolderAdapter(
    private val onFolderClick: (LocalFolder) -> Unit
) : ListAdapter<LocalFolder, FolderAdapter.FolderViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FolderViewHolder {
        val binding = ItemFolderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FolderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FolderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class FolderViewHolder(
        private val binding: ItemFolderBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(folder: LocalFolder) {
            binding.folderName.text = folder.name
            binding.folderCount.text = binding.root.context.getString(
                R.string.folder_song_count,
                folder.songs.size
            )
            binding.root.setOnClickListener { onFolderClick(folder) }
        }
    }

    private companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<LocalFolder>() {
            override fun areItemsTheSame(oldItem: LocalFolder, newItem: LocalFolder): Boolean =
                oldItem.name == newItem.name

            override fun areContentsTheSame(oldItem: LocalFolder, newItem: LocalFolder): Boolean =
                oldItem.name == newItem.name &&
                    oldItem.songs.size == newItem.songs.size &&
                    oldItem.songs.indices.all { index ->
                        oldItem.songs[index].mediaId == newItem.songs[index].mediaId &&
                            oldItem.songs[index].title == newItem.songs[index].title
                    }
        }
    }
}