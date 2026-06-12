package com.example.musicapp

import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun AdaptiveMiniPlayer(vm: MusicViewModel) {
    if (!vm.isAdaptivePlayerEnabled.value) return
    
    val song = vm.currentSong.value ?: return
    
    // АДАПТИВНА ЛОГИКА (Само за плаващия режим)
    var offset by vm.miniPlayerOffset
    var targetWidth by vm.miniPlayerWidth
    val animatedWidth by animateDpAsState(targetWidth.dp)

    Box(
        modifier = Modifier
            .offset { IntOffset(offset.first.roundToInt(), offset.second.roundToInt()) }
            .width(animatedWidth)
            .height(160.dp)
            .shadow(20.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black)
            .pointerInput(Unit) {} // Блокира докосванията да не минават към библиотеката отдолу
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offset = Pair(offset.first + dragAmount.x, offset.second + dragAmount.y)
                    },
                    onDragEnd = {
                        val x = offset.first
                        val y = offset.second
                        
                        if (y > 400f && x < 250f) {
                            targetWidth = 340f
                            offset = Pair(20f, 600f)
                        } else {
                            targetWidth = 280f
                        }
                        
                        vm.saveMiniPlayerPosition(offset.first, offset.second)
                        vm.saveMiniPlayerWidth(targetWidth)
                    }
                )
            }
    ) {
        MiniPlayerContent(vm, onClose = { vm.saveAdaptivePlayerEnabled(false) })
    }
}

