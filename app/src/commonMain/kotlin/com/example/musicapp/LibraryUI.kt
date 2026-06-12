package com.example.musicapp

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LibraryView(
    vm: MusicViewModel,
    picker: Any // Abstracted
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(bgColor)) {
        val isWide = maxWidth > 800.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                // LEFT SIDE: Categories List (Master Sidebar)
                Column(modifier = Modifier.weight(0.3f).fillMaxHeight().background(AppDesign.getSurfaceColor(isDark))) {
                    SidebarContent(vm)
                }

                // RIGHT SIDE: Detailed View
                Box(modifier = Modifier.weight(0.7f).fillMaxHeight()) {
                    val currentView = vm.currentLibraryView.value
                    if (currentView == "SETTINGS") {
                        // On Wide desktop, "Settings" main menu is in sidebar, so show Preferences on the right
                        SettingsView(vm) { vm.currentLibraryView.value = "CATEGORIES" }
                    } else if (currentView == "CATEGORIES" && vm.globalSearchQuery.value.isEmpty() && vm.selectedGenreFilter.value == null) {
                        // Default detailed view when nothing is selected
                        SongListView(
                            vm,
                            vm.filteredSongs,
                            "All Songs",
                            hasSort = true,
                            onBack = null
                        )
                    } else {
                        // Detailed content
                        LibraryDetailContent(vm, isWide)
                    }
                }
            }
        } else {
            // MOBILE / NARROW VIEW (Original Column)
            Column(modifier = Modifier.fillMaxSize()) {
                LibraryDetailContent(vm, false)
            }
        }
    }
}

