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
import com.example.android_echo_music.databinding.FragmentSongListBinding
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.common.ensureNotificationPermission
import com.example.android_echo_music.ui.playlist.AddToPlaylistSheet
import kotlinx.coroutines.launch

/**
 * 本地音乐（媒体库）：只展示用户授权文件夹扫描出的歌曲。
 *
 * 与首页的网络歌单分离：这里不请求网络，首页也不展示本地歌曲。
 * 未授权或空库时展示空态插图，并同时提供「选择音乐文件夹」入口。
 */
class SongListFragment : Fragment() {

    private var _binding: FragmentSongListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

    /** 拒绝通知权限不影响播放，只是通知栏不显示。 */
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    /** SAF 文件夹选择：只把 treeUri 交给 ViewModel，UI 不碰 DocumentsContract。 */
    private val folderPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        viewModel.onFolderSelected(treeUri)
    }

    private val viewModel: SongListViewModel by viewModels {
        viewModelFactory {
            initializer {
                SongListViewModel(
                    repository = appContainer.musicRepository,
                    scanFolderRepository = appContainer.scanFolderRepository,
                    folderPermissionManager = appContainer.folderPermissionManager
                )
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSongListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SongAdapter(
            onSongClick = ::playSong,
            onSongLongClick = ::showAddToPlaylistSheet
        )
        binding.songList.layoutManager = LinearLayoutManager(requireContext())
        binding.songList.adapter = adapter
        binding.libraryRefreshButton.setOnClickListener { viewModel.refresh() }
        binding.searchEntry.setOnClickListener { openSearch() }
        binding.chooseFolderButton.setOnClickListener { folderPicker.launch(null) }
        binding.songEmpty.setAction(getString(R.string.action_choose_folder)) {
            folderPicker.launch(null)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.songs.collect { songs ->
                    adapter.submitList(songs)
                    binding.songEmpty.isVisible = songs.isEmpty()
                    binding.librarySubtitle.text =
                        getString(R.string.library_song_count, songs.size)
                }
            }
        }
    }

    /** 顶部搜索条是搜索页的唯一入口，重复点击时不重复压栈。 */
    private fun openSearch() {
        val controller = findNavController()
        if (controller.currentDestination?.id != R.id.searchFragment) {
            controller.navigate(R.id.searchFragment)
        }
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