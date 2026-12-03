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
import com.example.android_echo_music.databinding.FragmentSongListBinding
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.search.SearchFragment
import com.example.android_echo_music.ui.search.SearchScope
import kotlinx.coroutines.launch

/**
 * 本地音乐（媒体库）：按文件夹展示授权文件夹扫描出的歌曲。
 *
 * 同一个文件夹的歌曲合并成一张文件夹卡片，点击进入文件夹内的歌曲列表；
 * 顶部搜索条只搜索本地歌曲，与首页的网络搜索互不影响。
 */
class SongListFragment : Fragment() {

    private var _binding: FragmentSongListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: FolderAdapter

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
        adapter = FolderAdapter(onFolderClick = ::openFolder)
        binding.folderList.layoutManager = LinearLayoutManager(requireContext())
        binding.folderList.adapter = adapter

        binding.libraryRefreshButton.setOnClickListener { viewModel.refresh() }
        binding.searchEntry.setHint(getString(R.string.search_entry_hint_local))
        binding.searchEntry.setOnClickListener { openSearch() }
        binding.chooseFolderButton.setOnClickListener { folderPicker.launch(null) }
        binding.songEmpty.setAction(getString(R.string.action_choose_folder)) {
            folderPicker.launch(null)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.folders.collect { folders ->
                    adapter.submitList(folders)
                    binding.songEmpty.isVisible = folders.isEmpty()
                    binding.librarySubtitle.text = getString(
                        R.string.library_folder_summary,
                        folders.size,
                        folders.sumOf { it.songs.size }
                    )
                }
            }
        }
    }

    /** 顶部搜索条只搜本地歌曲；重复点击时不重复压栈。 */
    private fun openSearch() {
        val controller = findNavController()
        if (controller.currentDestination?.id != R.id.searchFragment) {
            controller.navigate(
                R.id.searchFragment,
                Bundle().apply {
                    putString(SearchFragment.ARG_SOURCE, SearchScope.LOCAL.name)
                }
            )
        }
    }

    private fun openFolder(folder: LocalFolder) {
        findNavController().navigate(
            R.id.folderSongsFragment,
            Bundle().apply {
                putString(FolderSongsFragment.ARG_FOLDER_NAME, folder.name)
            }
        )
    }

    override fun onDestroyView() {
        binding.folderList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}