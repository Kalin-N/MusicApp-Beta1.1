package com.example.musicapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext

object AppContext {
    var context: Context? = null
}

@Composable
actual fun PlatformCircularImage(
    uri: String?,
    fallbackIcon: ImageVector,
    size: Int,
    isCircular: Boolean,
    songUriForFallback: String?
) {
     ImageWithMetadata(uri, fallbackIcon, size, isCircular, songUriForFallback)
}

actual fun platformOpenLink(uri: String, backup: String) {
    val ctx = AppContext.context ?: return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    } catch (e: Exception) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(backup))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        } catch (e2: Exception) {
            Toast.makeText(ctx, "Could not open link", Toast.LENGTH_SHORT).show()
        }
    }
}

actual fun platformShareMusic(song: Song, platform: String) {
    val ctx = AppContext.context ?: return
    val query = "${song.title} ${song.artist}"
    val shareText = "Listening to ${song.title} by ${song.artist} on Music++"
    
    val url = when (platform.lowercase()) {
        "youtube" -> "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        "spotify" -> "https://open.spotify.com/search/${Uri.encode(query)}"
        "google" -> "https://www.google.com/search?q=${Uri.encode(query + " music")}"
        "music++" -> "musicplusplus://song/${song.id}"
        else -> ""
    }

    if (url.isNotEmpty() && platform.lowercase() != "music++") {
        platformOpenLink(url, url)
    } else {
        val sendIntent: Intent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "$shareText\n$url")
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Share via")
        shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(shareIntent)
    }
}

actual fun platformFormatTime(ms: Long): String {
    val totalSecs = ms / 1000
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return String.format("%02d:%02d", mins, secs)
}

actual fun platformIdentifyMusic(vm: MusicViewModel) {
    AppContext.context?.let { vm.identifyMusic(it) }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled, onBack)
}
