package com.example.musicapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MusicViewModel = viewModel()
            val ctx = LocalContext.current
            val perm =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
            val videoPerm =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE

            LaunchedEffect(Unit) {
                val permissions = mutableListOf(perm, videoPerm)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                }

                if (permissions.all {
                        ContextCompat.checkSelfPermission(ctx, it) ==
                                PackageManager.PERMISSION_GRANTED
                    }) {
                    if (vm.autoScan.value) {
                        vm.scanForMusic()
                    }
                }
            }

            val musicPicker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    uri?.let {
                        ctx.contentResolver.takePersistableUriPermission(
                            it,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        ); vm.addSongManually(it, ctx)
                    }
                }

            var selectedTab by remember { mutableIntStateOf(0) }
            var settingsSubView by remember { mutableStateOf("MENU") } // MENU, SETTINGS, WIDGETS

            BackHandler {
                if (vm.isNowPlayingFull.value) {
                    if (vm.isLyricsVisible.value) vm.isLyricsVisible.value = false
                    else vm.isNowPlayingFull.value = false
                } else if (selectedTab == 2) {
                    if (settingsSubView != "MENU") settingsSubView = "MENU"
                    else selectedTab = 0
                } else if (selectedTab == 1 && vm.currentFolderView.value == "DETAIL") vm.currentFolderView.value =
                    "LIST"
                else if (selectedTab == 0 && vm.currentLibraryView.value != "CATEGORIES") {
                    if (vm.currentLibraryView.value == "PLAYLIST SONGS") vm.currentLibraryView.value =
                        "PLAYLISTS"
                    else vm.currentLibraryView.value = "CATEGORIES"
                } else finish()
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                        topBar = {
                            Column(modifier = Modifier.fillMaxWidth().background(AppDesign.secondaryColor).statusBarsPadding()) {
                                AsyncImage(
                                    model = "https://storage.googleapis.com/static.fotor.com/app/re-edit/2025-05-18/14352723-382a-4467-93e1-5121b6a378d3.jpg",
                                    contentDescription = "App Logo",
                                    colorFilter = ColorFilter.tint(Color.White),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(80.dp)
                                        .padding(top = 16.dp, bottom = 4.dp)
                                )
                                TabRow(
                                    selectedTabIndex = selectedTab,
                                    containerColor = Color.Transparent,
                                    contentColor = JungleGreen,
                                    modifier = Modifier.fillMaxWidth(),
                                    indicator = {
                                        TabRowDefaults.SecondaryIndicator(
                                            Modifier.tabIndicatorOffset(
                                                it[selectedTab]
                                            ), color = AppDesign.accentColor
                                        )
                                    },
                                    divider = {}) {
                                    listOf(
                                        "Library",
                                        "Folders",
                                        "Settings"
                                    ).forEachIndexed { i, t ->
                                        Tab(
                                            selected = selectedTab == i,
                                            onClick = { selectedTab = i; if (i == 2) settingsSubView = "MENU" },
                                            text = {
                                                Text(
                                                    t,
                                                    color = if (selectedTab == i) JungleGreen else Color.Gray,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                            },
                                            icon = {
                                                val isPlayingHere = when(i) {
                                                    0 -> vm.playingSource.value != null && vm.playingFolderName.value == null
                                                    1 -> vm.playingFolderName.value != null
                                                    else -> false
                                                }
                                                Box(contentAlignment = Alignment.TopEnd) {
                                                    Icon(
                                                        when (i) {
                                                            0 -> AppDesign.mainLogoIcon; 1 -> Icons.Default.Folder; else -> Icons.Default.Settings
                                                        },
                                                        null,
                                                        tint = if (selectedTab == i) AppDesign.accentColor else Color.Gray,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    if (isPlayingHere) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(AppDesign.accentColor)
                                                        )
                                                    }
                                                }
                                            })
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            Box(modifier = Modifier.navigationBarsPadding()) {
                                PlayerBottomBar(vm)
                            }
                        },
                        containerColor = if (vm.darkMode.value) {
                            when(selectedTab) {
                                0 -> AppDesign.libraryBackgroundColor
                                1 -> AppDesign.foldersBackgroundColor
                                2 -> AppDesign.settingsBackgroundColor
                                else -> Color.Black
                            }
                        } else Color.White
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                            when (selectedTab) {
                                0 -> LibraryView(vm, musicPicker)
                                1 -> FolderView(vm, musicPicker)
                                2 -> {
                                    when (settingsSubView) {
                                        "MENU" -> SettingsMenuView(vm) { settingsSubView = it }
                                        "SETTINGS" -> SettingsView(vm) { settingsSubView = "MENU" }
                                        "WIDGETS" -> WidgetsPreview { settingsSubView = "MENU" }
                                    }
                                }
                            }
                        }
                    }

                // Overlays
                if (vm.isLoginVisible.value) LoginOverlay(vm)

                AnimatedVisibility(
                    visible = vm.isNowPlayingFull.value,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    NowPlayingFullView(vm)
                }

                // Shazam Recognition UI
                if (vm.isRecognizing.value) {
                    Box(
                        modifier = Modifier.fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.8f)).clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        val infiniteTransition = rememberInfiniteTransition(label = "shazam")
                        val pulseScale by infiniteTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.3f,
                            animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
                            label = "pulse"
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier.size(150.dp).scale(pulseScale)
                                    .clip(CircleShape).background(
                                        Brush.linearGradient(
                                            listOf(
                                                JungleGreen,
                                                Color.Blue
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Settings,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.size(60.dp)
                                )
                            }
                            Text(
                                "Identifying...",
                                color = Color.White,
                                modifier = Modifier.padding(top = 32.dp),
                                fontSize = 18.sp
                            )
                        }
                    }
                }

                // Dialogs
                if (vm.isDuplicateDialogVisible.value) DuplicateDialog(vm)
                if (vm.isFilterDialogVisible.value) FilterDialog(vm)
                if (vm.isEqDialogVisible.value) EqualizerDialog(vm)
                if (vm.isSortDialogVisible.value) SortDialog(vm)
                if (vm.isArtistSortDialogVisible.value) ArtistSortDialog(vm)
                if (vm.isShareDialogVisible.value) ShareDialog(vm)
            }
        }
    }
}
