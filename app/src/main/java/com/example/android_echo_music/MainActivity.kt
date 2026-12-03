package com.example.android_echo_music

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.android_echo_music.databinding.ActivityMainBinding
import com.example.android_echo_music.playback.PlaybackState
import com.example.android_echo_music.ui.common.loadCoverArt
import com.example.android_echo_music.ui.theme.ThemeController
import kotlinx.coroutines.launch

/**
 * 单 Activity + NavHost 结构（[C] 维护）。
 *
 * 底部导航负责四个主页面（首页 / 本地音乐 / 歌单 / 设置）；
 * 搜索页与播放页作为子页面全屏展示，不参与底部导航。
 * 全局正在播放条挂在 NavHost 与底部导航之间，除播放页外一直可见（仿 QQ 音乐）。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    private var currentDestinationId = 0
    private var hasCurrentSong = false
    private var lastCoverMediaId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // 动态取色的 ThemeOverlay 要在加载布局前套用；设置页切换开关后会 recreate 本 Activity
        val container = (application as EchoMusicApplication).container
        ThemeController.applyDynamicColor(this, container.appPreferences.dynamicColor)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host) as NavHostFragment
        navController = navHostFragment.navController
        binding.bottomNav.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            currentDestinationId = destination.id
            // 播放页全屏；搜索、文件夹、收藏都是从列表进入的子页面，用返回键退出
            binding.bottomNav.isVisible = destination.id != R.id.playerFragment &&
                destination.id != R.id.searchFragment &&
                destination.id != R.id.folderSongsFragment &&
                destination.id != R.id.favoritesFragment
            renderNowPlayingBarVisibility()
        }

        binding.nowPlayingBar.setOnClickListener { openPlayer() }
        binding.nowPlayingPlayPause.setOnClickListener {
            container.playerController.toggle()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.playerController.state.collect(::renderNowPlaying)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    /** 正在播放条只做「展示 + 播放/暂停」，点条身进播放页。 */
    private fun renderNowPlaying(state: PlaybackState) {
        val song = state.currentPlayable
        hasCurrentSong = song != null

        if (song != null) {
            binding.nowPlayingTitle.text = song.title
            binding.nowPlayingArtist.text = song.artist
            if (song.mediaId != lastCoverMediaId) {
                lastCoverMediaId = song.mediaId
                binding.nowPlayingCover.loadCoverArt(song.albumArtUri)
                binding.nowPlayingCoverNote.isVisible = song.albumArtUri.isNullOrBlank()
            }

            binding.nowPlayingPlayPause.setImageResource(
                if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow
            )
            binding.nowPlayingPlayPause.contentDescription = getString(
                if (state.isPlaying) R.string.action_pause else R.string.action_play
            )

            val duration = state.durationMs.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
            binding.nowPlayingProgress.max = duration
            binding.nowPlayingProgress.setProgressCompat(
                state.positionMs.toInt().coerceIn(0, duration),
                false
            )
        }

        renderNowPlayingBarVisibility()
    }

    private fun renderNowPlayingBarVisibility() {
        binding.nowPlayingBar.isVisible =
            hasCurrentSong && currentDestinationId != R.id.playerFragment
    }

    private fun openPlayer() {
        if (currentDestinationId == R.id.playerFragment) return
        navController.navigate(R.id.action_global_player)
    }
}