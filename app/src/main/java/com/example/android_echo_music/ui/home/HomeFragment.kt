package com.example.android_echo_music.ui.home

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
import androidx.recyclerview.widget.RecyclerView
import com.example.android_echo_music.R
import com.example.android_echo_music.data.model.Playable
import com.example.android_echo_music.databinding.FragmentHomeBinding
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.common.ensureNotificationPermission
import com.example.android_echo_music.ui.library.SongAdapter
import com.example.android_echo_music.ui.playlist.AddToPlaylistSheet
import com.example.android_echo_music.ui.search.SearchFragment
import com.example.android_echo_music.ui.search.SearchScope
import kotlinx.coroutines.launch

/**
 * 首页：网络推荐曲库（F23/F24）。
 *
 * 只展示网络歌曲；本地歌曲在底部导航「本地音乐」里查看，两类歌单互不混合。
 * 页面统一处理加载 / 空 / 错误 / 重试四态，并在滚动到底时自动加载下一页。
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

    /** 拒绝通知权限不影响播放，只是通知栏不显示。 */
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val viewModel: HomeViewModel by viewModels {
        viewModelFactory {
            initializer {
                HomeViewModel(
                    repository = appContainer.musicRepository,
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
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SongAdapter(
            onSongClick = ::playSong,
            onSongLongClick = ::showAddToPlaylistSheet,
            onCollectClick = viewModel::toggleCollect
        )
        binding.homeSongList.layoutManager = LinearLayoutManager(requireContext())
        binding.homeSongList.adapter = adapter
        binding.homeSongList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0) return
                val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return
                val lastVisible = layoutManager.findLastVisibleItemPosition()
                if (lastVisible >= (recyclerView.adapter?.itemCount ?: 0) - LOAD_MORE_THRESHOLD) {
                    viewModel.loadMore()
                }
            }
        })

        binding.homeRefreshButton.setOnClickListener { viewModel.refresh() }
        binding.searchEntry.setHint(getString(R.string.search_entry_hint_remote))
        binding.searchEntry.setOnClickListener { openSearch() }
        binding.homeError.setAction(getString(R.string.action_retry)) { viewModel.refresh() }
        binding.homeFooter.setOnClickListener {
            if ((viewModel.state.value as? HomeUiState.Content)?.loadMoreFailed == true) {
                viewModel.retryLoadMore()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect(::render)
                }
                launch {
                    viewModel.collectedIds.collect { adapter.setCollectedIds(it) }
                }
            }
        }
    }

    private fun render(state: HomeUiState) {
        val content = state as? HomeUiState.Content

        binding.homeSongList.isVisible = content != null
        binding.homeLoadingGroup.isVisible = state is HomeUiState.Loading
        binding.homeEmpty.isVisible = state is HomeUiState.Empty
        binding.homeError.isVisible = state is HomeUiState.Error
        binding.homeFooter.isVisible = content != null && shouldShowFooter(content)

        binding.homeSubtitle.text = when (state) {
            HomeUiState.Loading -> getString(R.string.home_subtitle_loading)
            HomeUiState.Empty -> getString(R.string.home_subtitle_empty)
            HomeUiState.Error -> getString(R.string.home_subtitle_error)
            is HomeUiState.Content -> getString(R.string.home_song_count, state.songs.size)
        }

        if (content != null) {
            adapter.submitList(content.songs)
            binding.homeFooter.text = when {
                content.loadMoreFailed -> getString(R.string.home_load_more_failed)
                content.isLoadingMore -> getString(R.string.home_loading_more)
                !content.hasMore -> getString(R.string.home_no_more)
                else -> ""
            }
        }
        // 重试成功后清空旧列表，避免错误态还残留上一批歌曲
        if (state is HomeUiState.Error) {
            adapter.submitList(emptyList())
        }
    }

    private fun shouldShowFooter(content: HomeUiState.Content): Boolean =
        content.isLoadingMore || content.loadMoreFailed || !content.hasMore

    /** 首页搜索条只搜网络曲库；重复点击时不重复压栈。 */
    private fun openSearch() {
        val controller = findNavController()
        if (controller.currentDestination?.id != R.id.searchFragment) {
            controller.navigate(
                R.id.searchFragment,
                Bundle().apply {
                    putString(SearchFragment.ARG_SOURCE, SearchScope.REMOTE.name)
                }
            )
        }
    }

    private fun playSong(song: Playable) {
        ensureNotificationPermission(notificationPermissionLauncher)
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

    private companion object {
        /** 距离列表底部还有 3 个 item 时开始预加载下一页。 */
        const val LOAD_MORE_THRESHOLD = 3
    }
}