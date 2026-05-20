package com.example.musicapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DuplicateDialog(vm: MusicViewModel) {
    AlertDialog(
        onDismissRequest = { vm.isDuplicateDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { Text("Duplicates Found", color = Color.White) },
        text = {
            Column(modifier = Modifier.heightIn(max = 500.dp)) {
                Text("The following songs appear to be duplicates. Which one would you like to keep?", color = Color.Gray, fontSize = 14.sp)
                Spacer(Modifier.height(16.dp))
                LazyColumn {
                    items(vm.duplicateGroups) { group ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${group.first().title} - ${group.first().artist}", color = JungleGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                group.forEach { song ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(song.path.substringAfterLast("/"), color = Color.White, fontSize = 12.sp, maxLines = 1)
                                            Text("${formatTime(song.duration)} • ${song.genre}", color = Color.Gray, fontSize = 10.sp)
                                        }
                                        IconButton(onClick = { 
                                            vm.deleteSong(song)
                                            vm.duplicateGroups.removeIf { it.contains(song) }
                                            if (vm.duplicateGroups.isEmpty()) vm.isDuplicateDialogVisible.value = false
                                        }) {
                                            Icon(Icons.Default.Delete, "Delete duplicate", tint = Color.Red, modifier = Modifier.size(20.dp))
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
    AlertDialog(
        onDismissRequest = { vm.isFilterDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { Text("Filter by Genre", color = Color.White) },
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
                        Text("All Genres", color = Color.White, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                items(vm.availableGenres) { genre ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.selectedGenreFilter.value = genre
                            vm.isFilterDialogVisible.value = false
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.selectedGenreFilter.value == genre,
                            onClick = {
                                vm.selectedGenreFilter.value = genre
                                vm.isFilterDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(genre, color = Color.White, modifier = Modifier.padding(start = 8.dp))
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
    AlertDialog(
        onDismissRequest = { vm.isEqDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { Text("Equalizer & Effects", color = Color.White) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Equalizer", color = Color.White)
                    Switch(
                        checked = vm.isEqualizerEnabled.value,
                        onCheckedChange = { vm.toggleEqualizer(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("Bass Boost", color = JungleGreen, fontWeight = FontWeight.Bold)
                Slider(
                    value = vm.bassBoostLevel.intValue.toFloat(),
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
                vm.getEqPresets().forEach { preset ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clickable(enabled = vm.isEqualizerEnabled.value) {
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
                            color = if (vm.isEqualizerEnabled.value) Color.White else Color.Gray,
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
    AlertDialog(
        onDismissRequest = { vm.isSortDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { Text("Sort By", color = Color.White) },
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
                        Text(
                            order,
                            color = Color.White,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isSortDialogVisible.value = false }) {
                Text(
                    "Cancel",
                    color = JungleGreen
                )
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
                        val displayText = when(order) {
                            "Name" -> "Name (A-Z)"
                            "Most Songs" -> "Most Songs First"
                            else -> order
                        }
                        Text(
                            displayText,
                            color = Color.White,
                            modifier = Modifier.padding(start = 8.dp)
                        )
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
fun ChoiceDialog(
    title: String,
    options: List<String>,
    selected: String,
    vm: MusicViewModel,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppDesign.secondaryColor,
        title = { Text(title, color = Color.White) },
        text = {
            Column {
                options.forEach { opt ->
                    Text(
                        text = opt,
                        color = if (selected == opt) JungleGreen else Color.White,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(opt) }
                            .padding(16.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "Close",
                    color = JungleGreen
                )
            }
        }
    )
}

@Composable
fun ShareDialog(vm: MusicViewModel) {
    val song = vm.songToShare.value ?: return
    val context = LocalContext.current
    
    AlertDialog(
        onDismissRequest = { vm.isShareDialogVisible.value = false },
        containerColor = AppDesign.secondaryColor,
        title = { 
            Column {
                Text("Where do you want to share?", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${song.title} - ${song.artist}", color = Color.Gray, fontSize = 14.sp)
            }
        },
        text = {
            Column {
                listOf("YouTube", "Spotify", "Google", "Music++").forEach { platform ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                            shareMusic(context, song, platform)
                            vm.isShareDialogVisible.value = false
                        },
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                when(platform) {
                                    "YouTube" -> Icons.Default.PlayCircle
                                    "Spotify" -> Icons.Default.MusicNote
                                    "Google" -> Icons.Default.Search
                                    else -> Icons.Default.Share
                                },
                                contentDescription = null,
                                tint = JungleGreen,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                platform,
                                color = Color.White,
                                modifier = Modifier.padding(start = 16.dp),
                                fontSize = 16.sp
                            )
                        }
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
