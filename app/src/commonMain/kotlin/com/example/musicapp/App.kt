package com.example.musicapp

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun App(vm: MusicViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var settingsSubView by remember { mutableStateOf("MENU") } // MENU, SETTINGS, ABOUT
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val surfaceColor = AppDesign.getSurfaceColor(isDark)

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
            Scaffold(
                topBar = {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(surfaceColor),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.Transparent,
                            contentColor = JungleGreen,
                            modifier = Modifier.weight(1f),
                            divider = {}) {
                            listOf(Res.library, Res.folders, Res.settings).forEachIndexed { i, t ->
                                Tab(
                                    selected = selectedTab == i,
                                    onClick = { selectedTab = i; if (i == 2) settingsSubView = "MENU" },
                                    text = { Text(t, color = if (selectedTab == i) JungleGreen else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                                    icon = {
                                        Icon(
                                            when (i) { 0 -> AppDesign.mainLogoIcon; 1 -> Icons.Default.Folder; else -> Icons.Default.Settings },
                                            null,
                                            tint = if (selectedTab == i) AppDesign.accentColor else Color.Gray,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                bottomBar = { PlayerBottomBar(vm) },
                containerColor = bgColor
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    when (selectedTab) {
                        0 -> LibraryView(vm, Unit)
                        1 -> FolderView(vm, Unit)
                        2 -> {
                            when (settingsSubView) {
                                "MENU" -> SettingsMenuView(vm) { settingsSubView = it }
                                "SETTINGS" -> SettingsView(vm) { settingsSubView = "MENU" }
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
            if (vm.isDuplicateDialogVisible.value) DuplicateDialog(vm)
            if (vm.isFilterDialogVisible.value) FilterDialog(vm)
            if (vm.isEqDialogVisible.value) EqualizerDialog(vm)
            if (vm.isSortDialogVisible.value) SortDialog(vm)
            if (vm.isArtistSortDialogVisible.value) ArtistSortDialog(vm)
            if (vm.isShareDialogVisible.value) ShareDialog(vm)
            if (vm.isSleepTimerDialogVisible.value) SleepTimerDialog(vm)
            if (vm.isReviewDialogVisible.value) ReviewMusicDialog(vm)
        }
    }
}
