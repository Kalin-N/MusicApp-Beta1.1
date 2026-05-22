package com.example.musicapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
expect fun PlatformCircularImage(
    uri: String?,
    fallbackIcon: ImageVector,
    size: Int,
    isCircular: Boolean = true,
    songUriForFallback: String? = null
)

expect fun platformOpenLink(uri: String, backup: String)
expect fun platformShareMusic(song: Song, platform: String)
expect fun platformFormatTime(ms: Long): String
expect fun platformIdentifyMusic(vm: MusicViewModel)

@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
