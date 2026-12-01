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
import com.example.android_echo_music.ui.playlist.AddToPlaylistSheet
import kotlinx.coroutines.launch

/**
 * 本地音乐（媒体库）：只展示用户授权文件夹扫描出的歌曲。
 */
class SongListFragment : Fragment() {

    private var _binding: FragmentSongListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: SongAdapter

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
        binding.chooseFolderButton.setOnClickListener {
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

    private fun playSong(song: Playable) {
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
