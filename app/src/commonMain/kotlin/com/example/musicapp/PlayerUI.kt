package com.example.musicapp

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

    Box(modifier = Modifier.fillMaxSize().background(bgColor)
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
                        tint = textColor,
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
                IconButton(onClick = { vm.isQueueVisible.value = true }) {
                    Icon(Icons.Default.PlaylistPlay, "Queue", tint = textColor)
                }
            }

            Spacer(Modifier.height(40.dp))

            // Cover Art
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    .clip(RoundedCornerShape(24.dp)).background(AppDesign.secondaryColor)
            ) {
                PlatformCircularImage(
                    uri = song.customArt,
                    fallbackIcon = Icons.Default.MusicNote,
                    size = 300,
                    songUriForFallback = song.uri
                )
            }

            Spacer(Modifier.height(40.dp))

            Text(
                song.title,
                color = textColor,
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
            val dur = vm.playerDuration.value.coerceAtLeast(1f)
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    platformFormatTime(vm.playerPosition.value.toLong()),
                    color = Color.Gray,
                    fontSize = 12.sp
                )
                Text(platformFormatTime(dur.toLong()), color = Color.Gray, fontSize = 12.sp)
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
                        tint = textColor,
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
                        tint = textColor,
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
            Spacer(Modifier.height(40.dp))
        }

        // Queue Overlay
        AnimatedVisibility(
            visible = vm.isQueueVisible.value,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxSize().background(bgColor.copy(alpha = 0.95f)).padding(24.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Up Next", color = JungleGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.isQueueVisible.value = false }) {
                            Icon(Icons.Default.Close, null, tint = textColor)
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
                                    Text(qSong.title, color = if (isCurrent) JungleGreen else textColor, fontSize = 16.sp, maxLines = 1)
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

    Column(
        modifier = Modifier.fillMaxWidth().background(surfaceColor)
            .clickable { if (song != null) vm.isNowPlayingFull.value = true }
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