@Composable
fun SidebarContent(vm: MusicViewModel) {
    val currentView = vm.currentLibraryView.value
    val settingsViews = listOf("SETTINGS", "SETTINGS_PAGE", "TOOLS", "STATS", "ABOUT", "COMPUTER_LIBRARY", "GENERAL_SETTINGS")
    val isSettingsMode = settingsViews.any { currentView == it || currentView.startsWith(it) } || vm.selectedTab.value == 2

    Column(modifier = Modifier.fillMaxSize()) {

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isSettingsMode) {
                items(vm.categoryOrder.size) { index ->
                    val cat = vm.categoryOrder[index]
                    val title = when(cat) {
                        "All Songs" -> Res.all_songs
                        "Artists" -> Res.artists
                        "Albums" -> Res.albums
                        "Genres" -> Res.genres
                        "Favorites" -> Res.favorites
                        "Playlists" -> Res.playlists
                        "Smart Playlists" -> Res.smart_playlists
                        "Online Search" -> Res.online_music
                        "Folders" -> Res.folders
                        else -> cat
                    }
                    val icon = when (cat) {
                        "All Songs" -> Icons.Default.MusicNote
                        "Artists" -> Icons.Default.Person
                        "Albums" -> Icons.Default.Album
                        "Genres" -> Icons.Default.Style
                        "Favorites" -> Icons.Default.Favorite
                        "Smart Playlists" -> Icons.Default.AutoFixHigh
                        "Online Search" -> Icons.Default.Language
                        "Folders" -> Icons.Default.Folder
                        "Modes" -> Icons.Default.Dashboard
                        "Archived" -> Icons.Default.Archive
                        else -> Icons.AutoMirrored.Filled.PlaylistPlay
                    }
                    
                    CategoryCard(
                        title = title,
                        icon = icon,
                        vm = vm,
                        onClick = { vm.currentLibraryView.value = cat.uppercase() },
                        onLongClick = {}
                    )
                }
            } else {
                // Settings Grid
                item {
                    CategoryCard(
                        title = "Preferences",
                        icon = Icons.Default.Settings,
                        vm = vm,
                        onClick = { vm.currentLibraryView.value = "SETTINGS_PAGE" },
                        onLongClick = {}
                    )
                }
                item {
                    CategoryCard(
                        title = "Music Tools",
                        icon = Icons.Default.Build,
                        vm = vm,
                        onClick = { vm.currentLibraryView.value = "TOOLS" },
                        onLongClick = {}
                    )
                }
                item {
                    CategoryCard(
                        title = "Statistics",
                        icon = Icons.Default.BarChart,
                        vm = vm,
                        onClick = { vm.currentLibraryView.value = "STATS" },
                        onLongClick = {}
                    )
                }
                item {
                    CategoryCard(
                        title = "About",
                        icon = Icons.Default.Info,
                        vm = vm,
                        onClick = { vm.currentLibraryView.value = "ABOUT" },
                        onLongClick = {}
                    )
                }
                
                if (vm.isDesktop) {
                    item {
                        val isRunning = vm.isFileServerRunning.value
                        CategoryCard(
                            title = if (isRunning) "Stop Sync" else "Start Sync",
                            icon = if (isRunning) Icons.Default.Stop else Icons.Default.Sync,
                            vm = vm,
                            onClick = { if (isRunning) vm.stopFileServer() else vm.startFileServer() },
                            onLongClick = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LibrarySettingsSwitcher(vm: MusicViewModel, isDark: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val currentView = vm.currentLibraryView.value
        val settingsViews = listOf("SETTINGS", "SETTINGS_PAGE", "TOOLS", "STATS", "ABOUT", "COMPUTER_LIBRARY", "GENERAL_SETTINGS")
        val isSettings = settingsViews.any { currentView == it || currentView.startsWith(it) } || vm.selectedTab.value == 2

        Text(
            Res.library,
            color = if (!isSettings) JungleGreen else Color.Gray,
            modifier = Modifier.padding(horizontal = 12.dp).clickable { vm.currentLibraryView.value = "CATEGORIES" },
            fontSize = 24.sp,
            fontWeight = FontWeight.Black
        )
        Text("|", color = Color.Gray.copy(alpha = 0.5f), fontSize = 24.sp)
        Text(
            Res.settings,
            color = if (isSettings) JungleGreen else Color.Gray,
            modifier = Modifier.padding(horizontal = 12.dp).clickable { vm.currentLibraryView.value = "SETTINGS" },
            fontSize = 24.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun LibraryDetailContent(
    vm: MusicViewModel,
    isWide: Boolean
) {
    val searchQuery = vm.globalSearchQuery.value
    val filtered = vm.filteredSongs.filter { song ->
        val matchesSearch = if (searchQuery.isEmpty()) true 
                           else song.title.fuzzyMatches(searchQuery) || song.artist.fuzzyMatches(searchQuery)
        val matchesGenre = if (vm.selectedGenreFilter.value == null) true
                           else song.genre == vm.selectedGenreFilter.value
        matchesSearch && matchesGenre
    }

    if ((searchQuery.isNotEmpty() || vm.selectedGenreFilter.value != null) && vm.currentLibraryView.value == "CATEGORIES") {
        SongListView(
            vm,
            filtered,
            if (searchQuery.isNotEmpty()) "Search Results" else "Filtered: ${vm.selectedGenreFilter.value}",
            onBack = { vm.globalSearchQuery.value = ""; vm.selectedGenreFilter.value = null }
        )
    } else {
        when (vm.currentLibraryView.value) {
            "CATEGORIES" -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(vm.categoryOrder.size) { index ->
                        val cat = vm.categoryOrder[index]
                        CategoryCard(
                            title = when(cat) {
                                "All Songs" -> Res.all_songs
                                "Artists" -> Res.artists
                                "Albums" -> Res.albums
                                "Genres" -> Res.genres
                                "Favorites" -> Res.favorites
                                "Playlists" -> Res.playlists
                                "Smart Playlists" -> Res.smart_playlists
                                "Online Search" -> Res.online_music
                                "Folders" -> Res.folders
                                else -> cat
                            },
                            icon = when (cat) {
                                "All Songs" -> Icons.Default.MusicNote
                                "Artists" -> Icons.Default.Person
                                "Albums" -> Icons.Default.Album
                                "Genres" -> Icons.Default.Style
                                "Favorites" -> Icons.Default.Favorite
                                "Smart Playlists" -> Icons.Default.AutoFixHigh
                                "Online Search" -> Icons.Default.Language
                                "Folders" -> Icons.Default.Folder
                                "Modes" -> Icons.Default.Dashboard
                                "Archived" -> Icons.Default.Archive
                                else -> Icons.AutoMirrored.Filled.PlaylistPlay
                            },
                            vm = vm,
                            onLongClick = { }, // Reordering handled in wide view or specifically here
                            onClick = { vm.currentLibraryView.value = cat.uppercase() }
                        )
                    }
                }
            }

            "ALL SONGS" -> SongListView(
                vm,
                vm.filteredSongs,
                "All Songs",
                hasSort = false,
                onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } }
            )

            "FAVORITES" -> SongListView(
                vm,
                vm.favoriteSongs.filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) },
                "Favorites",
                onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } }
            )

            "ARTISTS" -> ArtistListView(vm, isWide)
            "ALBUMS" -> AlbumListView(vm, isWide)
            "GENRES" -> GenreListView(vm, isWide)
            "PLAYLISTS" -> PlaylistListView(vm, isWide)
            "SMART PLAYLISTS" -> SmartPlaylistListView(vm, isWide)
            "FOLDERS" -> FolderView(vm, Unit)
            "SETTINGS" -> if (!isWide) SettingsMenuView(vm) { view ->
                if (view == "MENU") vm.currentLibraryView.value = "CATEGORIES"
                else vm.currentLibraryView.value = if (view == "SETTINGS") "SETTINGS_PAGE" else view
            }
            "COMPUTER_LIBRARY" -> ComputerLibraryView(vm) { vm.currentLibraryView.value = "SETTINGS" }
            "TOOLS" -> MusicToolsView(vm) { vm.currentLibraryView.value = "SETTINGS" }
            "STATS" -> StatisticsView(vm) { vm.currentLibraryView.value = "SETTINGS" }
            "ABOUT" -> AboutView(vm) { vm.currentLibraryView.value = "SETTINGS" }
            "SETTINGS_PAGE" -> SettingsView(vm) { vm.currentLibraryView.value = "SETTINGS" }
            "MODES" -> ModesListView(vm, isWide)
            "ARCHIVED" -> ArchivedSongsView(vm, isWide)
            
            "ARTIST SONGS" -> SongListView(
                vm,
                vm.selectedArtist.value?.songs.orEmpty().filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) },
                vm.selectedArtist.value?.name ?: "Artist",
                onBack = { vm.currentLibraryView.value = "ARTISTS" }
            )

            "ALBUM SONGS" -> SongListView(
                vm,
                vm.selectedAlbum.value?.songs.orEmpty().filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) },
                vm.selectedAlbum.value?.name ?: "Album",
                onBack = { vm.currentLibraryView.value = "ALBUMS" }
            )

            "GENRE SONGS" -> SongListView(
                vm,
                vm.selectedGenreObject.value?.songs.orEmpty().filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) },
                vm.selectedGenreObject.value?.name ?: "Genre",
                onBack = { vm.currentLibraryView.value = "GENRES" }
            )

            "PLAYLIST SONGS" -> SongListView(
                vm,
                vm.selectedPlaylist.value?.songs.orEmpty().filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) },
                vm.selectedPlaylist.value?.name ?: "Playlist",
                isPlaylist = true,
                onBack = { vm.currentLibraryView.value = "PLAYLISTS" }
            )

            "SMART PLAYLIST SONGS" -> SongListView(
                vm,
                vm.selectedSmartPlaylist.value?.songs.orEmpty().filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) },
                vm.selectedSmartPlaylist.value?.name ?: "Smart Playlist",
                isPlaylist = true,
                onBack = { vm.currentLibraryView.value = "SMART PLAYLISTS" }
            )

            "ONLINE SEARCH" -> OnlineSearchView(vm)
        }
    }
}

