package com.example.android_echo_music.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.example.android_echo_music.databinding.FragmentHomeBinding
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.library.SongAdapter
import com.example.android_echo_music.ui.playlist.AddToPlaylistSheet
import kotlinx.coroutines.launch

/**
 * 首页：网络推荐曲库（F23/F24）。
 *
 * 只展示网络歌曲；本地歌曲在底部导航「本地音乐」里查看，两类歌单互不混合。
 * 页面统一处理加载 / 空 / 错误 / 重试四态。
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

    private val viewModel: HomeViewModel by viewModels {
        viewModelFactory {
            initializer { HomeViewModel(appContainer.musicRepository) }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SongAdapter(
            onSongClick = ::playSong,
            onSongLongClick = ::showAddToPlaylistSheet
        )
        binding.homeSongList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeSongList.adapter = adapter

        binding.homeRefreshButton.setOnClickListener { viewModel.refresh() }
        binding.homeRetryButton.setOnClickListener { viewModel.refresh() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect(::render)
            }
        }
    }

    private fun render(state: HomeUiState) {
        val content = state as? HomeUiState.Content

        binding.homeSongList.isVisible = content != null
        binding.homeLoadingGroup.isVisible = state is HomeUiState.Loading
        binding.homeEmpty.isVisible = state is HomeUiState.Empty
        binding.homeErrorGroup.isVisible = state is HomeUiState.Error

        binding.homeSubtitle.text = when (state) {
            HomeUiState.Loading -> getString(R.string.home_subtitle_loading)
            HomeUiState.Empty -> getString(R.string.home_subtitle_empty)
            HomeUiState.Error -> getString(R.string.home_subtitle_error)
            is HomeUiState.Content -> getString(R.string.home_song_count, state.songs.size)
        }

        if (content != null) {
            adapter.submitList(content.songs)
        }
        // 重试成功后清空旧列表，避免错误态还残留上一批歌曲
        if (state is HomeUiState.Error) {
            adapter.submitList(emptyList())
        }
    }

    private fun playSong(song: Playable) {
        appContainer.playerController.play(song, currentSongs())
        findNavController().navigate(R.id.action_global_player)
    }

    private fun currentSongs(): List<Playable> =
        (viewModel.state.value as? HomeUiState.Content)?.songs.orEmpty()

    private fun showAddToPlaylistSheet(song: Playable) {
        AddToPlaylistSheet.newInstance(song)
            .show(parentFragmentManager, AddToPlaylistSheet.TAG)
    }

    override fun onDestroyView() {
        binding.homeSongList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}