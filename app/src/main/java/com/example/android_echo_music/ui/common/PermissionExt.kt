package com.example.android_echo_music.ui.common

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

/**
 * Android 13+ 首次播放前请求通知权限（[C] 维护）。
 *
 * 通知栏控制是 F06 的一部分；拒绝授权不影响播放，只是通知栏不显示。
 * 用 ActivityResult API 而不是已废弃的 `requestPermissions`；
 * 不把权限请求放在启动页，避免用户还没开始播放就被弹窗打断。
 */
fun Fragment.ensureNotificationPermission(launcher: ActivityResultLauncher<String>) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val granted = ContextCompat.checkSelfPermission(
        requireContext(),
        Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
    if (granted) return
    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
}