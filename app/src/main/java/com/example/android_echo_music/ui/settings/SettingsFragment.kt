package com.example.android_echo_music.ui.settings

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
import com.example.android_echo_music.BuildConfig
import com.example.android_echo_music.R
import com.example.android_echo_music.common.ThemeMode
import com.example.android_echo_music.databinding.FragmentSettingsBinding
import com.example.android_echo_music.playback.PlayMode
import com.example.android_echo_music.ui.common.appContainer
import com.example.android_echo_music.ui.theme.ThemeController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * 设置页（F22，[C] 维护）：默认播放模式、主题、版本信息。
 *
 * 已授权文件夹管理依赖 B 的 SAF 接口，等 B 的 W3 数据层合入后再补；
 * 本页当前只做 C 自己能把控的偏好与主题，不调用不存在的数据层方法。
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        viewModelFactory {
            initializer {
                SettingsViewModel(
                    preferences = appContainer.appPreferences,
                    playerController = appContainer.playerController
                )
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.versionText.text = getString(R.string.settings_version, BuildConfig.VERSION_NAME)
        binding.settingsDefaultModeRow.setOnClickListener { showDefaultModeDialog() }
        binding.settingsThemeRow.setOnClickListener { showThemeDialog() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.themeMode.collect { mode ->
                        binding.settingsThemeValue.text = getString(themeLabelRes(mode))
                    }
                }
                launch {
                    viewModel.defaultPlayMode.collect { mode ->
                        binding.settingsDefaultModeValue.text = getString(playModeLabelRes(mode))
                    }
                }
            }
        }

        bindDynamicColorRow()
    }

    /**
     * 动态取色是 Android 12+ 能力，低版本直接隐藏整行，避免给了开关却不生效。
     * 切换后 recreate：Material 的 ThemeOverlay 只在 Activity 创建时套用。
     */
    private fun bindDynamicColorRow() {
        val available = ThemeController.isDynamicColorAvailable()
        binding.settingsDynamicColorRow.isVisible = available
        if (!available) return

        binding.settingsDynamicColorSwitch.isChecked = viewModel.dynamicColor.value
        binding.settingsDynamicColorSwitch.setOnCheckedChangeListener { _, checked ->
            viewModel.setDynamicColor(checked)
            requireActivity().recreate()
        }
        binding.settingsDynamicColorRow.setOnClickListener {
            binding.settingsDynamicColorSwitch.toggle()
        }
    }

    private fun showThemeDialog() {
        val modes = ThemeMode.entries
        val labels = modes.map { getString(themeLabelRes(it)) }.toTypedArray()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_theme)
            .setSingleChoiceItems(labels, modes.indexOf(viewModel.themeMode.value)) { dialog, which ->
                viewModel.setThemeMode(modes[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showDefaultModeDialog() {
        val modes = PlayMode.entries
        val labels = modes.map { getString(playModeLabelRes(it)) }.toTypedArray()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_default_mode)
            .setSingleChoiceItems(
                labels,
                modes.indexOf(viewModel.defaultPlayMode.value)
            ) { dialog, which ->
                viewModel.setDefaultPlayMode(modes[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun themeLabelRes(mode: ThemeMode): Int = when (mode) {
        ThemeMode.FOLLOW_SYSTEM -> R.string.settings_theme_follow_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }

    private fun playModeLabelRes(mode: PlayMode): Int = when (mode) {
        PlayMode.SEQUENTIAL -> R.string.mode_sequential
        PlayMode.REPEAT_ONE -> R.string.mode_repeat_one
        PlayMode.SHUFFLE -> R.string.mode_shuffle
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}