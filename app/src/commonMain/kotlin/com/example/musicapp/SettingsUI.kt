package com.example.musicapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsMenuView(vm: MusicViewModel, onNavigate: (String) -> Unit) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (!vm.isDesktop) {
            Header("Settings", vm)
        }
        
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
            item {
                Spacer(Modifier.height(16.dp))
                
                // Главни категории
                SettingsItem("Preferences", "General, Appearance, Library & Filters", Icons.Default.Settings, isDark) {
                    onNavigate("SETTINGS")
                }

                SettingsItem("Music Tools", "Identify, YouTube & Spotify Tools", Icons.Default.Build, isDark) {
                    onNavigate("TOOLS")
                }

                SettingsItem("Statistics", "Most played songs and usage stats", Icons.Default.BarChart, isDark) {
                    onNavigate("STATS")
                }
                
                SettingsItem("About", "Version 1.4, Developer Info", Icons.Default.Info, isDark) {
                    onNavigate("ABOUT")
                }

                // Wi-Fi Sync Section
                SectionHeader("Wi-Fi Sync & Cloud")
                if (vm.isDesktop) {
                    val isRunning = vm.isFileServerRunning.value
                    SettingsItem(
                        if (isRunning) "Stop Sync Server" else "Start Sync Server",
                        if (isRunning) "Running at ${vm.localIpAddress.value}:8081" else "Allow phone to download your music",
                        if (isRunning) Icons.Default.Stop else Icons.Default.Sync,
                        isDark
                    ) {
                        if (isRunning) vm.stopFileServer() else vm.startFileServer()
                    }
                } else {
                    SettingsItem("Computer Library", "Download songs from your PC", Icons.Default.Laptop, isDark) {
                        // We'll navigate to a new screen or show a dialog
                        onNavigate("COMPUTER_LIBRARY")
                    }
                }

                Spacer(Modifier.height(32.dp))

                // Account Section moved here
                if (vm.currentUserEmail.value != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AppDesign.getSurfaceColor(isDark)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(50.dp).background(JungleGreen, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        (vm.currentUserName.value ?: "U").take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp
                                    )
                                }
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    val textColor = AppDesign.getTextColor(isDark)
                                    Text(vm.currentUserName.value ?: "User", color = textColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(vm.currentUserEmail.value ?: "", color = Color.Gray, fontSize = 12.sp)
                                }
                                IconButton(onClick = { vm.logout() }) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color.Red.copy(alpha = 0.7f))
                                }
                            }
                            
                            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.2f))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val textColor = AppDesign.getTextColor(isDark)
                                Column {
                                    Text("Member since", color = Color.Gray, fontSize = 10.sp)
                                    Text(vm.currentUserJoinedDate.value ?: "Today", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Library size", color = Color.Gray, fontSize = 10.sp)
                                    Text("${vm.filteredSongs.size} songs", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    SettingsItem("Login / Register", "Sync your favorites and playlists", Icons.AutoMirrored.Filled.Login, isDark) {
                        vm.isLoginVisible.value = true
                    }
                }

                Spacer(Modifier.height(32.dp))

                // Footer Greeting - Най-долу по средата
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val name = vm.currentUserName.value ?: "Music Lover"
                    Text(
                        "Welcome back, $name! 👋",
                        color = JungleGreen, 
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        "It's great to see you again.",
                        color = Color.Gray, 
                        fontSize = 14.sp
                    )
                    Text("Ready for some music?", color = Color.Gray, fontSize = 12.sp)
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (vm.isLanguageDialogVisible.value) {
        LanguageDialog(vm)
    }
}

@Composable
fun MusicToolsView(vm: MusicViewModel, onBack: () -> Unit) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (!vm.isDesktop) {
            Header("Music Tools", vm, onBack = onBack)
        } else {
            // Header for Desktop (just back button)
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor) }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SectionHeader("Support")
                SettingsItem("Identify Music", "What song is this?", Icons.Default.Mic, isDark) {
                    platformIdentifyMusic(vm)
                }

                SectionHeader("YouTube")
                SettingsItem("YouTube", "Open YouTube website", Icons.Default.PlayArrow, isDark) {
                    platformOpenLink("https://www.youtube.com", "https://www.youtube.com")
                }
                SettingsItem("YouTube Downloader", "Convert videos to MP3", Icons.Default.Download, isDark) {
                    platformOpenLink("https://v3.y2mate.nu", "https://v3.y2mate.nu")
                }

                SectionHeader("Spotify")
                SettingsItem("Spotify", "Open Spotify website", Icons.Default.MusicNote, isDark) {
                    platformOpenLink("https://open.spotify.com", "https://open.spotify.com")
                }
                SettingsItem("Spotify Downloader", "Save Spotify tracks", Icons.Default.CloudDownload, isDark) {
                    platformOpenLink("https://spotidownloader.com/en19", "https://spotidownloader.com/en19")
                }
                
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun StatisticsView(vm: MusicViewModel, onBack: () -> Unit) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var isTopTracksExpanded by remember { mutableStateOf(false) }
    var isSkippedTracksExpanded by remember { mutableStateOf(false) }

    // Песни, подредени по брой пускания
    val topSongs = remember(vm.playCounts.size, vm.filteredSongs.size) {
        vm.filteredSongs
            .filter { (vm.playCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { vm.playCounts[it.id] ?: 0 }
            .take(20)
    }

    // Песни, подредени по брой прескачания (Skips)
    val skippedSongs = remember(vm.skipCounts.size, vm.filteredSongs.size) {
        vm.filteredSongs
            .filter { (vm.skipCounts[it.id] ?: 0) > 0 }
            .sortedByDescending { vm.skipCounts[it.id] ?: 0 }
            .take(20)
    }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (!vm.isDesktop) {
            Header("Statistics", vm, onBack = onBack)
        } else {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor) }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
            item {
                SectionHeader("Statistics Overview")
                
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AppDesign.getSurfaceColor(isDark)),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoGraph, null, tint = JungleGreen, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text("Your Listening Habits", color = textColor, fontWeight = FontWeight.Black, fontSize = 18.sp)
                                val totalPlays = vm.playCounts.values.sum()
                                val totalSkips = vm.skipCounts.values.sum()
                                Text("$totalPlays plays • $totalSkips skips recorded", color = Color.Gray, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // --- TOP TRACKS ---
                SectionHeader("Top Tracks Folder")
                if (topSongs.isEmpty()) {
                    Text("No play data yet", color = Color.Gray, modifier = Modifier.padding(16.dp), fontSize = 14.sp)
                } else {
                    StatsFolderCard(
                        title = "Top Tracks",
                        subtitle = "Click to see all ${topSongs.size} tracks",
                        isExpanded = isTopTracksExpanded,
                        onToggle = { isTopTracksExpanded = !isTopTracksExpanded },
                        songs = if (isTopTracksExpanded) topSongs else listOf(topSongs.first()),
                        countLabel = "plays",
                        vm = vm,
                        getCount = { vm.playCounts[it.id] ?: 0 }
                    )
                }

                // --- FREQUENTLY SKIPPED ---
                SectionHeader("Skipped Tracks Folder")
                if (skippedSongs.isEmpty()) {
                    Text("No skip data yet", color = Color.Gray, modifier = Modifier.padding(16.dp), fontSize = 14.sp)
                } else {
                    StatsFolderCard(
                        title = "Frequently Skipped",
                        subtitle = "Songs you skip most often",
                        isExpanded = isSkippedTracksExpanded,
                        onToggle = { isSkippedTracksExpanded = !isSkippedTracksExpanded },
                        songs = if (isSkippedTracksExpanded) skippedSongs else listOf(skippedSongs.first()),
                        countLabel = "skips",
                        countColor = Color.Red.copy(alpha = 0.7f),
                        vm = vm,
                        getCount = { vm.skipCounts[it.id] ?: 0 }
                    )
                }
            }
        }
    }
}

