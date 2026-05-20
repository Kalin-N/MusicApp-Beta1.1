package com.example.musicapp

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircleFilled
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

@Composable
fun NowPlayingFullView(vm: MusicViewModel) {
    val song = vm.currentSong.value ?: return
    val context = LocalContext.current
    var coverBitmap by remember(song.id) { mutableStateOf<android.graphics.Bitmap?>(null) }
    
    var dragOffset by remember { mutableStateOf(0f) }
    var verticalDragOffset by remember { mutableStateOf(0f) }

    LaunchedEffect(song.id, song.customArt) {
        withContext(Dispatchers.IO) {
            try {
                if (song.customArt != null) {
                    if (song.customArt.startsWith("http")) {
                        val connection = URL(song.customArt).openConnection()
                        connection.connect()
                        coverBitmap = BitmapFactory.decodeStream(connection.getInputStream())
                    } else {
                        val uri = Uri.parse(song.customArt)
                        context.contentResolver.openInputStream(uri)?.use {
                            coverBitmap = BitmapFactory.decodeStream(it)
                        }
                    }
                } else {
                    val retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, Uri.parse(song.uri))
                    val art = retriever.embeddedPicture
                    if (art != null) coverBitmap = BitmapFactory.decodeByteArray(art, 0, art.size)
                    retriever.release()
                }
            } catch (e: Exception) {
                coverBitmap = null
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(AppDesign.backgroundColor).statusBarsPadding()
        .pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = {
                    if (!vm.isLyricsVisible.value) {
                        if (dragOffset > 100) vm.previousSong()
                        else if (dragOffset < -100) vm.nextSong()
                        else if (verticalDragOffset < -150) {
                        vm.fetchLyrics(song)
                        vm.isLyricsVisible.value = true
                    }
                    }
                    dragOffset = 0f
                    verticalDragOffset = 0f
                },
                onDrag = { change, dragAmount ->
                    if (!vm.isLyricsVisible.value) {
                        change.consume()
                        dragOffset += dragAmount.x
                        verticalDragOffset += dragAmount.y
                    }
                }
            )
        }
    ) {
        // Blurred Background
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(40.dp).scale(1.2f),
                contentScale = ContentScale.Crop,
                alpha = 0.5f
            )
        }
        // Dark overlay to ensure text readability
        Box(modifier = Modifier.fillMaxSize().background(AppDesign.backgroundColor.copy(alpha = 0.4f)))

        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { 
                    vm.isNowPlayingFull.value = false
                }) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    "Now Playing",
                    color = Color.Gray,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp
                )
                var showFullMenu by remember { mutableStateOf(false) }
                IconButton(onClick = { vm.isQueueVisible.value = true }) {
                    Icon(Icons.Default.PlaylistPlay, "Queue", tint = Color.White)
                }
                Box {
                    IconButton(onClick = { showFullMenu = true }) {
                        Icon(Icons.Default.MoreVert, null, tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showFullMenu,
                        onDismissRequest = { showFullMenu = false },
                        containerColor = AppDesign.secondaryColor
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Share, null, tint = JungleGreen) },
                            onClick = { 
                                showFullMenu = false
                                vm.songToShare.value = song
                                vm.isShareDialogVisible.value = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to Playlist", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.PlaylistAdd, null, tint = JungleGreen) },
                            onClick = { 
                                showFullMenu = false
                                // This will be handled by SongListView's showPlaylistDialog if we expose it, 
                                // but for now let's just use the toast or shared logic if available.
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Song", color = Color.Red) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color.Red) },
                            onClick = { 
                                showFullMenu = false
                                vm.deleteSong(song)
                                vm.isNowPlayingFull.value = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(40.dp))

            // Cover Art / Video
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    .clip(RoundedCornerShape(24.dp)).background(AppDesign.secondaryColor)
            ) {
                if (song.isVideo) {
                    AndroidView(factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.parse(song.uri))
                            setOnCompletionListener {
                                vm.nextSong()
                            }
                            start()
                        }
                    }, modifier = Modifier.fillMaxSize())
                } else {
                    if (coverBitmap != null) {
                        Image(
                            bitmap = coverBitmap!!.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                null,
                                tint = JungleGreen,
                                modifier = Modifier.size(120.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(40.dp))

            Text(
                song.title,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Text(
                song.artist,
                color = JungleGreen,
                fontSize = 18.sp,
                maxLines = 1,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.weight(1f))

            // Progress
            val dur = vm.playerDuration.floatValue.coerceAtLeast(1f)
            Slider(
                value = vm.playerPosition.floatValue.coerceIn(0f, dur),
                onValueChange = { vm.seekTo(it) },
                valueRange = 0f..dur,
                colors = SliderDefaults.colors(
                    thumbColor = JungleGreen,
                    activeTrackColor = JungleGreen
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    formatTime(vm.playerPosition.floatValue.toLong()),
                    color = Color.Gray,
                    fontSize = 12.sp
                )
                Text(formatTime(dur.toLong()), color = Color.Gray, fontSize = 12.sp)
            }

            Spacer(Modifier.height(24.dp))

            // Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.toggleShuffle() }) {
                    Icon(
                        Icons.Default.Shuffle,
                        null,
                        tint = if (vm.isShuffle.value) JungleGreen else Color.Gray,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = { vm.previousSong() }) {
                    Icon(
                        Icons.Default.SkipPrevious,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
                IconButton(onClick = { vm.togglePlayPause() }) {
                    Icon(
                        if (vm.isPlaying.value) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,
                        null,
                        tint = JungleGreen,
                        modifier = Modifier.size(80.dp)
                    )
                }
                IconButton(onClick = { vm.nextSong() }) {
                    Icon(
                        Icons.Default.SkipNext,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
                IconButton(onClick = { vm.toggleRepeatMode() }) {
                    Icon(
                        when(vm.repeatMode.value) {
                            "ONE" -> Icons.Default.RepeatOne
                            "ALL" -> Icons.Default.Repeat
                            else -> Icons.Default.Repeat
                        },
                        null,
                        tint = if (vm.repeatMode.value != "OFF") JungleGreen else Color.Gray,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { vm.isEqDialogVisible.value = true }) {
                    Icon(Icons.Default.AutoFixHigh, null, tint = JungleGreen, modifier = Modifier.size(16.dp))
                    Text(" Audio FX", color = Color.Gray, fontSize = 12.sp)
                }
                Spacer(Modifier.width(24.dp))
                TextButton(onClick = { 
                    // Quick Sleep Timer Access
                    if (vm.isSleepTimerActive.value) vm.cancelSleepTimer()
                    else {
                        vm.sleepTimerValue.floatValue = 30f
                        vm.startSleepTimer()
                    }
                }) {
                    Icon(Icons.Default.Timer, null, tint = if (vm.isSleepTimerActive.value) JungleGreen else Color.Gray, modifier = Modifier.size(16.dp))
                    Text(if (vm.isSleepTimerActive.value) vm.sleepTimerRemaining.value else " 30 min", color = Color.Gray, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(40.dp))
        }

        // Queue Overlay
        AnimatedVisibility(
            visible = vm.isQueueVisible.value,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(AppDesign.backgroundColor.copy(alpha = 0.95f)).padding(24.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Up Next", color = JungleGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.isQueueVisible.value = false }) {
                            Icon(Icons.Default.Close, null, tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    LazyColumn {
                        itemsIndexed(vm.currentQueue) { index, qSong ->
                            val isCurrent = qSong.id == vm.currentSong.value?.id
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { vm.playSong(qSong, vm.currentQueue) }.padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${index + 1}", color = if (isCurrent) JungleGreen else Color.Gray, modifier = Modifier.width(32.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(qSong.title, color = if (isCurrent) JungleGreen else Color.White, fontSize = 16.sp, maxLines = 1)
                                    Text(qSong.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
                                }
                                if (isCurrent) {
                                    Icon(Icons.Default.PlayArrow, null, tint = JungleGreen)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lyrics Overlay
        AnimatedVisibility(
            visible = vm.isLyricsVisible.value,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            var showAddLyrics by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier.fillMaxSize().background(AppDesign.backgroundColor.copy(alpha = 0.95f))
                    .padding(24.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Lyrics",
                            color = JungleGreen,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            vm.isLyricsVisible.value = false
                        }) { Icon(Icons.Default.Close, null, tint = Color.White) }
                    }
                    Spacer(Modifier.height(24.dp))
                    if (vm.isLyricsLoading.value) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator(color = JungleGreen) }
                    } else {
                        val currentTime = vm.playerPosition.floatValue.toLong()
                        val currentIndex = remember(currentTime, vm.syncedLyrics.size) {
                            vm.syncedLyrics.indexOfLast { it.first <= currentTime }
                        }
                        val listState = androidx.compose.foundation.lazy.rememberLazyListState()

                        LaunchedEffect(currentIndex) {
                            if (currentIndex >= 0) {
                                listState.animateScrollToItem(currentIndex, scrollOffset = -300)
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (vm.syncedLyrics.isNotEmpty()) {
                                androidx.compose.foundation.lazy.LazyColumn(
                                    state = listState,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 250.dp)
                                ) {
                                    itemsIndexed(vm.syncedLyrics) { index, pair ->
                                        val isCurrent = index == currentIndex
                                        Text(
                                            pair.second,
                                            color = if (isCurrent) JungleGreen else Color.White.copy(alpha = 0.5f),
                                            fontSize = if (isCurrent) 26.sp else 18.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            lineHeight = 36.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp)
                                                .clickable { vm.seekTo(pair.first.toFloat()) }
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.weight(1f)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        vm.currentLyrics.value ?: "No lyrics available.",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        lineHeight = 28.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(40.dp))
                                }
                            }
                            
                            Button(
                                onClick = { showAddLyrics = true },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = JungleGreen.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Default.Add, null, tint = JungleGreen)
                                Text(" Edit / Add Lyrics", color = JungleGreen)
                            }
                        }
                    }
                }
            }
            
            if (showAddLyrics) {
                var text by remember { mutableStateOf(vm.currentLyrics.value ?: "") }
                AlertDialog(
                    onDismissRequest = { showAddLyrics = false },
                    containerColor = Color(0xFF1E1E1E),
                    title = {
                        Column {
                            Text("Add Manual Lyrics", color = Color.White)
                            TextButton(onClick = {
                                val query = "${song.title} ${song.artist} lyrics"
                                val url = "https://www.google.com/search?q=${Uri.encode(query)}"
                                openLink(context, url, url)
                            }) {
                                Icon(Icons.Default.Search, null, tint = JungleGreen, modifier = Modifier.size(18.dp))
                                Text(" Search on Google", color = JungleGreen, fontSize = 14.sp)
                            }
                        }
                    },
                    text = {
                        TextField(
                            value = text,
                            onValueChange = { text = it },
                            modifier = Modifier.fillMaxWidth().height(200.dp),
                            placeholder = { Text("Paste lyrics here...", color = Color.Gray) },
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            vm.saveManualLyrics(song, text)
                            showAddLyrics = false
                        }) { Text("Save", color = JungleGreen) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddLyrics = false }) { Text("Cancel", color = Color.Gray) }
                    }
                )
            }
        }
    }
}

@Composable
fun PlayerBottomBar(vm: MusicViewModel) {
    val song = vm.currentSong.value;
    val dur = vm.playerDuration.floatValue.coerceAtLeast(1f)
    Column(
        modifier = Modifier.fillMaxWidth().background(AppDesign.secondaryColor)
            .clickable { if (song != null) vm.isNowPlayingFull.value = true }
            .padding(bottom = 8.dp)
    ) {
        Slider(
            value = vm.playerPosition.floatValue.coerceIn(0f, dur),
            onValueChange = { vm.seekTo(it) },
            valueRange = 0f..dur,
            colors = SliderDefaults.colors(
                thumbColor = JungleGreen,
                activeTrackColor = JungleGreen
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    song?.title ?: "No track",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    song?.artist ?: "Unknown artist",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            IconButton(onClick = { vm.toggleShuffle() }) {
                Icon(
                    Icons.Default.Shuffle,
                    null,
                    tint = if (vm.isShuffle.value) JungleGreen else Color.White
                )
            }
            IconButton(onClick = { vm.previousSong() }) {
                Icon(
                    Icons.Default.SkipPrevious,
                    null,
                    tint = Color.White
                )
            }
            IconButton(
                onClick = { vm.togglePlayPause() },
                enabled = song != null
            ) {
                Icon(
                    if (vm.isPlaying.value) Icons.Default.Pause else Icons.Default.PlayArrow,
                    null,
                    tint = JungleGreen,
                    modifier = Modifier.size(40.dp)
                )
            }
            IconButton(onClick = { vm.nextSong() }) {
                Icon(
                    Icons.Default.SkipNext,
                    null,
                    tint = Color.White
                )
            }
        }
    }
}
