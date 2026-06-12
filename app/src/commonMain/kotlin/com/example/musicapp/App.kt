package com.example.musicapp

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun App(vm: MusicViewModel) {
    var settingsSubView by remember { mutableStateOf("MENU") } // MENU, SETTINGS, ABOUT, TOOLS, STATS
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val surfaceColor = AppDesign.getSurfaceColor(isDark)

    val isLibraryInDetail = (vm.selectedTab.value == 0 || vm.isDesktop) && vm.currentLibraryView.value != "CATEGORIES"
    val isFolderInDetail = vm.selectedTab.value == 1 && vm.currentFolderView.value == "DETAIL"
    val isSettingsInSubView = vm.selectedTab.value == 2 && settingsSubView != "MENU"

    PlatformBackHandler(
        enabled = vm.isNowPlayingFull.value || 
                  vm.isQueueVisible.value || 
                  vm.isLyricsVisible.value ||
                  isLibraryInDetail || 
                  isFolderInDetail || 
                  isSettingsInSubView
    ) {
        if (vm.isLyricsVisible.value) {
            vm.isLyricsVisible.value = false
        } else if (vm.isQueueVisible.value) {
            vm.isQueueVisible.value = false
        } else if (vm.isNowPlayingFull.value) {
            vm.isNowPlayingFull.value = false
        } else if (isFolderInDetail) {
            vm.currentFolderView.value = "LIST"
        } else if (isLibraryInDetail) {
            // Special cases for Library sub-views
            when (vm.currentLibraryView.value) {
                "ARTIST SONGS" -> vm.currentLibraryView.value = "ARTISTS"
                "ALBUM SONGS" -> vm.currentLibraryView.value = "ALBUMS"
                "GENRE SONGS" -> vm.currentLibraryView.value = "GENRES"
                "PLAYLIST SONGS" -> vm.currentLibraryView.value = "PLAYLISTS"
                "SMART PLAYLIST SONGS" -> vm.currentLibraryView.value = "SMART PLAYLISTS"
                "SETTINGS_PAGE", "TOOLS", "STATS", "ABOUT", "COMPUTER_LIBRARY" -> vm.currentLibraryView.value = "SETTINGS"
                else -> vm.currentLibraryView.value = "CATEGORIES"
            }
        } else if (isSettingsInSubView) {
            settingsSubView = "MENU"
        }
    }

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
            Scaffold(
                topBar = {
                    Column(modifier = Modifier.background(surfaceColor).statusBarsPadding()) {
                        if (!vm.isDesktop) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TabRow(
                                    selectedTabIndex = vm.selectedTab.value,
                                    containerColor = Color.Transparent,
                                    contentColor = AppDesign.accentColor, // Luxor Gold
                                    modifier = Modifier.weight(1f),
                                    indicator = { tabPositions ->
                                        if (vm.selectedTab.value < tabPositions.size) {
                                            TabRowDefaults.SecondaryIndicator(
                                                modifier = Modifier.tabIndicatorOffset(tabPositions[vm.selectedTab.value]),
                                                color = AppDesign.accentColor
                                            )
                                        }
                                    },
                                    divider = {}) {
                                    listOf(Res.library, Res.folders, Res.settings).forEachIndexed { i, t ->
                                        val isPlayingHere = when(i) {
                                            0 -> vm.playingSource.value != null && vm.playingFolderName.value == null
                                            1 -> vm.playingFolderName.value != null
                                            else -> false
                                        }
                                        Tab(
                                            selected = vm.selectedTab.value == i,
                                            onClick = { vm.selectedTab.value = i; if (i == 2) settingsSubView = "MENU" },
                                            text = { 
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        t, 
                                                        color = if (vm.selectedTab.value == i) JungleGreen else Color.Gray, 
                                                        fontWeight = FontWeight.Bold, 
                                                        fontSize = 12.sp,
                                                        maxLines = 1
                                                    )
                                                    if (isPlayingHere) {
                                                        Spacer(Modifier.width(4.dp))
                                                        NowPlayingAnimation(barHeight = 10.dp, barWidth = 1.5.dp)
                                                    }
                                                }
                                            },
                                            icon = {
                                                Box {
                                                    Icon(
                                                        when (i) { 0 -> AppDesign.mainLogoIcon; 1 -> Icons.Default.Folder; else -> Icons.Default.Settings },
                                                        null,
                                                        tint = if (vm.selectedTab.value == i) AppDesign.accentColor else Color.Gray,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        
                        // LIBRARY / SETTINGS SWITCHER (Desktop only)
                        if (vm.isDesktop) {
                            LibrarySettingsSwitcher(vm, isDark)
                        }
                        
                        // GLOBAL SEARCH BAR
                        val currentView = if (vm.selectedTab.value == 0) vm.currentLibraryView.value else "FOLDERS"
                        val isSettingsInLibrary = listOf("SETTINGS", "SETTINGS_PAGE", "TOOLS", "STATS", "ABOUT", "COMPUTER_LIBRARY", "GENERAL_SETTINGS")
                            .any { currentView == it || currentView.startsWith(it) }

                        if (vm.selectedTab.value < 2 && !vm.isNowPlayingFull.value && !isSettingsInLibrary) {
                            SearchBar(
                                query = vm.globalSearchQuery.value,
                                onQueryChange = { vm.globalSearchQuery.value = it },
                                placeholder = Res.search_placeholder,
                                onSearch = if (currentView == "ONLINE SEARCH") { { vm.searchOnline(vm.globalSearchQuery.value) } } else null
                            )
                        }
                    }
                },
                bottomBar = { 
                    // Показваме долната лента само ако има песен, не сме в Full View и Адаптивният плеър е изключен
                    if (vm.currentSong.value != null && !vm.isNowPlayingFull.value && !vm.isAdaptivePlayerEnabled.value) {
                        Column(modifier = Modifier.navigationBarsPadding().background(surfaceColor)) {
                            // Active Mode Indicator
                            val activeMode = when {
                                vm.isCookingModeActive.value -> "Cooking Mode"
                                vm.isSleepModeActive.value -> "Sleep Mode"
                                vm.isFocusModeActive.value -> "Focus Mode"
                                else -> null
                            }

                            if (activeMode != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(JungleGreen.copy(alpha = 0.15f))
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            when(activeMode) {
                                                "Cooking Mode" -> Icons.Default.Restaurant
                                                "Gym Mode" -> Icons.Default.FitnessCenter
                                                "Sleep Mode" -> Icons.Default.Bedtime
                                                else -> Icons.Default.Psychology
                                            },
                                            null,
                                            tint = JungleGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            activeMode,
                                            color = JungleGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    TextButton(
                                        onClick = { vm.disableAllModes() },
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Text("STOP", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                            
                            Surface(color = Color.Transparent) {
                                PlayerBottomBar(vm)
                            }
                        }
                    }
                },
                containerColor = bgColor
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    // Subtle background visualizer for the main views
                    BackgroundVisualizer(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxHeight(0.3f),
                        color = JungleGreen,
                        opacity = 0.08f
                    )

                    if (vm.isDesktop) {
                        LibraryView(vm, Unit)
                    } else {
                        when (vm.selectedTab.value) {
                            0 -> LibraryView(vm, Unit)
                            1 -> FolderView(vm, Unit)
                            2 -> {
                                when (settingsSubView) {
                                    "MENU" -> SettingsMenuView(vm) { settingsSubView = it }
                                    "SETTINGS" -> SettingsView(vm) { settingsSubView = "MENU" }
                                    "TOOLS" -> MusicToolsView(vm) { settingsSubView = "MENU" }
                                    "STATS" -> StatisticsView(vm) { settingsSubView = "MENU" }
                                    "ABOUT" -> AboutView(vm) { settingsSubView = "MENU" }
                                    "COMPUTER_LIBRARY" -> ComputerLibraryView(vm) { settingsSubView = "MENU" }
                                }
                            }
                        }
                    }
                }
            }

            // --- ТВОЯТ ОРИГИНАЛЕН ПЛЕЪР (Вече адаптивен) ---
            if (vm.currentSong.value != null && !vm.isNowPlayingFull.value && !vm.isDesktop) {
                AdaptiveMiniPlayer(vm)
            }

            AnimatedVisibility(
                visible = vm.isNowPlayingFull.value,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                NowPlayingFullView(vm)
            }

            // Dialogs - MOVED TO TOP LAYER
            if (vm.isLoginVisible.value) LoginDialog(vm)
            if (vm.isHistoryVisible.value) HistoryDialog(vm)
            if (vm.isLyricsVisible.value) LyricsDialog(vm)
            if (vm.isSkipDetectionDialogVisible.value) SkipDetectionDialog(vm)
            if (vm.isDuplicateDialogVisible.value) DuplicateDialog(vm)
            if (vm.isFilterDialogVisible.value) FilterDialog(vm)
            if (vm.isReviewSuspiciousVisible.value) ReviewSuspiciousTracksDialog(vm)
            if (vm.isEqDialogVisible.value) EqualizerDialog(vm)
            if (vm.isSortDialogVisible.value) SortDialog(vm)
            if (vm.isArtistSortDialogVisible.value) ArtistSortDialog(vm)
            if (vm.isAlbumSortDialogVisible.value) AlbumSortDialog(vm)
            if (vm.isShareDialogVisible.value) ShareDialog(vm)
            if (vm.isSleepTimerDialogVisible.value) SleepTimerDialog(vm)
            if (vm.isFolderMenuVisible.value) FolderMenuDialog(vm)
            if (vm.isPlaylistMenuVisible.value) PlaylistMenuDialog(vm)
            if (vm.songToEdit.value != null) EditSongDialog(vm)

            if (vm.songToAddToPlaylist.value != null) {
                PlaylistSelectionDialog(
                    vm = vm,
                    onPlaylistSelected = { playlist ->
                        vm.addSongToPlaylist(vm.songToAddToPlaylist.value!!, playlist)
                        vm.songToAddToPlaylist.value = null
                    },
                    onRemoveFromPlaylist = { playlist ->
                        vm.removeSongFromPlaylist(vm.songToAddToPlaylist.value!!, playlist)
                        vm.songToAddToPlaylist.value = null
                    },
                    onDismiss = { vm.songToAddToPlaylist.value = null }
                )
            }

            // Добавяме индикатор за разпознаване на музика
            if (vm.isRecognizing.value || vm.recognitionResult.value != null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JungleGreen),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (vm.isRecognizing.value) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.CheckCircle, null, tint = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(vm.recognitionResult.value ?: "Identifying...", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // --- КЛАУД СИНХРОНИЗАЦИЯ БАНЕР ---
            val suggestion = vm.cloudSuggestion.value
            if (suggestion != null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = 120.dp, start = 20.dp, end = 20.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = surfaceColor),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(12.dp),
                        modifier = Modifier.widthIn(max = 450.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudSync, "Sync", tint = JungleGreen, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Continue listening?", color = AppDesign.accentColor, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                    Text("${suggestion.title} - ${suggestion.artist}", color = AppDesign.getTextColor(isDark).copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1)
                                }
                                IconButton(onClick = { vm.cloudSuggestion.value = null }) {
                                    Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { vm.continueCloudPlayback() },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = JungleGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("RESUME PLAYBACK", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