@Composable
fun StatsFolderCard(
    title: String,
    subtitle: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    songs: List<Song>,
    countLabel: String,
    countColor: Color = JungleGreen,
    vm: MusicViewModel,
    getCount: (Song) -> Int
) {
    val textColor = AppDesign.getTextColor(vm.darkMode.value)
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = AppDesign.getSurfaceColor(vm.darkMode.value)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onToggle() }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder, null, tint = AppDesign.folderIconColor, modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = textColor, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text(subtitle, color = Color.Gray, fontSize = 12.sp)
                }
                Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = Color.Gray)
            }

            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                songs.forEachIndexed { index, song ->
                    val count = getCount(song)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", color = if (index < 3) countColor else Color.Gray, fontWeight = FontWeight.Black, fontSize = 14.sp, modifier = Modifier.width(24.dp))
                        PlatformCircularImage(uri = song.customArt, fallbackIcon = Icons.Default.MusicNote, size = 40, isCircular = false, songUriForFallback = song.uri)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(song.title, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artist, color = Color.Gray, fontSize = 11.sp, maxLines = 1)
                        }
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { vm.playSong(song, songs) }.background(countColor.copy(alpha = 0.1f)).padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(if (countLabel == "skips") Icons.Default.SkipNext else Icons.Default.PlayArrow, null, tint = countColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$count", color = countColor, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                Text(countLabel, color = Color.Gray, fontSize = 8.sp)
                            }
                        }
                    }
                    if (index < songs.size - 1) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color.Gray.copy(alpha = 0.05f))
                }
            }
        }
    }
}

