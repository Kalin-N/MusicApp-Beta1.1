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
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { vm.isLoginVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = {
            Text(
                if (isRegister) "Create Account" else "Login",
                color = textColor,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (isRegister) "Join Music++ to sync your library." else "Welcome back to Music++.",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(16.dp))

                if (isRegister) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JungleGreen,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JungleGreen,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    )
                )
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JungleGreen,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    )
                )

                Spacer(Modifier.height(16.dp))
                TextButton(
                    onClick = { isRegister = !isRegister },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        if (isRegister) "Already have an account? Login" else "New here? Create an account",
                        color = JungleGreen
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isRegister) {
                        vm.register(email, password, name)
                    } else {
                        vm.login(email, password)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = JungleGreen),
                enabled = email.isNotEmpty() && password.isNotEmpty() && (!isRegister || name.isNotEmpty())
            ) {
                Text(if (isRegister) "Register" else "Login")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.isLoginVisible.value = false }) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}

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
                listOf("Name A-Z", "By Artist", "Recently Added").forEach { order ->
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
                        val displayName = when(order) {
                            "Name A-Z" -> "Name A-Z"
                            "By Artist" -> "By Artist"
                            else -> order
                        }
                        Text(displayName, color = textColor, modifier = Modifier.padding(start = 8.dp))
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
fun AlbumSortDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    AlertDialog(
        onDismissRequest = { vm.isAlbumSortDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Sort Albums By", color = textColor) },
        text = {
            Column {
                listOf("Name", "Artist").forEach { order ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.setAlbumSortOrder(order); vm.isAlbumSortDialogVisible.value = false
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.albumSortOrder.value == order,
                            onClick = {
                                vm.setAlbumSortOrder(order); vm.isAlbumSortDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(order, color = textColor, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isAlbumSortDialogVisible.value = false }) {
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
    var customMinutes by remember { mutableStateOf("") }
    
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
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active: ${vm.sleepTimerRemaining.value}", color = JungleGreen, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { vm.cancelSleepTimer() }) {
                            Text("Cancel", color = Color.Red)
                        }
                    }
                }
                
                Text("Quick Select", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        Card(
                            modifier = Modifier.size(60.dp).clickable {
                                vm.sleepTimerValue.value = mins.toFloat()
                                vm.startSleepTimer()
                                vm.isSleepTimerDialogVisible.value = false
                            },
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("$mins", color = textColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                
                Spacer(Modifier.height(24.dp))
                Text("Manual Mode", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = customMinutes,
                        onValueChange = { if (it.length <= 3 && it.all { char -> char.isDigit() }) customMinutes = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Mins", color = Color.Gray) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f),
                            unfocusedContainerColor = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f),
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Button(
                        onClick = {
                            val mins = customMinutes.toFloatOrNull() ?: 0f
                            if (mins > 0) {
                                vm.sleepTimerValue.value = mins
                                vm.startSleepTimer()
                                vm.isSleepTimerDialogVisible.value = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JungleGreen),
                        enabled = customMinutes.isNotEmpty()
                    ) {
                        Text("Set")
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
fun FolderMenuDialog(vm: MusicViewModel) {
    val folder = vm.folderToManage.value ?: return
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    var showPlaylistSelection by remember { mutableStateOf(false) }
    var showShareOptions by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }

    if (showIconPicker) {
        val icons = listOf(
            "folder" to Icons.Default.Folder,
            "bass" to Icons.Default.Speaker,
            "rock" to Icons.Default.MusicNote,
            "party" to Icons.Default.Celebration,
            "chill" to Icons.Default.Spa,
            "gym" to Icons.Default.FitnessCenter,
            "car" to Icons.Default.DirectionsCar,
            "work" to Icons.Default.Work,
            "school" to Icons.Default.School,
            "night" to Icons.Default.Nightlife,
            "travel" to Icons.Default.Flight,
            "heart" to Icons.Default.Favorite,
            "head" to Icons.Default.Headphones,
            "star" to Icons.Default.Star,
            "cloud" to Icons.Default.Cloud,
            "fire" to Icons.Default.Whatshot,
            "game" to Icons.Default.Gamepad,
            "coffee" to Icons.Default.Coffee,
            "worship" to Icons.Default.SelfImprovement,
            "church" to Icons.Default.Church
        )
        AlertDialog(
            onDismissRequest = { showIconPicker = false },
            containerColor = AppDesign.getSurfaceColor(isDark),
            title = { Text("Select Folder Icon", color = textColor) },
            text = {
                Column {
                    icons.chunked(4).forEach { rowIcons ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            rowIcons.forEach { (name, icon) ->
                                IconButton(onClick = { 
                                    vm.setFolderIcon(folder, name)
                                    showIconPicker = false
                                    vm.isFolderMenuVisible.value = false
                                }) {
                                    Icon(icon, null, tint = JungleGreen, modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showPlaylistSelection) {
        PlaylistSelectionDialog(
            vm = vm,
            onPlaylistSelected = { playlist ->
                vm.addFolderToPlaylist(folder, playlist)
                vm.isFolderMenuVisible.value = false
            },
            onRemoveFromPlaylist = { playlist ->
                vm.removeFolderFromPlaylist(folder, playlist)
                vm.isFolderMenuVisible.value = false
            },
            onDismiss = { showPlaylistSelection = false }
        )
    }

    if (showShareOptions) {
        AlertDialog(
            onDismissRequest = { showShareOptions = false },
            containerColor = AppDesign.getSurfaceColor(isDark),
            title = { Text("Share Folder", color = textColor) },
            text = {
                Column {
                    listOf("YouTube", "Spotify", "Google", "Music++").forEach { platform ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                                // Simplified: sharing the folder name for now
                                // In a real app, you might share a generated playlist link
                                platformShareMusic(Song(0, folder.name, "Various", "", "", 0, "", "", false), platform)
                                showShareOptions = false
                                vm.isFolderMenuVisible.value = false
                            },
                            colors = CardDefaults.cardColors(containerColor = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f))
                        ) {
                            Text(platform, color = textColor, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showShareOptions = false }) {
                    Text("Cancel", color = JungleGreen)
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = { vm.isFolderMenuVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text(folder.name, color = textColor, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                MenuOption("Change Icon", Icons.Default.Palette, textColor) {
                    showIconPicker = true
                }
                MenuOption("Add to/Remove from Playlist", Icons.AutoMirrored.Filled.PlaylistAdd, textColor) {
                    showPlaylistSelection = true
                }
                MenuOption("Delete Folder", Icons.Default.Delete, Color.Red) {
                    vm.deleteFolder(folder)
                    vm.isFolderMenuVisible.value = false
                }
                MenuOption("Share", Icons.Default.Share, textColor) {
                    showShareOptions = true
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isFolderMenuVisible.value = false }) {
                Text("Close", color = JungleGreen)
            }
        }
    )
}

@Composable
fun PlaylistSelectionDialog(
    vm: MusicViewModel,
    onPlaylistSelected: (Playlist) -> Unit,
    onRemoveFromPlaylist: (Playlist) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Select Playlist", color = textColor) },
        text = {
            Column {
                val songToAddToPlaylist = vm.songToAddToPlaylist.value
                val folderToManage = vm.folderToManage.value
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(vm.playlists) { playlist ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(playlist.name, color = textColor, modifier = Modifier.weight(1f))
                            Row {
                                val isInPlaylist = if (songToAddToPlaylist != null) {
                                    playlist.songs.any { it.id == songToAddToPlaylist.id }
                                } else if (folderToManage != null) {
                                    val folderIds = folderToManage.songs.map { it.id }.toSet()
                                    playlist.songs.any { it.id in folderIds }
                                } else false

                                IconButton(onClick = { onPlaylistSelected(playlist) }) {
                                    Icon(
                                        if (isInPlaylist) Icons.Default.CheckCircle else Icons.Default.Add, 
                                        "Add", 
                                        tint = if (isInPlaylist) JungleGreen else textColor
                                    )
                                }
                                if (isInPlaylist) {
                                    IconButton(onClick = { onRemoveFromPlaylist(playlist) }) {
                                        Icon(Icons.Default.RemoveCircle, "Remove", tint = Color.Red)
                                    }
                                }
                            }
                        }
                    }
                    if (vm.playlists.isEmpty()) {
                        item {
                            Text("No playlists created", color = Color.Gray, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = JungleGreen)
            }
        }
    )
}

@Composable
fun MenuOption(title: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(title, color = color, fontSize = 16.sp)
    }
}

@Composable
fun SkipDetectionDialog(vm: MusicViewModel) {
    val song = vm.songToReviewForDeletion.value ?: return
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)

    AlertDialog(
        onDismissRequest = { vm.isSkipDetectionDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Don't like this song?", color = textColor, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "You've skipped '${song.title}' multiple times recently. Would you like to remove it from your library?",
                    color = textColor,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Delete, null, tint = Color.Red, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("This will permanently delete the file.", color = Color.Gray, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        vm.archiveSong(song)
                        vm.isSkipDetectionDialogVisible.value = false
                        vm.songToReviewForDeletion.value = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
                ) {
                    Text("Archive", color = Color.White)
                }
                
                Button(
                    onClick = {
                        vm.deleteSong(song)
                        vm.isSkipDetectionDialogVisible.value = false
                        vm.songToReviewForDeletion.value = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete", color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    vm.skipCounts[song.id] = 0 // Reset counter
                    vm.isSkipDetectionDialogVisible.value = false
                    vm.songToReviewForDeletion.value = null
                }
            ) {
                Text("Keep it", color = JungleGreen)
            }
        }
    )
}

@Composable
fun EditSongDialog(vm: MusicViewModel) {
    val song = vm.songToEdit.value ?: return
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    
    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.artist) }
    var artUrl by remember { mutableStateOf(song.customArt ?: "") }

    AlertDialog(
        onDismissRequest = { vm.songToEdit.value = null },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = { Text("Edit", color = textColor, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Song Title", color = Color.Gray, fontSize = 12.sp)
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                        unfocusedContainerColor = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    )
                )
                
                Spacer(Modifier.height(16.dp))
                
                Text("Artist", color = Color.Gray, fontSize = 12.sp)
                TextField(
                    value = artist,
                    onValueChange = { artist = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                        unfocusedContainerColor = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    )
                )

                Spacer(Modifier.height(24.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlatformCircularImage(
                        uri = if (artUrl.isNotEmpty()) artUrl else song.customArt,
                        fallbackIcon = Icons.Default.MusicNote,
                        size = 64,
                        isCircular = false,
                        songUriForFallback = song.uri
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Button(
                            onClick = {
                                // Fallback for commonMain where Uri.encode might not be available directly
                                val query = "$title $artist artwork".replace(" ", "+")
                                platformOpenLink("https://www.google.com/search?q=$query&tbm=isch", "")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
                        ) {
                            Text("Search Artwork")
                        }
                        TextButton(onClick = { 
                            // This would ideally interact with a clipboard manager
                            // For simplicity, we can let user paste into a small field or handle via a state
                        }) {
                            Text("Paste URL below", color = JungleGreen, fontSize = 11.sp)
                        }
                    }
                }
                
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = artUrl,
                    onValueChange = { artUrl = it },
                    placeholder = { Text("Paste image URL here", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor
                    ),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    vm.updateSongMetadata(song, title, artist, if (artUrl.isBlank()) null else artUrl)
                    vm.songToEdit.value = null
                },
                colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.songToEdit.value = null }) {
                Text("Cancel", color = Color.Gray)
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

@Composable
fun HistoryDialog(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val textColor = AppDesign.getTextColor(isDark)
    AlertDialog(
        onDismissRequest = { vm.isHistoryVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(isDark),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, null, tint = JungleGreen)
                Spacer(Modifier.width(12.dp))
                Text("Recently Played", color = textColor)
            }
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 400.dp)) {
                if (vm.playbackHistory.isEmpty()) {
                    Text("No history yet.", color = Color.Gray, modifier = Modifier.padding(16.dp))
                } else {
                    LazyColumn {
                        items(vm.playbackHistory) { song ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.playSong(song, vm.playbackHistory.toList())
                                        vm.isHistoryVisible.value = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlatformCircularImage(
                                    uri = song.customArt,
                                    fallbackIcon = Icons.Default.MusicNote,
                                    size = 40,
                                    isCircular = true,
                                    songUriForFallback = song.uri
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(song.artist, color = Color.Gray, fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isHistoryVisible.value = false }) {
                Text("Close", color = JungleGreen)
            }
        }
    )
}
