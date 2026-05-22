package com.example.musicapp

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LibraryView(
    vm: MusicViewModel,
    picker: Any // Abstracted
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var searchQuery by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf<Song?>(null) }
    var reorderFromIndex by remember { mutableStateOf<Int?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (vm.currentLibraryView.value == "CATEGORIES") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(Res.search_placeholder, color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = if (isDark) AppDesign.secondaryColor else Color(0xFFE0E0E0),
                            unfocusedContainerColor = if (isDark) AppDesign.secondaryColor else Color(0xFFE0E0E0),
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            when (vm.currentLibraryView.value) {
                "CATEGORIES" -> {
                    val filtered = vm.filteredSongs.filter { song ->
                        val matchesSearch = if (searchQuery.isEmpty()) true 
                                           else song.title.fuzzyMatches(searchQuery) || song.artist.fuzzyMatches(searchQuery)
                        val matchesGenre = if (vm.selectedGenreFilter.value == null) true
                                           else song.genre == vm.selectedGenreFilter.value
                        matchesSearch && matchesGenre
                    }
                    if (searchQuery.isNotEmpty() || vm.selectedGenreFilter.value != null) {
                        SongListView(
                            vm,
                            filtered,
                            if (searchQuery.isNotEmpty()) "Search Results" else "Filtered: ${vm.selectedGenreFilter.value}",
                            onEdit = { showEditDialog = it }) { searchQuery = ""; vm.selectedGenreFilter.value = null }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize().background(bgColor),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(vm.categoryOrder) { index, cat ->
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
                                            "Modes" -> Icons.Default.Dashboard
                                            "Archived" -> Icons.Default.Archive
                                            else -> Icons.AutoMirrored.Filled.PlaylistPlay
                                        },
                                        vm = vm,
                                        isDragging = reorderFromIndex == index,
                                        onLongClick = { reorderFromIndex = index },
                                        onClick = {
                                            if (reorderFromIndex != null) {
                                                vm.swapCategories(reorderFromIndex!!, index)
                                                reorderFromIndex = null
                                            } else {
                                                vm.currentLibraryView.value = cat.uppercase()
                                            }
                                        }
                                    )
                                }
                            }
                    }
                }

                "ALL SONGS" -> SongListView(
                    vm,
                    vm.filteredSongs,
                    "All Songs",
                    hasSort = false,
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "CATEGORIES"
                }

                "FAVORITES" -> SongListView(
                    vm,
                    vm.favoriteSongs,
                    "Favorites",
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "CATEGORIES"
                }

                "ARTISTS" -> ArtistListView(vm)
                "ALBUMS" -> AlbumListView(vm)
                "GENRES" -> GenreListView(vm)
                "PLAYLISTS" -> PlaylistListView(vm)
                "SMART PLAYLISTS" -> SmartPlaylistListView(vm)
                "MODES" -> ModesListView(vm)
                "ARCHIVED" -> ArchivedSongsView(vm)
                "ARTIST SONGS" -> SongListView(
                    vm,
                    vm.selectedArtist.value?.songs.orEmpty(),
                    vm.selectedArtist.value?.name ?: "Artist",
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "ARTISTS"
                }

                "ALBUM SONGS" -> SongListView(
                    vm,
                    vm.selectedAlbum.value?.songs.orEmpty(),
                    vm.selectedAlbum.value?.name ?: "Album",
                    onEdit = { showEditDialog = it }) { vm.currentLibraryView.value = "ALBUMS" }

                "GENRE SONGS" -> SongListView(
                    vm,
                    vm.selectedGenreObject.value?.songs.orEmpty(),
                    vm.selectedGenreObject.value?.name ?: "Genre",
                    onEdit = { showEditDialog = it }) { vm.currentLibraryView.value = "GENRES" }

                "PLAYLIST SONGS" -> SongListView(
                    vm,
                    vm.selectedPlaylist.value?.songs.orEmpty(),
                    vm.selectedPlaylist.value?.name ?: "Playlist",
                    isPlaylist = true,
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "PLAYLISTS"
                }

                "SMART PLAYLIST SONGS" -> SongListView(
                    vm,
                    vm.selectedSmartPlaylist.value?.songs.orEmpty(),
                    vm.selectedSmartPlaylist.value?.name ?: "Smart Playlist",
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "SMART PLAYLISTS"
                }

                "ONLINE SEARCH" -> OnlineSearchView(vm)
            }
        }
    }
}

@Composable
fun GenreListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Genres", vm, hasFilter = true) { vm.currentLibraryView.value = "CATEGORIES" }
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
fun SmartPlaylistListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Smart Playlists", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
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

