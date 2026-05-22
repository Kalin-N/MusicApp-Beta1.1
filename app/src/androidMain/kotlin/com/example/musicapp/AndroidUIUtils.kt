package com.example.musicapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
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

@Composable
fun ImageWithMetadata(
    uri: String?,
    fallbackIcon: ImageVector = Icons.Default.Person,
    size: Int = 48,
    isCircular: Boolean = true,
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
        modifier = Modifier
            .size(size.dp)
            .then(if (isCircular) Modifier.clip(CircleShape) else Modifier)
            .background(AppDesign.secondaryColor),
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

@Composable
fun CircularImage(
    uri: String?,
    fallbackIcon: ImageVector = Icons.Default.Person,
    size: Int = 48,
    songUriForFallback: String? = null
) {
    ImageWithMetadata(uri, fallbackIcon, size, true, songUriForFallback)
}