@Composable
fun GenreListView(vm: MusicViewModel, isWide: Boolean = false) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Genres", vm, hasFilter = true, onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } })
        LazyColumn {
            items(vm.genres) { g ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedGenreObject.value = g
                        vm.currentLibraryView.value = "GENRE SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(vm.getGenreIcon(g.name), null, tint = AppDesign.iconColor, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(g.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (vm.playingSource.value == g.name) {
                                Spacer(Modifier.width(8.dp))
                                NowPlayingAnimation(barHeight = 12.dp)
                            }
                        }
                        Text("${g.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SmartPlaylistListView(vm: MusicViewModel, isWide: Boolean = false) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Smart Playlists", vm, onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } })
        LazyColumn {
            items(vm.smartPlaylists) { p ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedSmartPlaylist.value = p
                        vm.currentLibraryView.value = "SMART PLAYLIST SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AutoAwesome, null, tint = AppDesign.iconColor)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (vm.playingSource.value == p.name) {
                                Spacer(Modifier.width(8.dp))
                                NowPlayingAnimation(barHeight = 12.dp)
                            }
                        }
                        Text("${p.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistListView(vm: MusicViewModel, isWide: Boolean = false) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Playlists", vm, onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } })
        Button(
            onClick = { showCreate = true },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
        ) {
            Icon(Icons.Default.Add, null); Text(" Create New Playlist")
        }
        LazyColumn {
            items(vm.playlists) { p ->
                Row(
                    modifier = Modifier.fillMaxWidth().combinedClickable(
                        onClick = {
                            vm.selectedPlaylist.value = p
                            vm.currentLibraryView.value = "PLAYLIST SONGS"
                        },
                        onLongClick = {
                            vm.playlistToManage.value = p
                            vm.isPlaylistMenuVisible.value = true
                        }
                    ).padding(16.dp), 
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(vm.getPlaylistIcon(p), null, tint = AppDesign.iconColor, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (vm.playingSource.value == p.name) {
                                Spacer(Modifier.width(8.dp))
                                NowPlayingAnimation(barHeight = 12.dp)
                            }
                        }
                        Text("${p.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                    IconButton(onClick = { 
                        vm.playlistToManage.value = p
                        vm.isPlaylistMenuVisible.value = true 
                    }) {
                        Icon(Icons.Default.MoreVert, null, tint = textColor)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Playlist", color = AppDesign.getTextColor(vm.darkMode.value)) },
            text = {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name", color = JungleGreen) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = AppDesign.backgroundColor,
                        unfocusedContainerColor = AppDesign.backgroundColor,
                        cursorColor = JungleGreen,
                        focusedIndicatorColor = JungleGreen,
                        unfocusedIndicatorColor = Color.Gray,
                        focusedLabelColor = JungleGreen,
                        unfocusedLabelColor = Color.Gray
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createPlaylist(name); showCreate = false
                }) { Text("Create", color = JungleGreen) }
            },
            containerColor = AppDesign.getSurfaceColor(vm.darkMode.value)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryCard(
    title: String,
    icon: ImageVector,
    vm: MusicViewModel,
    isDragging: Boolean = false,
    isTarget: Boolean = false,
    onLongClick: () -> Unit,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        isDragging -> AppDesign.accentColor.copy(alpha = 0.7f)
        isTarget -> JungleGreen.copy(alpha = 0.3f)
        else -> AppDesign.secondaryColor
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        color = backgroundColor,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isDragging) 12.dp else 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Playing indicator for Folders
            if (vm.playingFolderName.value != null && title == Res.folders) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NowPlayingAnimation(barHeight = 10.dp, color = JungleGreen)
                }
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    icon, 
                    null, 
                    tint = if (isDragging) Color.White else AppDesign.iconColor, 
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    title,
                    color = AppDesign.textColorPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
            }
        }
    }
}

