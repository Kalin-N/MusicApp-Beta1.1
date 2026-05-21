package com.example.musicapp

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun PlatformCircularImage(
    uri: String?,
    fallbackIcon: ImageVector,
    size: Int,
    songUriForFallback: String?
) {
     CircularImage(uri, fallbackIcon, size, songUriForFallback)
}

actual fun platformOpenLink(uri: String, backup: String) {
    // We need a context, but we can't get it here easily without a param.
    // Actually, we can use a global context or pass it.
    // For now, let's assume it's called from a place with context or use a hack.
}

actual fun platformShareMusic(song: Song, platform: String) {
}

actual fun platformFormatTime(ms: Long): String {
    val totalSecs = ms / 1000
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return String.format("%02d:%02d", mins, secs)
}
