package com.example.musicapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background

import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import com.seiko.imageloader.rememberImagePainter

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

@Composable
actual fun PlatformCircularImage(
    uri: String?,
    fallbackIcon: ImageVector,
    size: Int,
    isCircular: Boolean,
    songUriForFallback: String?
) {
    // На Десктоп за локални файлове трябва да добавим file:// префикс, за да ги разпознае image-loader
    val imageRequest: String? = remember(uri) {
        if (!uri.isNullOrBlank()) {
            val normalizedPath = uri.replace("\\", "/")
            if (normalizedPath.startsWith("http") || normalizedPath.startsWith("file:")) normalizedPath 
            else "file:///$normalizedPath"
        } else null
    }
    
    val painter = if (imageRequest != null) {
        rememberImagePainter(imageRequest)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .size(size.dp)
            .then(if (isCircular) Modifier.clip(CircleShape) else Modifier)
            .background(AppDesign.secondaryColor),
        contentAlignment = Alignment.Center
    ) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                fallbackIcon,
                null,
                tint = AppDesign.accentColor, // Използваме златистия цвят за по-добра видимост
                modifier = Modifier.size((size * 0.6).dp)
            )
        }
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
    vm.identifyMusic(Unit)
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No system back button on desktop
}