@Composable
fun OptionItem(text: String, icon: ImageVector, isDark: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = JungleGreen)
        Spacer(Modifier.width(16.dp))
        Text(text, color = AppDesign.getTextColor(isDark))
    }
}

@Composable
fun ModesListView(vm: MusicViewModel, isWide: Boolean = false) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var reorderFromIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Modes", vm, onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } })
        LazyColumn {
            itemsIndexed(vm.modesOrder) { index, modeKey ->
                val isDragging = reorderFromIndex == index
                
                Box(modifier = Modifier.background(if (isDragging) JungleGreen.copy(alpha = 0.2f) else Color.Transparent)) {
                    when (modeKey) {
                        "Cooking" -> ModeItem(
                            title = "Cooking Mode",
                            subtitle = "Max Volume & Bass",
                            icon = Icons.Default.Restaurant,
                            isActive = vm.isCookingModeActive.value,
                            onCheckedChange = { 
                                if (reorderFromIndex != null) {
                                    vm.swapModes(reorderFromIndex!!, index)
                                    reorderFromIndex = null
                                } else {
                                    vm.setCookingMode(it)
                                }
                            },
                            onLongClick = { reorderFromIndex = index },
                            textColor = textColor
                        )
                        "Sleep" -> ModeItem(
                            title = "Sleep Mode",
                            subtitle = "Low Volume & 30m Timer",
                            icon = Icons.Default.Bedtime,
                            isActive = vm.isSleepModeActive.value,
                            onCheckedChange = { 
                                if (reorderFromIndex != null) {
                                    vm.swapModes(reorderFromIndex!!, index)
                                    reorderFromIndex = null
                                } else {
                                    vm.setSleepMode(it)
                                }
                            },
                            onLongClick = { reorderFromIndex = index },
                            textColor = textColor
                        )
                        "Focus" -> ModeItem(
                            title = "Focus Mode",
                            subtitle = "Classical EQ & Moderate Volume",
                            icon = Icons.Default.Psychology,
                            isActive = vm.isFocusModeActive.value,
                            onCheckedChange = { 
                                if (reorderFromIndex != null) {
                                    vm.swapModes(reorderFromIndex!!, index)
                                    reorderFromIndex = null
                                } else {
                                    vm.setFocusMode(it)
                                }
                            },
                            onLongClick = { reorderFromIndex = index },
                            textColor = textColor
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModeItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isActive: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onLongClick: () -> Unit,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onCheckedChange(!isActive) },
                onLongClick = onLongClick
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            tint = if (isActive) JungleGreen else Color.Gray,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(if (isActive) "Active - $subtitle" else "Disabled", color = Color.Gray, fontSize = 12.sp)
        }
        Switch(
            checked = isActive,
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
fun ArchivedSongsView(vm: MusicViewModel, isWide: Boolean = false) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    
    val archivedSongs = remember(vm.archivedSongIds.size) {
        vm.getArchivedSongs()
    }
    
    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Archived Songs", vm, onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } })
        
        Text(
            "These songs are hidden from your main library. Long press to options or click to play.",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.padding(16.dp)
        )
        
        if (archivedSongs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No archived songs", color = Color.Gray)
            }
        } else {
            SongListView(
                vm = vm,
                songs = archivedSongs,
                title = "Archived",
                onBack = { vm.currentLibraryView.value = "CATEGORIES" }
            )
        }
    }
}

@Composable
fun ArtistListView(vm: MusicViewModel, isWide: Boolean = false) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    val searchQuery = vm.globalSearchQuery.value

    val filteredArtists = remember(vm.artists, searchQuery) {
        if (searchQuery.isEmpty()) vm.artists
        else vm.artists.filter { it.name.fuzzyMatches(searchQuery) }
    }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Artists", vm, onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } })
        
        IconButton(onClick = { vm.isArtistSortDialogVisible.value = true }, modifier = Modifier.align(Alignment.End).padding(end = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sort", color = JungleGreen, fontSize = 12.sp)
                Icon(Icons.AutoMirrored.Filled.Sort, null, tint = JungleGreen, modifier = Modifier.size(16.dp))
            }
        }
        LazyColumn {
            items(filteredArtists) { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedArtist.value = a; vm.currentLibraryView.value = "ARTIST SONGS"
                    }.padding(16.dp), 
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformCircularImage(
                        uri = a.customArt,
                        fallbackIcon = Icons.Default.Person,
                        size = 48,
                        songUriForFallback = a.songs.firstOrNull()?.uri
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (vm.playingSource.value == a.name) {
                                Spacer(Modifier.width(8.dp))
                                NowPlayingAnimation(barHeight = 12.dp)
                            }
                        }
                        Text("${a.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumListView(vm: MusicViewModel, isWide: Boolean = false) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    val searchQuery = vm.globalSearchQuery.value

    val filteredAlbums = remember(vm.albums, searchQuery) {
        if (searchQuery.isEmpty()) vm.albums
        else vm.albums.filter { it.name.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) }
    }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Albums", vm, onBack = if (isWide) null else { { vm.currentLibraryView.value = "CATEGORIES" } })
        
        IconButton(onClick = { vm.isAlbumSortDialogVisible.value = true }, modifier = Modifier.align(Alignment.End).padding(end = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sort", color = JungleGreen, fontSize = 12.sp)
                Icon(Icons.AutoMirrored.Filled.Sort, null, tint = JungleGreen, modifier = Modifier.size(16.dp))
            }
        }
        LazyColumn {
            items(filteredAlbums) { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedAlbum.value = a; vm.currentLibraryView.value = "ALBUM SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Album, null, tint = JungleGreen)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(a.name, color = textColor, fontSize = 16.sp)
                            if (vm.playingSource.value == a.name) {
                                Spacer(Modifier.width(8.dp))
                                NowPlayingAnimation(barHeight = 12.dp)
                            }
                        }
                        Text("${a.artist} - ${a.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderView(
    vm: MusicViewModel,
    picker: Any // Abstracted
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    val searchQuery = vm.globalSearchQuery.value

    val filteredFolders = remember(vm.folders, searchQuery) {
        if (searchQuery.isEmpty()) vm.folders
        else vm.folders.filter { it.name.fuzzyMatches(searchQuery) }
    }

    if (vm.currentFolderView.value == "LIST") {
        var showCreateFolder by remember { mutableStateOf(false) }
        var reorderFromIndex by remember { mutableStateOf<Int?>(null) }
        
        Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
            // Header removed as per user request
            
            // SearchBar removed
            
            // ... buttons ...

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Button(
                    onClick = { vm.pickFolderAndScan() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
                ) {
                    Icon(Icons.Default.FolderOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Folder from Computer")
                }
                
                Spacer(Modifier.height(8.dp))
                
                Button(
                    onClick = { showCreateFolder = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreen.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.CreateNewFolder, null)
                    Spacer(Modifier.width(8.dp))
                    Text("New Folder")
                }
            }

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
                itemsIndexed(filteredFolders) { index, f ->
                    val isDragging = reorderFromIndex == index
                    val isTarget = reorderFromIndex != null && reorderFromIndex != index
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (reorderFromIndex != null) {
                                        if (reorderFromIndex != index) {
                                            vm.swapFolders(reorderFromIndex!!, index)
                                        }
                                        reorderFromIndex = null
                                    } else {
                                        vm.selectedFolder.value = f
                                        vm.currentFolderView.value = "DETAIL"
                                    }
                                },
                                onLongClick = { reorderFromIndex = index }
                            )
                            .background(
                                when {
                                    isDragging -> AppDesign.accentColor.copy(alpha = 0.3f)
                                    isTarget -> JungleGreen.copy(alpha = 0.1f)
                                    else -> Color.Transparent
                                }
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(vm.getFolderIcon(f), null, tint = AppDesign.folderIconColor, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(f.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                if (vm.playingFolderName.value == f.originalPath || vm.playingFolderName.value == f.name) {
                                    Spacer(Modifier.width(8.dp))
                                    NowPlayingAnimation(barHeight = 12.dp)
                                }
                            }
                            if (f.originalPath.isNotEmpty() && f.originalPath != "Music") {
                                Text(
                                    f.originalPath, 
                                    color = Color.Gray, 
                                    fontSize = 11.sp, 
                                    maxLines = 1, 
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("${f.songs.size} songs", color = Color.Gray.copy(alpha = 0.7f), fontSize = 12.sp)
                        }
                        IconButton(onClick = {
                            vm.folderToManage.value = f
                            vm.isFolderMenuVisible.value = true
                        }) {
                            Icon(Icons.Default.MoreVert, null, tint = textColor)
                        }
                    }
                }
            }
        }

        if (showCreateFolder) {
            var folderName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showCreateFolder = false },
                title = { Text("New Folder", color = textColor) },
                text = {
                    TextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        placeholder = { Text("Folder Name", color = Color.Gray) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = AppDesign.backgroundColor,
                            unfocusedContainerColor = AppDesign.backgroundColor,
                            cursorColor = JungleGreen,
                            focusedIndicatorColor = JungleGreen,
                            unfocusedIndicatorColor = Color.Gray
                        )
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (folderName.isNotBlank()) {
                            vm.createNewFolder(folderName)
                            showCreateFolder = false
                        }
                    }) {
                        Text("Create", color = JungleGreen)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateFolder = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                },
                containerColor = AppDesign.getSurfaceColor(isDark)
            )
        }
    } else {
        val folder = vm.selectedFolder.value
        SongListView(
            vm,
            folder?.songs.orEmpty(),
            folder?.name ?: "Folder",
            isFolder = true,
            onBack = { vm.currentFolderView.value = "LIST" }
        )
    }
}

