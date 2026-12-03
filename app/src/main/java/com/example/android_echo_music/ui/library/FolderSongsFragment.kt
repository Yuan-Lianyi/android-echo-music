package com.example.android_echo_music.ui.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.android_echo_music.R
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.databinding.FragmentFolderSongsBinding
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.common.ensureNotificationPermission
import com.example.android_echo_music.ui.playlist.AddToPlaylistSheet
import kotlinx.coroutines.launch

/** 单个文件夹的歌曲列表：展示同一文件夹内扫描到的全部歌曲。 */
class FolderSongsFragment : Fragment() {

    private var _binding: FragmentFolderSongsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val folderName: String by lazy {
        requireArguments().getString(ARG_FOLDER_NAME).orEmpty()
    }

    private val viewModel: FolderSongsViewModel by viewModels {
        viewModelFactory {
            initializer {
                FolderSongsViewModel(
                    musicRepository = appContainer.musicRepository,
                    playlistRepository = appContainer.playlistRepository,
                    folderName = folderName
                )
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFolderSongsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SongAdapter(
            onSongClick = ::playSong,
            onSongLongClick = ::showAddToPlaylistSheet,
            onCollectClick = viewModel::toggleCollect
        )
        binding.songList.layoutManager = LinearLayoutManager(requireContext())
        binding.songList.adapter = adapter

        binding.folderTitle.text = folderName
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.playAllButton.setOnClickListener { playAll() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.songs.collect { songs ->
                        adapter.submitList(songs)
                        binding.songEmpty.isVisible = songs.isEmpty()
                        binding.folderSubtitle.text =
                            getString(R.string.folder_song_count, songs.size)
                        binding.playAllButton.isEnabled = songs.isNotEmpty()
                    }
                }
                launch {
                    viewModel.collectedIds.collect { adapter.setCollectedIds(it) }
                }
            }
        }
    }

    private fun playAll() {
        val songs = viewModel.songs.value
        if (songs.isEmpty()) return
        ensureNotificationPermission(notificationPermissionLauncher)
        appContainer.playerController.play(songs.first(), songs)
        findNavController().navigate(R.id.action_global_player)
    }

    private fun playSong(song: Playable) {
        ensureNotificationPermission(notificationPermissionLauncher)
        appContainer.playerController.play(song, viewModel.songs.value)
        findNavController().navigate(R.id.action_global_player)
    }

    private fun showAddToPlaylistSheet(song: Playable) {
        AddToPlaylistSheet.newInstance(song)
            .show(parentFragmentManager, AddToPlaylistSheet.TAG)
    }

    override fun onDestroyView() {
        binding.songList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val ARG_FOLDER_NAME = "folderName"
    }
}