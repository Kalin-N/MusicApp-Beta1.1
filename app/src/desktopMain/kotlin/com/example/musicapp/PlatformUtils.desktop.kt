package com.example.musicapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background

@Composable
actual fun PlatformCircularImage(
    uri: String?,
    fallbackIcon: ImageVector,
    size: Int,
    isCircular: Boolean,
    songUriForFallback: String?
) {
    // Basic implementation for now
    Box(
        modifier = Modifier
            .size(size.dp)
            .then(if (isCircular) Modifier.clip(CircleShape) else Modifier)
            .background(AppDesign.secondaryColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            fallbackIcon,
            null,
            tint = AppDesign.primaryColor,
            modifier = Modifier.size((size * 0.6).dp)
        )
    }
}

actual fun platformOpenLink(uri: String, backup: String) {
    java.awt.Desktop.getDesktop().browse(java.net.URI(uri))
}

actual fun platformShareMusic(song: Song, platform: String) {
}

actual fun platformFormatTime(ms: Long): String {
    val totalSecs = ms / 1000
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}

actual fun platformIdentifyMusic(vm: MusicViewModel) {
    // Not implemented for desktop
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No system back button on desktop
}