@Composable
fun SearchBar(
    query: String, 
    onQueryChange: (String) -> Unit, 
    placeholder: String = "Search...",
    onSearch: (() -> Unit)? = null
) {
    val isDark = AppDesign.getBackgroundColor(true) == AppDesign.backgroundColor
    val textColor = AppDesign.getTextColor(isDark)
    
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(placeholder, color = Color.Gray) },
        leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, null, tint = Color.Gray)
                    }
                }
                if (onSearch != null) {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Default.Language, null, tint = JungleGreen)
                    }
                }
            }
        },
        singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            imeAction = if (onSearch != null) androidx.compose.ui.text.input.ImeAction.Search else androidx.compose.ui.text.input.ImeAction.Done
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
            onSearch = { onSearch?.invoke() }
        ),
        shape = RoundedCornerShape(12.dp),
        textStyle = LocalTextStyle.current.copy(color = textColor),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = JungleGreen,
            unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f),
            cursorColor = JungleGreen,
            focusedTextColor = textColor,
            unfocusedTextColor = textColor
        )
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongListView(
    vm: MusicViewModel,
    songs: List<Song>,
    title: String,
    isPlaylist: Boolean = false,
    isFolder: Boolean = false,
    hasSort: Boolean = false,
    onEdit: ((Song) -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var showSongOptions by remember { mutableStateOf<Song?>(null) }
    val searchQuery = vm.globalSearchQuery.value
    val lazyListState = rememberLazyListState()
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val filteredSongs = remember(songs, searchQuery) {
        if (searchQuery.isEmpty()) songs
        else songs.filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) }
    }

    // Търсим предложения за плейлиста
    LaunchedEffect(title, songs.size) {
        if (isPlaylist && songs.isNotEmpty()) {
            val playlistObj = vm.playlists.find { it.name == title } ?: Playlist(name = title, songs = songs)
            vm.fetchSuggestionsForPlaylist(playlistObj)
        } else {
            vm.playlistSuggestions.clear()
            vm.isSuggestionsLoading.value = false
        }
    }

    LaunchedEffect(vm.scrollToSongId.value) {
        val targetId = vm.scrollToSongId.value
        if (targetId != null) {
            val index = filteredSongs.indexOfFirst { it.id == targetId }
            if (index != -1) {
                // Първо отиваме близо до елемента без анимация, ако е далеч
                val currentIndex = lazyListState.firstVisibleItemIndex
                if (kotlin.math.abs(index - currentIndex) > 50) {
                    lazyListState.scrollToItem(if (index > 10) index - 5 else 0)
                }
                // След това правим финално плавно наместване
                lazyListState.animateScrollToItem(index)
            }
            vm.scrollToSongId.value = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (selectedIds.isEmpty()) {
            Header(
                title, 
                vm, 
                hasSort = hasSort, 
                hasFilter = !isFolder && !isPlaylist,
                onMoreClick = if (isFolder) {
                    {
                        vm.folderToManage.value = vm.selectedFolder.value
                        vm.isFolderMenuVisible.value = true
                    }
                } else null,
                onBack = onBack
            )
        } else {
            // Selection Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedIds = emptySet() }) {
                    Icon(Icons.Default.Close, null, tint = textColor)
                }
                Text("${selectedIds.size} Selected", color = JungleGreen, fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.weight(1f))
                
                IconButton(onClick = {
                    val selectedList = filteredSongs.filter { it.id in selectedIds }
                    // Handle batch add (we'll use the first one to trigger dialog, but we'll need a better way)
                    // For now, let's just add them one by one if a playlist is selected
                    // Or we can add a batch action to VM
                    vm.songToAddToPlaylist.value = selectedList.firstOrNull() 
                    // Note: This needs VM support for multiple songs to be truly useful
                }) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null, tint = JungleGreen)
                }
                
                IconButton(onClick = {
                    filteredSongs.filter { it.id in selectedIds }.forEach { vm.deleteSong(it, shouldScan = false) }
                    vm.scanForMusic()
                    selectedIds = emptySet()
                }) {
                    Icon(Icons.Default.Delete, null, tint = Color.Red)
                }
            }
        }
        
        LazyColumn(
            modifier = Modifier.fillMaxSize(), 
            contentPadding = PaddingValues(bottom = 80.dp),
            state = lazyListState
        ) {
            items(filteredSongs) { s ->
                val isCur = s.id == vm.currentSong.value?.id && (
                    (isFolder && vm.playingFolderName.value == title) ||
                    (isPlaylist && vm.playingSource.value == title) ||
                    (!isFolder && !isPlaylist && vm.playingSource.value == title)
                )
                val isSelected = selectedIds.contains(s.id)
                Row(
                    modifier = Modifier.fillMaxWidth().combinedClickable(
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (isSelected) selectedIds - s.id else selectedIds + s.id
                            } else {
                                if (isFolder) {
                                    // Използваме оригиналния път за по-голяма точност при намиране на опашката по-късно
                                    val fPath = vm.selectedFolder.value?.originalPath ?: title
                                    vm.playSong(s, filteredSongs, sourceName = null, folderName = fPath)
                                    vm.isNowPlayingFull.value = true
                                } else {
                                    if (vm.currentSong.value?.id == s.id) {
                                        vm.isNowPlayingFull.value = true
                                    } else {
                                        vm.playSong(s, filteredSongs, sourceName = title, folderName = null)
                                        vm.isNowPlayingFull.value = true 
                                    }
                                }
                            }
                        },
                        onLongClick = { 
                            selectedIds = selectedIds + s.id 
                        }
                    ).background(if (isSelected) JungleGreen.copy(alpha = 0.2f) else Color.Transparent)
                    .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedIds.isNotEmpty()) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { 
                                selectedIds = if (it) selectedIds + s.id else selectedIds - s.id 
                            },
                            colors = CheckboxDefaults.colors(checkedColor = JungleGreen)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    PlatformCircularImage(
                        uri = s.customArt,
                        fallbackIcon = if (s.isVideo) Icons.Default.PlayCircle else Icons.Default.MusicNote,
                        size = 40,
                        songUriForFallback = s.uri
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                s.title, 
                                color = if (isCur) JungleGreen else textColor, 
                                fontSize = 17.sp, 
                                maxLines = 1, 
                                fontWeight = if (isCur) FontWeight.Black else FontWeight.Bold,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isCur) {
                                Spacer(Modifier.width(8.dp))
                                NowPlayingAnimation(barHeight = 14.dp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                            val ext = s.path.substringAfterLast('.', "").uppercase()
                            if (ext.isNotEmpty() && ext.length <= 4) {
                                Surface(
                                    color = JungleGreen.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Text(
                                        text = if (ext == "MP3" || ext == "M4A" || ext == "WAV") ext else "HQ",
                                        color = JungleGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(s.artist, color = Color.Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = { vm.toggleFavorite(s) }) {
                        Icon(if (vm.isSongFavorite(s)) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (vm.isSongFavorite(s)) JungleGreen else Color.Gray)
                    }
                    IconButton(onClick = { showSongOptions = s }) {
                        Icon(Icons.Default.MoreVert, null, tint = Color.Gray)
                    }
                }
            }

            // --- Spotify-like Suggestions Section ---
            if (isPlaylist) {
                item {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Recommended for you",
                            color = JungleGreen,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        if (vm.isSuggestionsLoading.value && vm.playlistSuggestions.isEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = JungleGreen, strokeWidth = 2.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("Finding similar songs...", color = Color.Gray, fontSize = 14.sp)
                            }
                        } else if (vm.playlistSuggestions.isEmpty() && !vm.isSuggestionsLoading.value) {
                            Text(
                                if (songs.size < 3) "Add more songs to get better recommendations" 
                                else "No recommendations found. Try adding a different song.", 
                                color = Color.Gray, 
                                fontSize = 12.sp
                            )
                        }
                        
                        // Horizontal scroll of suggestions
                        if (vm.playlistSuggestions.isNotEmpty()) {
                            androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(vm.playlistSuggestions.size) { index ->
                                val suggestion = vm.playlistSuggestions[index]
                                Column(
                                    modifier = Modifier.width(140.dp).clickable {
                                        // Play suggestion immediately
                                        vm.playSong(suggestion, vm.playlistSuggestions.toList(), "Recommendations")
                                    },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(120.dp),
                                        shadowElevation = 4.dp
                                    ) {
                                        PlatformCircularImage(
                                            uri = suggestion.customArt,
                                            fallbackIcon = Icons.Default.MusicNote,
                                            size = 120,
                                            isCircular = false
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        suggestion.title,
                                        color = textColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        suggestion.artist,
                                        color = Color.Gray,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                    
                                    // Add to playlist button
                                    TextButton(
                                        onClick = {
                                            val playlist = vm.playlists.find { it.name == title }
                                            if (playlist != null) {
                                                vm.addSongToPlaylist(suggestion, playlist)
                                            }
                                        },
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Icon(Icons.Default.Add, null, tint = JungleGreen, modifier = Modifier.size(16.dp))
                                        Text(" ADD", color = JungleGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSongOptions != null) {
        val song = showSongOptions!!
        AlertDialog(
            onDismissRequest = { showSongOptions = null },
            containerColor = AppDesign.getSurfaceColor(isDark),
            title = { Text(song.title, color = textColor, maxLines = 1) },
            text = {
                Column {
                    OptionItem("Add to/Remove from Playlist", Icons.AutoMirrored.Filled.PlaylistAdd, isDark) {
                        vm.songToAddToPlaylist.value = song
                        showSongOptions = null
                    }
                    OptionItem("Edit", Icons.Default.Edit, isDark) {
                        vm.songToEdit.value = song
                        showSongOptions = null
                    }
                    OptionItem("Share", Icons.Default.Share, isDark) {
                        vm.songToShare.value = song
                        vm.isShareDialogVisible.value = true
                        showSongOptions = null
                    }
                    OptionItem("Archive", Icons.Default.Archive, isDark) {
                        if (vm.archivedSongIds.contains(song.id)) {
                            vm.unarchiveSong(song)
                        } else {
                            vm.archiveSong(song)
                        }
                        showSongOptions = null
                    }
                    OptionItem("Delete", Icons.Default.Delete, isDark) {
                        vm.deleteSong(song)
                        showSongOptions = null
                    }
                }
            },
            confirmButton = {}
        )
    }
}
}

@Composable
fun Header(
    title: String,
    vm: MusicViewModel,
    hasSort: Boolean = false,
    hasFilter: Boolean = false,
    onMoreClick: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    val textColor = AppDesign.getTextColor(vm.darkMode.value)
    Row(
        verticalAlignment = Alignment.CenterVertically, 
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (onBack != null) {
                IconButton(onClick = onBack) { 
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor) 
                }
            }
        }
        
        Text(
            title, 
            color = JungleGreen, 
            modifier = Modifier.weight(1f), 
            fontSize = 22.sp, 
            fontWeight = FontWeight.Black, 
            maxLines = 1,
            textAlign = TextAlign.Center,
            letterSpacing = 0.5.sp
        )
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (hasFilter) {
                IconButton(onClick = { vm.isFilterDialogVisible.value = true }) {
                    Icon(Icons.Default.FilterList, null, tint = if (vm.selectedGenreFilter.value != null) JungleGreen else textColor)
                }
            }
            if (hasSort) {
                IconButton(onClick = { vm.isSortDialogVisible.value = true }) {
                    Icon(Icons.Default.Sort, null, tint = textColor)
                }
            }
            if (onMoreClick != null) {
                IconButton(onClick = onMoreClick) {
                    Icon(Icons.Default.MoreVert, null, tint = textColor)
                }
            }
            // Spacer to keep title centered if no icons on the right
            if (!hasFilter && !hasSort && onMoreClick == null) {
                Spacer(Modifier.size(48.dp))
            }
        }
    }
}
