package com.example.android_echo_music.ui.favorites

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
import com.example.android_echo_music.databinding.FragmentFavoritesBinding
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.common.ensureNotificationPermission
import com.example.android_echo_music.ui.library.SongAdapter
import com.example.android_echo_music.ui.playlist.AddToPlaylistSheet
import kotlinx.coroutines.launch

/**
 * 我的收藏：展示收藏表里的歌曲。
 *
 * 行内红心为实心，点击即取消收藏，这一行会随收藏流自动消失。
 */
class FavoritesFragment : Fragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val viewModel: FavoritesViewModel by viewModels {
        viewModelFactory {
            initializer {
                FavoritesViewModel(
                    musicRepository = appContainer.musicRepository,
                    playlistRepository = appContainer.playlistRepository
                )
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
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

        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.playAllButton.setOnClickListener { playAll() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.songs.collect { songs ->
                        adapter.submitList(songs)
                        binding.songEmpty.isVisible = songs.isEmpty()
                        binding.favoritesSubtitle.text =
                            getString(R.string.favorites_song_count, songs.size)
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
}