@Composable
fun MiniPlayerContent(vm: MusicViewModel, onClose: (() -> Unit)? = null) {
    val song = vm.currentSong.value ?: return
    val dur = vm.playerDuration.value.coerceAtLeast(1f)
    val textColor = Color.White

    var sliderPos by remember(song) { mutableStateOf(vm.playerPosition.value) }
    val isDragging = remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))) {
        // Плътен фон, който не пропуска нещата отзад, но запазва лек блясък
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212).copy(alpha = 0.95f)))
        
        // Твоят оригинален дизайн с динамичен фон (вече върху плътна основа)
        Box(modifier = Modifier.fillMaxSize().blur(15.dp).graphicsLayer(alpha = 0.4f)) {
            PlatformCircularImage(
                uri = song.customArt,
                fallbackIcon = Icons.Default.MusicNote,
                size = 600,
                isCircular = false,
                songUriForFallback = song.uri
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            // Бутон за затваряне (X) - показва се само ако е подаден callback
            if (onClose != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onClose, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .clickable { 
                        vm.isNowPlayingFull.value = true 
                        if (vm.isDesktop) {
                            vm.saveAdaptivePlayerEnabled(false)
                        }
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(50.dp),
                    shadowElevation = 8.dp,
                    color = Color.Black.copy(alpha = 0.2f)
                ) {
                    PlatformCircularImage(
                        uri = song.customArt,
                        fallbackIcon = Icons.Default.MusicNote,
                        size = 80,
                        isCircular = false,
                        songUriForFallback = song.uri
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song.title, 
                        color = textColor, 
                        fontSize = 14.sp, 
                        fontWeight = FontWeight.Black, 
                        maxLines = 1, 
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song.artist, 
                        color = textColor.copy(alpha = 0.7f), 
                        fontSize = 11.sp, 
                        maxLines = 1, 
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Slider(
                value = if (isDragging.value) sliderPos else vm.playerPosition.value.coerceIn(0f, dur),
                onValueChange = { 
                    isDragging.value = true
                    sliderPos = it 
                },
                onValueChangeFinished = {
                    isDragging.value = false
                    vm.seekTo(sliderPos)
                },
                valueRange = 0f..dur,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = JungleGreen,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                ),
                modifier = Modifier.height(32.dp).fillMaxWidth().padding(horizontal = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                var showOptions by remember { mutableStateOf(false) }

                Box {
                    IconButton(onClick = { showOptions = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.MoreVert, null, tint = textColor, modifier = Modifier.size(20.dp))
                    }

                    DropdownMenu(
                        expanded = showOptions,
                        onDismissRequest = { showOptions = false },
                        modifier = Modifier.background(Color(0xFF1E1E1E).copy(alpha = 0.9f))
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (vm.isSongFavorite(song)) "Remove Favorite" else "Add Favorite", color = Color.White) },
                            leadingIcon = { 
                                Icon(
                                    if (vm.isSongFavorite(song)) Icons.Default.Favorite else Icons.Default.FavoriteBorder, 
                                    null, 
                                    tint = if (vm.isSongFavorite(song)) JungleGreen else Color.Gray
                                ) 
                            },
                            onClick = { 
                                vm.toggleFavorite(song)
                                showOptions = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Archive", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Archive, null, tint = Color.Gray) },
                            onClick = { 
                                vm.archiveSong(song)
                                showOptions = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = Color.Red) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color.Red) },
                            onClick = { 
                                vm.deleteSong(song)
                                showOptions = false
                            }
                        )
                    }
                }

                IconButton(onClick = { vm.previousSong() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.SkipPrevious, null, tint = textColor, modifier = Modifier.size(22.dp))
                }
                
                Surface(
                    onClick = { vm.togglePlayPause() },
                    shape = CircleShape,
                    color = JungleGreen,
                    modifier = Modifier.size(40.dp),
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (vm.isPlaying.value) Icons.Default.Pause else Icons.Default.PlayArrow,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(onClick = { vm.nextSong() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.SkipNext, null, tint = textColor, modifier = Modifier.size(22.dp))
                }

                IconButton(
                    onClick = { 
                        if (vm.songToAddToPlaylist.value == song) vm.songToAddToPlaylist.value = null
                        else vm.songToAddToPlaylist.value = song 
                    }, 
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        if (vm.songToAddToPlaylist.value == song) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.PlaylistAdd, 
                        null, 
                        tint = if (vm.songToAddToPlaylist.value == song) JungleGreen else textColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NowPlayingFullView(vm: MusicViewModel) {
    val song = vm.currentSong.value ?: return
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    var showFullPlayerOptions by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {}) {
        // Нов динамичен фон с плавно движещи се цветни кръгове от обложката
        AnimatedMeshBackground(song, vm.isPlaying.value)
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Горна лента с контроли
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { vm.isNowPlayingFull.value = false }) {
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.navigateToPlayingSource() }) {
                        Icon(Icons.Default.Explore, null, tint = Color.White.copy(alpha = 0.8f))
                    }
                    IconButton(onClick = { vm.isHistoryVisible.value = true }) {
                        Icon(Icons.Default.History, null, tint = Color.White.copy(alpha = 0.8f))
                    }
                    IconButton(onClick = { showFullPlayerOptions = true }) {
                        Icon(Icons.Default.MoreVert, null, tint = Color.White)
                    }
                }
            }

            // Центрирано съдържание
            Column(
                modifier = Modifier.weight(1f).widthIn(max = 500.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Обложка
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(1f)
                        .padding(10.dp),
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 20.dp,
                    color = AppDesign.secondaryColor
                ) {
                    PlatformCircularImage(
                        uri = song.customArt,
                        fallbackIcon = Icons.Default.MusicNote,
                        size = 400,
                        isCircular = false,
                        songUriForFallback = song.uri
                    )
                }

                Spacer(Modifier.height(24.dp))

                // Информация за песента
                Text(
                    song.title,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(Modifier.height(4.dp))
                
                Text(
                    song.artist,
                    color = AppDesign.accentColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(24.dp))

                // Прогрес и контроли
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                    val dur = vm.playerDuration.value.coerceAtLeast(1f)
                    var sliderPos by remember(vm.currentSong.value) { mutableStateOf(vm.playerPosition.value) }
                    val isDragging = remember { mutableStateOf(false) }

                    Slider(
                        value = if (isDragging.value) sliderPos else vm.playerPosition.value.coerceIn(0f, dur),
                        onValueChange = { 
                            isDragging.value = true
                            sliderPos = it 
                        },
                        onValueChangeFinished = {
                            isDragging.value = false
                            vm.seekTo(sliderPos)
                        },
                        valueRange = 0f..dur,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = JungleGreen,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(platformFormatTime((if (isDragging.value) sliderPos else vm.playerPosition.value).toLong()), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        Text(platformFormatTime(dur.toLong()), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { vm.previousSong() }) {
                            Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(42.dp))
                        }
                        Spacer(Modifier.width(24.dp))
                        IconButton(onClick = { vm.togglePlayPause() }) {
                            Icon(
                                if (vm.isPlaying.value) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,
                                null,
                                tint = JungleGreen,
                                modifier = Modifier.size(80.dp)
                            )
                        }
                        Spacer(Modifier.width(24.dp))
                        IconButton(onClick = { vm.nextSong() }) {
                            Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(42.dp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { vm.toggleFavorite(song) }) {
                            Icon(
                                if (vm.isSongFavorite(song)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                null,
                                tint = if (vm.isSongFavorite(song)) JungleGreen else Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(onClick = { vm.toggleShuffle() }) {
                            Icon(
                                Icons.Default.Shuffle, 
                                null, 
                                tint = if (vm.isShuffle.value) JungleGreen else Color.White.copy(alpha = 0.5f), 
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(onClick = { vm.isLyricsVisible.value = true }) {
                            Icon(
                                Icons.Default.Mic, 
                                null, 
                                tint = if (vm.currentLyrics.value != null) JungleGreen else Color.White.copy(alpha = 0.5f), 
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(onClick = { vm.toggleRepeatMode() }) {
                            Icon(
                                if (vm.repeatMode.value == "ONE") Icons.Default.RepeatOne else Icons.Default.Repeat,
                                null,
                                tint = if (vm.repeatMode.value == "ONE") JungleGreen else Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    // Volume Control
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (vm.volume.value > 0.8f) Icons.AutoMirrored.Filled.VolumeUp else if (vm.volume.value > 0.4f) Icons.AutoMirrored.Filled.VolumeUp else if (vm.volume.value > 0f) Icons.AutoMirrored.Filled.VolumeDown else Icons.AutoMirrored.Filled.VolumeOff,
                            null,
                            tint = if (vm.volume.value > 0.8f) Color.Red else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                        
                        Slider(
                            value = vm.volume.value,
                            onValueChange = { vm.setVolume(it) },
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = if (vm.volume.value > 0.8f) Color.Red else Color.White,
                                activeTrackColor = if (vm.volume.value > 0.8f) Color.Red else JungleGreen,
                                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
                            )
                        )

                        if (vm.volume.value > 0.8f) {
                            Text(
                                "HIGH",
                                color = Color.Red,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
            
            // Долна лента (EQ)
            Box(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = { vm.isEqDialogVisible.value = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, null, tint = JungleGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("AUDIO FX", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (showFullPlayerOptions) {
            AlertDialog(
                onDismissRequest = { showFullPlayerOptions = false },
                containerColor = AppDesign.getSurfaceColor(isDark),
                title = { Text(song.title, color = Color.White, maxLines = 1) },
                text = {
                    Column {
                        OptionItem("Add to Playlist", Icons.AutoMirrored.Filled.PlaylistAdd, isDark) {
                            vm.songToAddToPlaylist.value = song
                            showFullPlayerOptions = false
                        }
                        OptionItem("Edit", Icons.Default.Edit, isDark) {
                            vm.songToEdit.value = song
                            showFullPlayerOptions = false
                        }
                        OptionItem("Archive", Icons.Default.Archive, isDark) {
                            vm.archiveSong(song)
                            showFullPlayerOptions = false
                        }
                        OptionItem("Delete", Icons.Default.Delete, isDark) {
                            vm.deleteSong(song)
                            showFullPlayerOptions = false
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showFullPlayerOptions = false }) {
                        Text("Close", color = JungleGreen)
                    }
                }
            )
        }
    }
}

@Composable
fun PlayerBottomBar(vm: MusicViewModel) {
    val song = vm.currentSong.value
    val dur = vm.playerDuration.value.coerceAtLeast(1f)
    val isDark = vm.darkMode.value
    val surfaceColor = AppDesign.getSurfaceColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(surfaceColor)
            .clickable { if (song != null) vm.isNowPlayingFull.value = true }
    ) {
        // Функционална лента за прогрес с времена отстрани
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                platformFormatTime(vm.playerPosition.value.toLong()),
                color = JungleGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(35.dp)
            )

            var sliderPos by remember(song) { mutableStateOf(vm.playerPosition.value) }
            val isDragging = remember { mutableStateOf(false) }

            Slider(
                value = if (isDragging.value) sliderPos else vm.playerPosition.value.coerceIn(0f, dur),
                onValueChange = { 
                    isDragging.value = true
                    sliderPos = it 
                },
                onValueChangeFinished = {
                    isDragging.value = false
                    vm.seekTo(sliderPos)
                },
                valueRange = 0f..dur,
                colors = SliderDefaults.colors(
                    thumbColor = JungleGreen,
                    activeTrackColor = JungleGreen,
                    inactiveTrackColor = textColor.copy(alpha = 0.1f)
                ),
                modifier = Modifier.weight(1f).height(24.dp)
            )

            Text(
                platformFormatTime(dur.toLong()),
                color = textColor.copy(alpha = 0.5f),
                fontSize = 10.sp,
                modifier = Modifier.width(35.dp),
                textAlign = TextAlign.End
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Информация за песента (ляво)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (song != null) {
                    IconButton(onClick = { vm.toggleFavorite(song) }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (vm.isSongFavorite(song)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            null,
                            tint = if (vm.isSongFavorite(song)) JungleGreen else textColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(44.dp),
                    color = Color.Gray.copy(alpha = 0.1f)
                ) {
                    PlatformCircularImage(
                        uri = song?.customArt,
                        fallbackIcon = Icons.Default.MusicNote,
                        size = 44,
                        isCircular = false,
                        songUriForFallback = song?.uri
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        song?.title ?: Res.no_track,
                        color = textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song?.artist ?: "Unknown artist",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Контроли (дясно)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { vm.toggleShuffle() }) {
                    Icon(
                        Icons.Default.Shuffle, 
                        null, 
                        tint = if (vm.isShuffle.value) JungleGreen else textColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { vm.previousSong() }) {
                    Icon(Icons.Default.SkipPrevious, null, tint = textColor, modifier = Modifier.size(24.dp))
                }
                
                Surface(
                    onClick = { if (song != null) vm.togglePlayPause() },
                    shape = CircleShape,
                    color = JungleGreen.copy(alpha = 0.1f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (vm.isPlaying.value) Icons.Default.Pause else Icons.Default.PlayArrow,
                            null,
                            tint = JungleGreen,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                IconButton(onClick = { vm.nextSong() }) {
                    Icon(Icons.Default.SkipNext, null, tint = textColor, modifier = Modifier.size(24.dp))
                }
                IconButton(onClick = { if (song != null) vm.isNowPlayingFull.value = true }) {
                    Icon(Icons.Default.OpenInFull, null, tint = textColor.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