@Composable
fun SettingsView(vm: MusicViewModel, onBack: () -> Unit) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var showColorPickerFor by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (!vm.isDesktop) {
            Header("Settings", vm, onBack = onBack)
        } else {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor) }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SectionHeader("General")
                SettingsItem("Scan for Music", "Find new songs on your device", Icons.Default.Refresh, isDark) {
                    vm.scanForMusic()
                }

                // Показваме добавените папки (само за Desktop)
                if (vm.scannedFolders.isNotEmpty()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            "SCANNED DIRECTORIES",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        vm.scannedFolders.forEach { folderPath ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(AppDesign.getSurfaceColor(isDark), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Folder, null, tint = JungleGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    folderPath,
                                    color = textColor.copy(alpha = 0.8f),
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { vm.removeScannedFolder(folderPath) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                SettingsItem("Sleep Timer", "Automatically stop playback", Icons.Default.AccessTime, isDark) {
                    vm.isSleepTimerDialogVisible.value = true
                }
                SettingsItem("Language", vm.currentLanguage.value, Icons.Default.Language, isDark) {
                    vm.isLanguageDialogVisible.value = true
                }
                
                if (vm.isDesktop) {
                    FilterSwitch("Show Integrated Mini Player", vm.isAdaptivePlayerEnabled.value, isDark) {
                        vm.saveAdaptivePlayerEnabled(it)
                    }
                }
                
                FilterSwitch("Continue playing on background", vm.ignoreAudioFocusLoss.value, isDark) {
                    vm.saveIgnoreAudioFocusLoss(it)
                }

                FilterSwitch("Random previous song on Shuffle", vm.randomPreviousOnShuffle.value, isDark) {
                    vm.saveRandomPreviousOnShuffle(it)
                }
                
                SectionHeader("Appearance")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, null, tint = JungleGreen, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(16.dp))
                        Text("Dark Mode", color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Switch(
                        checked = vm.darkMode.value,
                        onCheckedChange = { vm.setDarkMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AppDesign.accentColor,
                            uncheckedThumbColor = Color.Gray,
                            uncheckedTrackColor = Color.Gray.copy(alpha = 0.3f)
                        )
                    )
                }
                
                ColorOption("Theme Colors", AppDesign.primaryColor) { showColorPickerFor = "PRIMARY" }
                
                Button(
                    onClick = { AppDesign.applyMidnightTheme() },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppDesign.secondaryColor)
                ) {
                    Text("Reset to Default (Jungle Green)", color = Color.White)
                }

                SectionHeader("Library & Filters")
                FilterSwitch("Auto Scan on Startup", vm.autoScan.value, isDark) { vm.saveAutoScan(it) }
                FilterSwitch("Filter Non-Music (Short/No Metadata)", vm.filterShortTracks.value, isDark) { vm.saveFilterShortTracks(it) }
                
                SettingsItem(
                    title = "Review files that are not songs",
                    subtitle = "${vm.suspiciousTracks.size} hidden files found",
                    icon = Icons.AutoMirrored.Filled.ManageSearch,
                    isDark = isDark
                ) {
                    vm.isReviewSuspiciousVisible.value = true
                }
                
                SettingsItem(
                    title = "Review Duplicates",
                    subtitle = "${vm.duplicateGroups.size} groups found",
                    icon = Icons.Default.CopyAll,
                    isDark = isDark
                ) {
                    vm.isDuplicateDialogVisible.value = true
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (showColorPickerFor != null) {
        val colors = listOf(
            Color(0xFF228B22), // Jungle Green
            Color(0xFFE53935), // Red
            Color(0xFF1E88E5), // Blue
            Color(0xFF8E24AA), // Purple
            Color(0xFFF4511E), // Orange
            Color(0xFF00ACC1), // Cyan
            Color(0xFFFFB300)  // Yellow
        )
        
        AlertDialog(
            onDismissRequest = { showColorPickerFor = null },
            containerColor = AppDesign.getSurfaceColor(isDark),
            title = { Text("Select Color", color = textColor) },
            text = {
                Column {
                    colors.chunked(4).forEach { rowColors ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowColors.forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(color, CircleShape)
                                        .clickable {
                                            if (showColorPickerFor == "PRIMARY") {
                                                AppDesign.primaryColor = color
                                                AppDesign.accentColor = color
                                            }
                                            showColorPickerFor = null
                                        }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showColorPickerFor = null }) {
                    Text("Close", color = JungleGreen)
                }
            }
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = JungleGreen,
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsItem(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, isDark: Boolean, onClick: () -> Unit) {
    val textColor = AppDesign.getTextColor(isDark)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = JungleGreen, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun FilterSwitch(title: String, checked: Boolean, isDark: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val textColor = AppDesign.getTextColor(isDark)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = textColor, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppDesign.accentColor,
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = Color.Gray.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
fun LanguageDialog(vm: MusicViewModel) {
    val languages = listOf("English", "Български", "Русский", "Deutsch", "日本語")
    AlertDialog(
        onDismissRequest = { vm.isLanguageDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(vm.darkMode.value),
        title = { Text("Select Language", color = AppDesign.getTextColor(vm.darkMode.value)) },
        text = {
            Column {
                languages.forEach { lang ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.setLanguage(lang)
                            vm.isLanguageDialogVisible.value = false
                        }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.currentLanguage.value == lang,
                            onClick = {
                                vm.setLanguage(lang)
                                vm.isLanguageDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(lang, color = AppDesign.getTextColor(vm.darkMode.value), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isLanguageDialogVisible.value = false }) {
                Text("Cancel", color = JungleGreen)
            }
        }
    )
}

@Composable
fun ColorOption(title: String, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.Gray)
        Box(modifier = Modifier.size(32.dp).background(color, RoundedCornerShape(8.dp)))
    }
}

@Composable
fun LoginOverlay(vm: MusicViewModel) {
    // Handled in App.kt
}
