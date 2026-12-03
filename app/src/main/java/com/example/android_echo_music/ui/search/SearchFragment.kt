package com.example.android_echo_music.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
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
import com.example.android_echo_music.databinding.FragmentSearchBinding
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.common.ensureNotificationPermission
import com.example.android_echo_music.ui.library.SongAdapter
import com.example.android_echo_music.ui.playlist.AddToPlaylistSheet
import kotlinx.coroutines.launch

/**
 * 搜索页：从首页进入时搜索网络曲库，从本地音乐页进入时搜索本地歌曲。
 *
 * 来源通过导航参数 [ARG_SOURCE] 传入，页面本身不关心数据来自 SAF 还是 Jamendo。
 */
class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

    private val searchScope: SearchScope by lazy {
        arguments?.getString(ARG_SOURCE)
            ?.let { name -> runCatching { SearchScope.valueOf(name) }.getOrNull() }
            ?: SearchScope.LOCAL
    }

    /** 拒绝通知权限不影响播放，只是通知栏不显示。 */
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val viewModel: SearchViewModel by viewModels {
        viewModelFactory {
            initializer {
                SearchViewModel(
                    musicRepository = appContainer.musicRepository,
                    playlistRepository = appContainer.playlistRepository,
                    scope = searchScope
                )
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SongAdapter(
            onSongClick = ::playSong,
            onSongLongClick = ::showAddToPlaylistSheet,
            onCollectClick = viewModel::toggleCollect
        )
        binding.searchResults.layoutManager = LinearLayoutManager(requireContext())
        binding.searchResults.adapter = adapter

        binding.searchInputLayout.hint = getString(
            if (searchScope == SearchScope.REMOTE) R.string.search_hint_remote
            else R.string.search_hint_local
        )

        binding.searchBack.setOnClickListener { findNavController().navigateUp() }
        binding.searchInput.doOnTextChanged { text, _, _, _ ->
            viewModel.onQueryChanged(text?.toString().orEmpty())
        }

        // 从顶部搜索条进来直接展开键盘，少一次点击
        binding.searchInput.requestFocus()
        view.post {
            if (!isAdded) return@post
            WindowCompat.getInsetsController(requireActivity().window, view)
                .show(WindowInsetsCompat.Type.ime())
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

    private fun render(state: SearchUiState) {
        val songs = (state as? SearchUiState.Content)?.songs.orEmpty()
        adapter.submitList(songs)

        binding.searchResults.isVisible = state is SearchUiState.Content
        binding.searchLoading.isVisible = state is SearchUiState.Loading
        binding.searchEmpty.isVisible = state is SearchUiState.Idle ||
            state is SearchUiState.Empty ||
            state is SearchUiState.Error

        when (state) {
            SearchUiState.Idle -> {
                binding.searchEmpty.setContent(
                    R.drawable.ic_search,
                    getString(
                        if (searchScope == SearchScope.REMOTE) R.string.search_idle_title_remote
                        else R.string.search_idle_title_local
                    ),
                    getString(
                        if (searchScope == SearchScope.REMOTE) R.string.search_idle_subtitle_remote
                        else R.string.search_idle_subtitle_local
                    )
                )
                binding.searchEmpty.clearAction()
            }

            is SearchUiState.Empty -> {
                binding.searchEmpty.setContent(
                    R.drawable.ic_search,
                    getString(R.string.search_empty, state.keyword),
                    getString(R.string.search_empty_subtitle)
                )
                binding.searchEmpty.clearAction()
            }

            is SearchUiState.Error -> {
                binding.searchEmpty.setContent(
                    R.drawable.ic_cloud_off,
                    getString(R.string.search_error_title),
                    getString(R.string.search_error_subtitle)
                )
                binding.searchEmpty.setAction(getString(R.string.action_retry)) { viewModel.retry() }
            }

            is SearchUiState.Loading, is SearchUiState.Content -> Unit
        }
    }

    private fun playSong(song: Playable) {
        ensureNotificationPermission(notificationPermissionLauncher)
        appContainer.playerController.play(song, currentSongs())
        findNavController().navigate(R.id.action_global_player)
    }

    private fun currentSongs(): List<Playable> =
        (viewModel.state.value as? SearchUiState.Content)?.songs.orEmpty()

    private fun showAddToPlaylistSheet(song: Playable) {
        AddToPlaylistSheet.newInstance(song)
            .show(parentFragmentManager, AddToPlaylistSheet.TAG)
    }

    override fun onDestroyView() {
        binding.searchResults.adapter = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        /** 导航参数：搜索范围（[SearchScope] 的 name）。 */
        const val ARG_SOURCE = "searchSource"
    }
}