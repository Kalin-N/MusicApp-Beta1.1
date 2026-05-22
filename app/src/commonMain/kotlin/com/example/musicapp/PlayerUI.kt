package com.example.musicapp

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NowPlayingFullView(vm: MusicViewModel) {
    val song = vm.currentSong.value ?: return
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var dragOffset by remember { mutableStateOf(0f) }
    var verticalDragOffset by remember { mutableStateOf(0f) }
    var showFullPlayerOptions by remember { mutableStateOf(false) }
    var showVolumeControl by remember { mutableStateOf(false) }
    var isTitleExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(bgColor)
    ) {
        // Blurred background artwork
        Box(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                PlatformCircularImage(
                    uri = song.customArt,
                    fallbackIcon = Icons.Default.MusicNote,
                    size = 1000,
                    isCircular = false,
                    songUriForFallback = song.uri
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor.copy(alpha = 0.7f))
                    .blur(60.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                if (verticalDragOffset > 150) vm.isNowPlayingFull.value = false
                                verticalDragOffset = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                verticalDragOffset += dragAmount.y
                            }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { 
                    vm.isNowPlayingFull.value = false
                }) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        null,
                        tint = textColor,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { vm.navigateToPlayingSource() }) {
                    Icon(Icons.Default.Explore, "Go to source", tint = JungleGreen)
                }
                IconButton(onClick = { vm.isHistoryVisible.value = true }) {
                    Icon(Icons.Default.History, "History", tint = textColor)
                }
                /*
                IconButton(onClick = { vm.isQueueVisible.value = true }) {
                    Icon(Icons.Default.PlaylistPlay, "Queue", tint = textColor)
                }
                */

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { 
                        showFullPlayerOptions = true
                    }) {
                        Icon(Icons.Default.MoreVert, null, tint = textColor)
                    }
                    Box {
                        IconButton(onClick = { showVolumeControl = !showVolumeControl }) {
                            Icon(
                                if (vm.volume.value > 0.6f) Icons.AutoMirrored.Filled.VolumeUp 
                                else if (vm.volume.value > 0.1f) Icons.AutoMirrored.Filled.VolumeDown 
                                else Icons.AutoMirrored.Filled.VolumeMute,
                                null,
                                tint = if (showVolumeControl) JungleGreen else textColor
                            )
                        }
                        
                        DropdownMenu(
                            expanded = showVolumeControl,
                            onDismissRequest = { showVolumeControl = false },
                            modifier = Modifier.width(60.dp).background(AppDesign.getSurfaceColor(isDark))
                        ) {
                            Column(
                                modifier = Modifier.height(200.dp).padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Slider(
                                    value = vm.volume.value,
                                    onValueChange = { vm.setVolume(it) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            rotationZ = -90f
                                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                                        }
                                        .width(180.dp),
                                    colors = SliderDefaults.colors(
                                        thumbColor = JungleGreen,
                                        activeTrackColor = JungleGreen,
                                        inactiveTrackColor = Color.Gray.copy(alpha = 0.3f)
                                    )
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    "${(vm.volume.value * 100).toInt()}%",
                                    color = textColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (showFullPlayerOptions) {
                AlertDialog(
                    onDismissRequest = { showFullPlayerOptions = false },
                    containerColor = AppDesign.getSurfaceColor(isDark),
                    title = { Text(song.title, color = textColor, maxLines = 1) },
                    text = {
                        Column {
                            OptionItem("Add to/Remove from Playlist", Icons.AutoMirrored.Filled.PlaylistAdd, isDark) {
                                vm.songToAddToPlaylist.value = song
                                showFullPlayerOptions = false
                            }
                            OptionItem("Edit", Icons.Default.Edit, isDark) {
                                vm.songToEdit.value = song
                                showFullPlayerOptions = false
                            }
                            OptionItem("Share", Icons.Default.Share, isDark) {
                                vm.songToShare.value = song
                                vm.isShareDialogVisible.value = true
                                showFullPlayerOptions = false
                            }
                            OptionItem("Delete", Icons.Default.Delete, isDark) {
                                vm.deleteSong(song)
                                showFullPlayerOptions = false
                                vm.isNowPlayingFull.value = false
                            }
                        }
                    },
                    confirmButton = {}
                )
            }

            Spacer(Modifier.height(32.dp))

            // Area 2: Cover Art (Swipe left/right only)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(1f)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                if (dragOffset > 100) vm.previousSong()
                                else if (dragOffset < -100) vm.nextSong()
                                dragOffset = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffset += dragAmount.x
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                /* 
                // Background Visualizer (Hidden for now)
                BackgroundVisualizer(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 20.dp),
                    color = JungleGreen,
                    opacity = 0.6f,
                    barCount = 60,
                    data = vm.visualizerData
                )
                */
                
                // The Album Art
                Box(
                    modifier = Modifier
                        .fillMaxSize() // Fill the available space
                        .clip(RoundedCornerShape(24.dp))
                        .background(AppDesign.secondaryColor)
                ) {
                    PlatformCircularImage(
                        uri = song.customArt,
                        fallbackIcon = Icons.Default.MusicNote,
                        size = 350,
                        isCircular = false,
                        songUriForFallback = song.uri
                    )
                }
            }

            // Area 3: Info & Controls (Swipe up for Lyrics)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                if (verticalDragOffset < -150) {
                                    vm.fetchLyrics(song)
                                    vm.isLyricsVisible.value = true
                                }
                                verticalDragOffset = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                verticalDragOffset += dragAmount.y
                            }
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            song.title,
                            color = textColor,
                            fontSize = if (isTitleExpanded) 20.sp else 24.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = if (isTitleExpanded) 5 else 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.clickable { isTitleExpanded = !isTitleExpanded }
                        )
                        Text(
                            song.artist + if (song.album.isNotEmpty()) ", ${song.album}" else "",
                            color = JungleGreen,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = if (isTitleExpanded) 3 else 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.clickable { isTitleExpanded = !isTitleExpanded }
                        )
                    }
                    
                    IconButton(onClick = { vm.toggleFavorite(song) }) {
                        Icon(
                            if (vm.isSongFavorite(song)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            null,
                            tint = if (vm.isSongFavorite(song)) JungleGreen else textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                // Progress
                val dur = vm.playerDuration.value.coerceAtLeast(1f)
                Slider(
                    value = vm.playerPosition.value.coerceIn(0f, dur),
                    onValueChange = { vm.seekTo(it) },
                    valueRange = 0f..dur,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = JungleGreen,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        platformFormatTime(vm.playerPosition.value.toLong()),
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                    Text(platformFormatTime(dur.toLong()), color = Color.Gray, fontSize = 12.sp)
                }

                Spacer(Modifier.height(32.dp))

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
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = { vm.previousSong() }) {
                        Icon(
                            Icons.Default.SkipPrevious,
                            null,
                            tint = textColor,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    IconButton(onClick = { vm.togglePlayPause() }) {
                        Icon(
                            if (vm.isPlaying.value) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,
                            null,
                            tint = JungleGreen,
                            modifier = Modifier.size(72.dp)
                        )
                    }
                    IconButton(onClick = { vm.nextSong() }) {
                        Icon(
                            Icons.Default.SkipNext,
                            null,
                            tint = textColor,
                            modifier = Modifier.size(40.dp)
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
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                
                Spacer(Modifier.height(32.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { vm.isEqDialogVisible.value = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Tune, null, tint = JungleGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Audio FX", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.width(24.dp))
                    TextButton(onClick = { vm.isSleepTimerDialogVisible.value = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccessTime, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (vm.isSleepTimerActive.value) vm.sleepTimerRemaining.value else "30 min", color = Color.Gray, fontSize = 12.sp)
                        }
                    }

                    // Next Song Preview (Right of Sleep Timer) - IT'S COOL, KEEPING IT!
                    val nextSong = remember(song, vm.currentQueue.size, vm.isShuffle.value, vm.repeatMode.value) {
                        val idx = vm.currentQueue.indexOfFirst { it.id == song.id }
                        if (idx != -1 && idx < vm.currentQueue.size - 1) {
                            vm.currentQueue[idx + 1]
                        } else if (vm.repeatMode.value == "ALL" && vm.currentQueue.isNotEmpty()) {
                            vm.currentQueue[0]
                        } else null
                    }

                    if (nextSong != null) {
                        Spacer(Modifier.width(24.dp))
                        Column(
                            modifier = Modifier.widthIn(max = 100.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text("NEXT", color = JungleGreen, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Text(
                                nextSong.title, 
                                color = Color.Gray, 
                                fontSize = 11.sp, 
                                maxLines = 1, 
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        /*
        // Queue Overlay (Hidden for now due to bugs)
        AnimatedVisibility(
            visible = vm.isQueueVisible.value,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(bgColor.copy(alpha = 0.95f)).padding(24.dp)) {
                Column {
                    Spacer(Modifier.height(48.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Up Next", color = JungleGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.isQueueVisible.value = false }) {
                            Icon(Icons.Default.Close, null, tint = textColor)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    val lazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
                    
                    // Auto-scroll to current song when menu opens
                    LaunchedEffect(vm.isQueueVisible.value) {
                        if (vm.isQueueVisible.value) {
                            val idx = vm.currentQueue.indexOfFirst { it.id == vm.currentSong.value?.id }
                            if (idx != -1) lazyListState.animateScrollToItem(idx)
                        }
                    }

                    LazyColumn(state = lazyListState) {
                        itemsIndexed(vm.currentQueue, key = { _, s -> "${s.id}_${s.title}" }) { index, qSong ->
                            val isCurrent = qSong.id == vm.currentSong.value?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.playSong(qSong, vm.currentQueue) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${index + 1}", color = if (isCurrent) JungleGreen else Color.Gray, modifier = Modifier.width(32.dp), fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        qSong.title, 
                                        color = if (isCurrent) JungleGreen else textColor, 
                                        fontSize = 16.sp, 
                                        maxLines = 1,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(qSong.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
                                }
                                if (isCurrent) {
                                    Icon(Icons.Default.PlayArrow, null, tint = JungleGreen, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        */

        // Lyrics Overlay
        AnimatedVisibility(
            visible = vm.isLyricsVisible.value,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(bgColor.copy(alpha = 0.95f))
                    .padding(24.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lyrics", color = JungleGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            vm.isLyricsVisible.value = false
                        }) { Icon(Icons.Default.Close, null, tint = textColor) }
                    }
                    Spacer(Modifier.height(24.dp))
                    if (vm.isLyricsLoading.value) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = JungleGreen) }
                    } else {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            Text(
                                vm.currentLyrics.value ?: "No lyrics available.",
                                color = textColor,
                                fontSize = 18.sp,
                                lineHeight = 28.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerBottomBar(vm: MusicViewModel) {
    val song = vm.currentSong.value;
    val dur = vm.playerDuration.value.coerceAtLeast(1f)
    val isDark = vm.darkMode.value
    val surfaceColor = AppDesign.getSurfaceColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var dragOffsetX by remember { mutableStateOf(0f) }

    Column(
        modifier = Modifier.fillMaxWidth().background(surfaceColor)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetX += dragAmount.x
                        if (dragAmount.y < -15 && song != null) {
                            vm.isNowPlayingFull.value = true
                        }
                    },
                    onDragEnd = {
                        if (dragOffsetX > 100) {
                            vm.previousSong()
                        } else if (dragOffsetX < -100) {
                            vm.nextSong()
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = {
                        dragOffsetX = 0f
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { if (song != null) vm.isNowPlayingFull.value = true }
                )
            }
            .padding(bottom = 8.dp)
    ) {
        Slider(
            value = vm.playerPosition.value.coerceIn(0f, dur),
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
                    color = textColor,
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
                Icon(Icons.Default.Shuffle, null, tint = if (vm.isShuffle.value) JungleGreen else textColor)
            }
            IconButton(onClick = { vm.previousSong() }) {
                Icon(Icons.Default.SkipPrevious, null, tint = textColor)
            }
            IconButton(onClick = { vm.togglePlayPause() }, enabled = song != null) {
                Icon(if (vm.isPlaying.value) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = JungleGreen, modifier = Modifier.size(40.dp))
            }
            IconButton(onClick = { vm.nextSong() }) {
                Icon(Icons.Default.SkipNext, null, tint = textColor)
            }
        }
    }
}


