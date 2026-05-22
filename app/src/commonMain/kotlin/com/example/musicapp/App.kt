package com.example.musicapp

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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

    val isLibraryInDetail = vm.selectedTab.value == 0 && vm.currentLibraryView.value != "CATEGORIES"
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(surfaceColor)
                            .statusBarsPadding(),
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
                                            Text(t, color = if (vm.selectedTab.value == i) JungleGreen else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                },
                bottomBar = { 
                    Column(modifier = Modifier.navigationBarsPadding().background(surfaceColor)) {
                        // Active Mode Indicator
                        val activeMode = when {
                            vm.isCookingModeActive.value -> "Cooking Mode"
                            vm.isGymModeActive.value -> "Gym Mode"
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
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = vm.isNowPlayingFull.value,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                NowPlayingFullView(vm)
            }

            // Dialogs
            if (vm.isLoginVisible.value) LoginDialog(vm)
            if (vm.isHistoryVisible.value) HistoryDialog(vm)
            if (vm.isSkipDetectionDialogVisible.value) SkipDetectionDialog(vm)
            if (vm.isDuplicateDialogVisible.value) DuplicateDialog(vm)
            if (vm.isFilterDialogVisible.value) FilterDialog(vm)
            if (vm.isEqDialogVisible.value) EqualizerDialog(vm)
            if (vm.isSortDialogVisible.value) SortDialog(vm)
            if (vm.isArtistSortDialogVisible.value) ArtistSortDialog(vm)
            if (vm.isAlbumSortDialogVisible.value) AlbumSortDialog(vm)
            if (vm.isShareDialogVisible.value) ShareDialog(vm)
            if (vm.isSleepTimerDialogVisible.value) SleepTimerDialog(vm)
            if (vm.isReviewDialogVisible.value) ReviewMusicDialog(vm)
            if (vm.isFolderMenuVisible.value) FolderMenuDialog(vm)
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
        }
    }
}
