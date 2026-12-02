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

/** 搜索页：按歌名 / 艺术家 / 专辑实时过滤。 */
class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

    /** 拒绝通知权限不影响播放，只是通知栏不显示。 */
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val viewModel: SearchViewModel by viewModels {
        viewModelFactory {
            initializer { SearchViewModel(appContainer.musicRepository) }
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
            onSongLongClick = ::showAddToPlaylistSheet
        )
        binding.searchResults.layoutManager = LinearLayoutManager(requireContext())
        binding.searchResults.adapter = adapter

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
                viewModel.results.collect { songs ->
                    adapter.submitList(songs)
                    val keyword = binding.searchInput.text?.toString().orEmpty()
                    binding.searchEmpty.isVisible = songs.isEmpty()
                    if (keyword.isBlank()) {
                        binding.searchEmpty.setContent(
                            R.drawable.ic_search,
                            getString(R.string.search_idle_title),
                            getString(R.string.search_idle_subtitle)
                        )
                    } else {
                        binding.searchEmpty.setContent(
                            R.drawable.ic_search,
                            getString(R.string.search_empty, keyword),
                            getString(R.string.search_empty_subtitle)
                        )
                    }
                }
            }
        }
    }

    private fun playSong(song: Playable) {
        ensureNotificationPermission(notificationPermissionLauncher)
        appContainer.playerController.play(song, viewModel.results.value)
        findNavController().navigate(R.id.action_global_player)
    }

    private fun showAddToPlaylistSheet(song: Playable) {
        AddToPlaylistSheet.newInstance(song)
            .show(parentFragmentManager, AddToPlaylistSheet.TAG)
    }

    override fun onDestroyView() {
        binding.searchResults.adapter = null
        _binding = null
        super.onDestroyView()
    }
}