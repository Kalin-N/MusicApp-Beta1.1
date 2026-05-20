package com.example.musicapp

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

val JungleGreen get() = AppDesign.primaryColor

@Composable
fun CircularImage(
    uri: String?,
    fallbackIcon: ImageVector = Icons.Default.Person,
    size: Int = 48,
    songUriForFallback: String? = null
) {
    val context = LocalContext.current
    var bitmap by remember(uri, songUriForFallback) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uri, songUriForFallback) {
        withContext(Dispatchers.IO) {
            try {
                if (uri != null) {
                    if (uri.startsWith("http")) {
                        val connection = URL(uri).openConnection()
                        connection.connect()
                        bitmap = BitmapFactory.decodeStream(connection.getInputStream())
                    } else {
                        val u = Uri.parse(uri)
                        context.contentResolver.openInputStream(u)?.use {
                            bitmap = BitmapFactory.decodeStream(it)
                        }
                    }
                } else if (songUriForFallback != null) {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(context, Uri.parse(songUriForFallback))
                    val art = retriever.embeddedPicture
                    if (art != null) bitmap = BitmapFactory.decodeByteArray(art, 0, art.size)
                    retriever.release()
                }
            } catch (e: Exception) {
                bitmap = null
            }
        }
    }

    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape).background(AppDesign.secondaryColor),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(size.dp),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                fallbackIcon,
                null,
                tint = JungleGreen,
                modifier = Modifier.size((size * 0.6).dp)
            )
        }
    }
}

fun formatTime(ms: Long): String {
    val totalSecs = ms / 1000
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return String.format("%02d:%02d", mins, secs)
}

fun shareMusic(ctx: Context, song: Song, platform: String) {
    val query = Uri.encode("${song.title} ${song.artist}")
    val intent = when (platform) {
        "YouTube" -> {
            val url = "https://www.youtube.com/results?search_query=$query"
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        }
        "Spotify" -> {
            val url = "spotify:search:$query"
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        }
        "Google" -> {
            val url = "https://www.google.com/search?q=$query"
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        }
        "YouTube Downloader" -> {
            val url = "https://ytmp3.nu/?q=$query" // Popular fast downloader
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        }
        "Spotify Downloader" -> {
            val url = "https://spotifydown.com/" // User will need to search/paste there
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        }
        "Music++" -> {
            val shareText = "Check out '${song.title}' by '${song.artist}' on Music++!"
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
        }
        else -> null
    }

    intent?.let {
        try {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (platform == "Music++") {
                ctx.startActivity(Intent.createChooser(it, "Share via"))
            } else {
                ctx.startActivity(it)
            }
        } catch (e: Exception) {
            // Fallback to browser if app is not installed
            if (platform == "Spotify") {
                val webUrl = "https://open.spotify.com/search/$query"
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                android.widget.Toast.makeText(ctx, "Could not open $platform", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

fun openLink(ctx: Context, uri: String, backup: String) {
    try {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(uri)
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }; ctx.startActivity(intent)
    } catch (e: Exception) {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(backup)))
    }
}

fun String.fuzzyMatches(query: String): Boolean {
    if (query.isEmpty()) return true
    val s = this.lowercase()
    val q = query.lowercase()
    if (s.contains(q)) return true
    
    val words = q.split(" ").filter { it.isNotEmpty() }
    return words.all { word -> s.contains(word) }
}