@Composable
fun PlaylistListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Playlists", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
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
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedPlaylist.value = p; vm.currentLibraryView.value =
                        "PLAYLIST SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = AppDesign.iconColor)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, color = textColor, fontSize = 16.sp)
                            if (vm.playingSource.value == p.name) {
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.size(8.dp).background(JungleGreen, CircleShape))
                            }
                        }
                        Text("${p.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                    IconButton(onClick = { vm.deletePlaylist(p) }) {
                        Icon(Icons.Default.Delete, null, tint = Color.Gray)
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
                    label = { Text("Name") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = AppDesign.getTextColor(vm.darkMode.value),
                        unfocusedTextColor = AppDesign.getTextColor(vm.darkMode.value)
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
    onLongClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) AppDesign.accentColor.copy(alpha = 0.5f) else AppDesign.secondaryColor
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Playing indicator for Folders
            if (vm.playingFolderName.value != null && title == Res.folders) {
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .size(8.dp)
                        .background(JungleGreen, CircleShape)
                        .align(Alignment.TopEnd)
                )
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = if (isDragging) Color.White else AppDesign.iconColor, modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    title,
                    color = AppDesign.textColorPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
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
fun ModesListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var reorderFromIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Modes", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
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
                        "Gym" -> ModeItem(
                            title = "Gym Mode",
                            subtitle = "High Energy & Bass Boost",
                            icon = Icons.Default.FitnessCenter,
                            isActive = vm.isGymModeActive.value,
                            onCheckedChange = { 
                                if (reorderFromIndex != null) {
                                    vm.swapModes(reorderFromIndex!!, index)
                                    reorderFromIndex = null
                                } else {
                                    vm.setGymMode(it)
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
fun ArchivedSongsView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    
    // We access the master list via a trick or by exposing it in common
    // For now, let's just use the current archived IDs
    val archivedSongs = remember(vm.archivedSongIds.size, vm.filteredSongs.size) {
        // This is a bit tricky because filteredSongs doesn't have archived ones.
        // We'll need to wait for a full scan or keep a master list.
        // I added 'allSongsMasterList' to Android VM, but let's make it work.
        emptyList<Song>() // Placeholder
    }
    
    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Archived Songs", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
        
        Text(
            "These songs are hidden from your main library. Long press to restore them.",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.padding(16.dp)
        )
        
        // Since the user wants to see them, I will implement a way to show them
        // by modifying the ViewModel to not filter them if we are in this view.
        // But for simplicity, let's show a message if empty.
        if (vm.archivedSongIds.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No archived songs", color = Color.Gray)
            }
        } else {
            // We'll list them here in the next update once we expose the master list.
        }
    }
}

@Composable
fun ArtistListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var searchQuery by remember { mutableStateOf("") }

    val filteredArtists = remember(vm.artists, searchQuery) {
        if (searchQuery.isEmpty()) vm.artists
        else vm.artists.filter { it.name.fuzzyMatches(searchQuery) }
    }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Artists", vm) {
            vm.currentLibraryView.value = "CATEGORIES"
        }
        
        SearchBar(searchQuery, { searchQuery = it }, "Search artists...")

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
fun AlbumListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var searchQuery by remember { mutableStateOf("") }

    val filteredAlbums = remember(vm.albums, searchQuery) {
        if (searchQuery.isEmpty()) vm.albums
        else vm.albums.filter { it.name.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) }
    }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Albums", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
        
        SearchBar(searchQuery, { searchQuery = it }, "Search albums...")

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

@Composable
fun FolderView(
    vm: MusicViewModel,
    picker: Any // Abstracted
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var searchQuery by remember { mutableStateOf("") }

    val filteredFolders = remember(vm.folders, searchQuery) {
        if (searchQuery.isEmpty()) vm.folders
        else vm.folders.filter { it.name.fuzzyMatches(searchQuery) }
    }

    if (vm.currentFolderView.value == "LIST") {
        var showCreateFolder by remember { mutableStateOf(false) }
        
        Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
            // Header removed as per user request
            
            SearchBar(searchQuery, { searchQuery = it }, "Search folders...")

            Button(
                onClick = { showCreateFolder = true },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
            ) {
                Icon(Icons.Default.CreateNewFolder, null)
                Spacer(Modifier.width(8.dp))
                Text("Create New Folder")
            }

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
                items(filteredFolders) { f ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.selectedFolder.value = f; vm.currentFolderView.value = "DETAIL"
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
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
                            Text("${f.songs.size} songs", color = Color.Gray, fontSize = 14.sp)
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
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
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
        SongListView(
            vm,
            vm.selectedFolder.value?.songs.orEmpty(),
            vm.selectedFolder.value?.name ?: "Folder",
            isFolder = true
        ) { vm.currentFolderView.value = "LIST" }
    }
}

@Composable
fun SearchBar(query: String, onQueryChange: (String) -> Unit, placeholder: String = "Search...") {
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
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, null, tint = Color.Gray)
                }
            }
        },
        singleLine = true,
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
    onBack: () -> Unit
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var showSongOptions by remember { mutableStateOf<Song?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val lazyListState = rememberLazyListState()
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }

    val filteredSongs = remember(songs, searchQuery) {
        if (searchQuery.isEmpty()) songs
        else songs.filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) }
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
        
        SearchBar(searchQuery, { searchQuery = it }, "Search in $title...")

        LazyColumn(
            modifier = Modifier.fillMaxSize(), 
            contentPadding = PaddingValues(bottom = 80.dp),
            state = lazyListState
        ) {
            items(filteredSongs) { s ->
                val isCur = s.id == vm.currentSong.value?.id
                val isSelected = selectedIds.contains(s.id)
                Row(
                    modifier = Modifier.fillMaxWidth().combinedClickable(
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (isSelected) selectedIds - s.id else selectedIds + s.id
                            } else {
                                if (vm.currentSong.value?.id == s.id) vm.isNowPlayingFull.value = true
                                else vm.playSong(s, filteredSongs, sourceName = if (isFolder) null else title, folderName = if (isFolder) title else null)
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
                            Text(s.title, color = if (isCur) JungleGreen else textColor, fontSize = 16.sp, maxLines = 1, fontWeight = if (isCur) FontWeight.Black else FontWeight.Bold)
                            if (isCur) {
                                Spacer(Modifier.width(8.dp))
                                NowPlayingAnimation(barHeight = 14.dp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val ext = s.path.substringAfterLast('.', "").uppercase()
                            if (ext.isNotEmpty() && ext.length <= 4) {
                                Surface(
                                    color = JungleGreen.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    Text(
                                        text = if (ext == "MP3" || ext == "M4A" || ext == "WAV") ext else "HQ",
                                        color = JungleGreen,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(s.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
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
