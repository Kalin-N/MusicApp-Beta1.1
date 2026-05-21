package com.example.musicapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DuplicateDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    AlertDialog(
        onDismissRequest = { vm.isDuplicateDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Duplicates Found", color = textColor) },
        text = {
            Column(modifier = Modifier.heightIn(max = 500.dp)) {
                Text("The following groups of songs appear to be duplicates.", color = Color.Gray, fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                LazyColumn {
                    items(vm.duplicateGroups) { group ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color.Black.copy(alpha = 0.3f) else Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                group.forEach { song ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            // Optional: play this specific version
                                        }.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.MusicNote, null, tint = JungleGreen, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(song.title, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text("${song.artist} • ${formatTime(song.duration)}", color = Color.Gray, fontSize = 11.sp)
                                        }
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = { vm.deleteSong(song) }) {
                                            Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isDuplicateDialogVisible.value = false }) {
                Text("Close", color = JungleGreen)
            }
        }
    )
}

@Composable
fun FilterDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    AlertDialog(
        onDismissRequest = { vm.isFilterDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Filter by Genre", color = textColor) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.selectedGenreFilter.value = null
                            vm.isFilterDialogVisible.value = false
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.selectedGenreFilter.value == null,
                            onClick = {
                                vm.selectedGenreFilter.value = null
                                vm.isFilterDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text("All Genres", color = textColor, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                items(vm.genres) { genre ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.selectedGenreFilter.value = genre.name
                            vm.isFilterDialogVisible.value = false
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.selectedGenreFilter.value == genre.name,
                            onClick = {
                                vm.selectedGenreFilter.value = genre.name
                                vm.isFilterDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(genre.name, color = textColor, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isFilterDialogVisible.value = false }) {
                Text("Close", color = JungleGreen)
            }
        }
    )
}

@Composable
fun EqualizerDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    val presets = vm.getEqPresets()
    
    AlertDialog(
        onDismissRequest = { vm.isEqDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Equalizer & Effects", color = textColor) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Equalizer", color = textColor)
                    Switch(
                        checked = vm.isEqualizerEnabled.value,
                        onCheckedChange = { vm.toggleEqualizer(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen)
                    )
                }
                Spacer(Modifier.height(16.dp))
                
                Text("Bass Boost", color = JungleGreen, fontWeight = FontWeight.Bold)
                Slider(
                    value = vm.bassBoostLevel.value.toFloat(),
                    onValueChange = { vm.setBassBoost(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = vm.isEqualizerEnabled.value,
                    colors = SliderDefaults.colors(
                        thumbColor = JungleGreen,
                        activeTrackColor = JungleGreen
                    )
                )
                
                Spacer(Modifier.height(16.dp))
                Text("Presets", color = JungleGreen, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                
                presets.forEach { preset ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = vm.isEqualizerEnabled.value) {
                            vm.setEqPreset(preset)
                        }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.selectedPreset.value == preset,
                            onClick = { vm.setEqPreset(preset) },
                            enabled = vm.isEqualizerEnabled.value,
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(
                            preset, 
                            color = if (vm.isEqualizerEnabled.value) textColor else Color.Gray,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.isEqDialogVisible.value = false
            }) { Text("Done", color = JungleGreen) }
        }
    )
}

@Composable
fun SortDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    AlertDialog(
        onDismissRequest = { vm.isSortDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Sort By", color = textColor) },
        text = {
            Column {
                listOf("Title", "Artist", "Genre", "Date Added", "Duration").forEach { order ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.setSortOrder(order); vm.isSortDialogVisible.value = false
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.currentSortOrder.value == order,
                            onClick = {
                                vm.setSortOrder(order); vm.isSortDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(order, color = textColor, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isSortDialogVisible.value = false }) {
                Text("Cancel", color = JungleGreen)
            }
        }
    )
}

@Composable
fun ArtistSortDialog(vm: MusicViewModel) {
    AlertDialog(
        onDismissRequest = { vm.isArtistSortDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { Text("Sort Artists By", color = Color.White) },
        text = {
            Column {
                listOf("Name", "Most Songs").forEach { order ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.setArtistSortOrder(order); vm.isArtistSortDialogVisible.value = false
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.artistSortOrder.value == order,
                            onClick = {
                                vm.setArtistSortOrder(order); vm.isArtistSortDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(order, color = Color.White, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isArtistSortDialogVisible.value = false }) {
                Text("Cancel", color = JungleGreen)
            }
        }
    )
}

@Composable
fun SleepTimerDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    AlertDialog(
        onDismissRequest = { vm.isSleepTimerDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccessTime, null, tint = JungleGreen)
                Spacer(Modifier.width(12.dp))
                Text("Sleep Timer", color = textColor)
            }
        },
        text = {
            Column {
                if (vm.isSleepTimerActive.value) {
                    Text("Timer active: ${vm.sleepTimerRemaining.value}", color = JungleGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        Card(
                            modifier = Modifier.size(60.dp).clickable {
                                vm.sleepTimerValue.value = mins.toFloat()
                                vm.startSleepTimer()
                                vm.isSleepTimerDialogVisible.value = false
                            },
                            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("$mins", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isSleepTimerDialogVisible.value = false }) {
                Text("Close", color = JungleGreen)
            }
        }
    )
}

@Composable
fun ReviewMusicDialog(vm: MusicViewModel) {
    AlertDialog(
        onDismissRequest = { vm.isReviewDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { Text("Review New Files", color = Color.White) },
        text = {
            Column(modifier = Modifier.heightIn(max = 500.dp)) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(vm.potentialMusic) { song ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f))
                        ) {
                            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, color = Color.White, fontSize = 14.sp, maxLines = 1)
                                    Text(song.artist, color = Color.Gray, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isReviewDialogVisible.value = false }) {
                Text("Later", color = Color.Gray)
            }
        }
    )
}

@Composable
fun ChoiceDialog(
    title: String,
    options: List<String>,
    selected: String,
    vm: MusicViewModel,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text(title, color = textColor) },
        text = {
            Column {
                options.forEach { opt ->
                    Text(
                        text = opt,
                        color = if (selected == opt) JungleGreen else textColor,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(opt) }
                            .padding(16.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = JungleGreen)
            }
        }
    )
}

@Composable
fun ShareDialog(vm: MusicViewModel) {
    val song = vm.songToShare.value ?: return
    AlertDialog(
        onDismissRequest = { vm.isShareDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { Text("Share Music", color = Color.White) },
        text = {
            Column {
                listOf("YouTube", "Spotify", "Google", "Music++").forEach { platform ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                            platformShareMusic(song, platform)
                            vm.isShareDialogVisible.value = false
                        },
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f))
                    ) {
                        Text(platform, color = Color.White, modifier = Modifier.padding(16.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isShareDialogVisible.value = false }) {
                Text("Cancel", color = JungleGreen)
            }
        }
    )
}
