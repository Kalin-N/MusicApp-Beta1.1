package com.example.musicapp

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LibraryView(
    vm: MusicViewModel,
    picker: androidx.activity.result.ActivityResultLauncher<Array<String>>
) {
    val bgColor = if (vm.darkMode.value) AppDesign.libraryBackgroundColor else Color.White
    var searchQuery by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    var showEditDialog by remember { mutableStateOf<Song?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (vm.currentLibraryView.value == "CATEGORIES") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search songs, artists...", color = Color.Gray) },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = AppDesign.secondaryColor,
                            unfocusedContainerColor = AppDesign.secondaryColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
                        shape = RoundedCornerShape(12.dp)
                    )
                    IconButton(onClick = { vm.isFilterDialogVisible.value = true }) {
                        Icon(
                            Icons.Default.FilterList,
                            null,
                            tint = if (vm.selectedGenreFilter.value != null) JungleGreen else Color.Gray
                        )
                    }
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
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().background(bgColor).padding(16.dp)
                        ) {
                            itemsIndexed(vm.categoryOrder) { index, cat ->
                                CategoryRow(
                                    cat, when (cat) {
                                        "All Songs" -> Icons.Default.MusicNote; "Artists" -> Icons.Default.Person; "Albums" -> Icons.Default.Album; "Genres" -> Icons.Default.Style; "Favorites" -> Icons.Default.Favorite; "Smart Playlists" -> Icons.Default.AutoFixHigh; else -> Icons.AutoMirrored.Filled.PlaylistPlay
                                    }, vm,
                                    onMoveUp = { vm.moveCategoryUp(index) },
                                    onMoveDown = { vm.moveCategoryDown(index) }) {
                                    vm.currentLibraryView.value = cat.uppercase()
                                }
                            }
                        }
                    }
                }

                "ALL SONGS" -> SongListView(
                    vm,
                    vm.filteredSongs,
                    "All Songs",
                    hasSort = true,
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
            }
        }

        if (showEditDialog != null) {
            var title by remember { mutableStateOf(showEditDialog!!.title) }
            var artist by remember { mutableStateOf(showEditDialog!!.artist) }
            var artUri by remember { mutableStateOf(showEditDialog!!.customArt ?: "") }

            val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                uri?.let {
                    ctx.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    artUri = it.toString()
                }
            }

            AlertDialog(
                onDismissRequest = { showEditDialog = null },
                containerColor = AppDesign.secondaryColor,
                title = { Text("Edit Song Info", color = Color.White) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        TextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Title") },
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            value = artist,
                            onValueChange = { artist = it },
                            label = { Text("Artist") },
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("Artwork", color = JungleGreen, fontWeight = FontWeight.Bold)

                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Button(onClick = {
                                val query = "$artist $title album art"
                                val url = "https://www.google.com/search?q=${Uri.encode(query)}&tbm=isch"
                                openLink(ctx, url, url)
                            }, colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)) {
                                Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp))
                                Text(" Google", fontSize = 10.sp)
                            }
                            Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)) {
                                Icon(Icons.Default.Image, null, modifier = Modifier.size(18.dp))
                                Text(" Gallery", fontSize = 10.sp)
                            }
                        }

                        TextField(
                            value = artUri,
                            onValueChange = { artUri = it },
                            label = { Text("Image URL") },
                            placeholder = { Text("Paste link from Google here", color = Color.Gray) },
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.updateSongMetadata(
                            showEditDialog!!,
                            title,
                            artist,
                            artUri.ifBlank { null }
                        ); showEditDialog = null
                    }) { Text("Save", color = JungleGreen) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showEditDialog = null
                    }) { Text("Cancel", color = Color.Gray) }
                }
            )
        }
    }
}

@Composable
fun GenreListView(vm: MusicViewModel) {
    val bgColor = if (vm.darkMode.value) AppDesign.libraryBackgroundColor else Color.White
    val textColor = if (vm.darkMode.value) Color.White else Color.Black
    var showPlaylistDialog by remember { mutableStateOf<Genre?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Genres", vm) { vm.currentLibraryView.value = "CATEGORIES" }
        LazyColumn {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.currentLibraryView.value = "ALL SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.MusicNote, null, tint = JungleGreen, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("All Songs", color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${vm.filteredSongs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
            items(vm.genres) { g ->
                val count = g.songs.size
                val topArtists = vm.getTopArtistsForGenre(g.name)
                
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedGenreObject.value = g
                        vm.currentLibraryView.value = "GENRE SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(vm.getGenreIcon(g.name), null, tint = JungleGreen, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(g.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        if (topArtists.isNotEmpty()) {
                            Text("Top: $topArtists", color = JungleGreen.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1)
                        }
                        Text("$count songs", color = Color.Gray, fontSize = 12.sp)
                    }
                    IconButton(onClick = { showPlaylistDialog = g }) {
                        Icon(Icons.Default.PlaylistAdd, null, tint = JungleGreen)
                    }
                }
            }
        }
    }

    if (showPlaylistDialog != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = null },
            containerColor = AppDesign.secondaryColor,
            title = { Text("Manage Genre in Playlists", color = Color.White) },
            text = {
                Column {
                    if (vm.playlists.isEmpty()) Text("No playlists created", color = Color.Gray)
                    vm.playlists.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(p.name, color = Color.White, modifier = Modifier.weight(1f).padding(8.dp))
                            IconButton(onClick = {
                                vm.addGenreToPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) { Icon(Icons.Default.Add, "Add", tint = JungleGreen) }
                            IconButton(onClick = {
                                vm.removeGenreFromPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) { Icon(Icons.Default.RemoveCircleOutline, "Remove", tint = Color.Red) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistDialog = null }) { Text("Close", color = JungleGreen) }
            }
        )
    }
}

@Composable
fun SmartPlaylistListView(vm: MusicViewModel) {
    val bgColor = if (vm.darkMode.value) AppDesign.libraryBackgroundColor else Color.White
    val textColor = if (vm.darkMode.value) Color.White else Color.Black

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Smart Playlists", vm) { vm.currentLibraryView.value = "CATEGORIES" }
        Text(
            "Auto-generated based on your music",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyColumn {
            items(vm.smartPlaylists) { p ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedSmartPlaylist.value = p
                        vm.currentLibraryView.value = "SMART PLAYLIST SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        when(p.name) {
                            "Recently Added" -> Icons.Default.AutoGraph
                            "Fun & Party" -> Icons.Default.AutoFixHigh
                            else -> Icons.Default.AutoAwesome
                        }, 
                        null, 
                        tint = JungleGreen
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${p.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistListView(vm: MusicViewModel) {
    val bgColor = if (vm.darkMode.value) AppDesign.libraryBackgroundColor else Color.White
    val textColor = if (vm.darkMode.value) Color.White else Color.Black
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Playlists", vm) { vm.currentLibraryView.value = "CATEGORIES" }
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
                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = JungleGreen)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, color = textColor, fontSize = 16.sp)
                        Text("${p.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                    IconButton(onClick = { vm.deletePlaylist(p) }) {
                        Icon(
                            Icons.Default.Delete,
                            null,
                            tint = Color.Gray
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false }, containerColor = Color(0xFF1E1E1E),
            title = { Text("New Playlist", color = Color.White) },
            text = {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createPlaylist(name); showCreate = false
                }) { Text("Create", color = JungleGreen) }
            }
        )
    }
}

@Composable
fun CategoryRow(
    title: String,
    icon: ImageVector,
    vm: MusicViewModel,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onClick: () -> Unit
) {
    val isPlayingHere = when (title) {
        "All Songs" -> vm.playingSource.value == "All Songs"
        "Artists" -> vm.playingSource.value != null && vm.artists.any { it.name == vm.playingSource.value }
        "Albums" -> vm.playingSource.value != null && vm.albums.any { it.name == vm.playingSource.value }
        "Genres" -> vm.playingSource.value != null && vm.genres.any { it.name == vm.playingSource.value }
        "Favorites" -> vm.playingSource.value == "Favorites"
        "Playlists" -> vm.playingSource.value != null && vm.playlists.any { it.name == vm.playingSource.value }
        "Smart Playlists" -> vm.playingSource.value != null && vm.smartPlaylists.any { it.name == vm.playingSource.value }
        else -> vm.playingSource.value == title
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = AppDesign.secondaryColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = JungleGreen, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(16.dp))
            Text(
                title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (isPlayingHere) {
                Icon(Icons.Default.PlayCircle, null, tint = JungleGreen, modifier = Modifier.size(24.dp).padding(end = 8.dp))
            }
            IconButton(onClick = onMoveUp) {
                Icon(
                    Icons.Default.KeyboardArrowUp,
                    null,
                    tint = Color.Gray
                )
            }
            IconButton(onClick = onMoveDown) {
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    null,
                    tint = Color.Gray
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArtistListView(vm: MusicViewModel) {
    val bgColor = if (vm.darkMode.value) AppDesign.libraryBackgroundColor else Color.White
    val textColor = if (vm.darkMode.value) Color.White else Color.Black
    var showPlaylistDialog by remember { mutableStateOf<Artist?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showEditArtist by remember { mutableStateOf<Artist?>(null) }
    val ctx = LocalContext.current

    val filteredArtists = if (searchQuery.isEmpty()) vm.artists 
                          else vm.artists.filter { it.name.fuzzyMatches(searchQuery) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Header("Artists", vm) { vm.currentLibraryView.value = "CATEGORIES" }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.isArtistSortDialogVisible.value = true }) {
                Icon(Icons.AutoMirrored.Filled.Sort, null, tint = JungleGreen)
            }
        }
        
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search artists...", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF1E1E1E),
                unfocusedContainerColor = Color(0xFF1E1E1E),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
            shape = RoundedCornerShape(12.dp)
        )

        LazyColumn {
            items(filteredArtists) { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().combinedClickable(
                        onClick = {
                            vm.selectedArtist.value = a; vm.currentLibraryView.value = "ARTIST SONGS"
                        },
                        onLongClick = { showEditArtist = a }
                    ).padding(16.dp), 
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularImage(
                        uri = a.customArt,
                        songUriForFallback = a.songs.firstOrNull()?.uri
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            a.name,
                            color = textColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ); Text("${a.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                    IconButton(onClick = { showPlaylistDialog = a }) {
                        Icon(Icons.Default.PlaylistAdd, null, tint = JungleGreen)
                    }
                }
            }
        }
    }

    if (showEditArtist != null) {
        var artUri by remember { mutableStateOf(showEditArtist!!.customArt ?: "") }
        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                ctx.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                artUri = it.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showEditArtist = null },
            containerColor = AppDesign.secondaryColor,
            title = { Text("Edit Artist Image", color = Color.White) },
            text = {
                Column {
                    Text(showEditArtist!!.name, color = JungleGreen, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Button(onClick = {
                            val query = "${showEditArtist!!.name} artist profile"
                            val url = "https://www.google.com/search?q=${Uri.encode(query)}&tbm=isch"
                            openLink(ctx, url, url)
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)) {
                            Text("Search Google", fontSize = 10.sp)
                        }
                        Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)) {
                            Text("From Gallery", fontSize = 10.sp)
                        }
                    }

                    TextField(
                        value = artUri,
                        onValueChange = { artUri = it },
                        label = { Text("Image URL") },
                        placeholder = { Text("Paste link here", color = Color.Gray) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateArtistMetadata(showEditArtist!!, if (artUri.isBlank()) null else artUri)
                    showEditArtist = null
                }) { Text("Save", color = JungleGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showEditArtist = null }) { Text("Cancel", color = Color.Gray) }
            }
        )
    }

    if (showPlaylistDialog != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = null },
            containerColor = AppDesign.secondaryColor,
            title = { Text("Manage Artist in Playlists", color = Color.White) },
            text = {
                Column {
                    if (vm.playlists.isEmpty()) Text("No playlists created", color = Color.Gray)
                    vm.playlists.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(p.name, color = Color.White, modifier = Modifier.weight(1f).padding(8.dp))
                            IconButton(onClick = {
                                vm.addArtistToPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) { Icon(Icons.Default.Add, "Add", tint = JungleGreen) }
                            IconButton(onClick = {
                                vm.removeArtistFromPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) { Icon(Icons.Default.RemoveCircleOutline, "Remove", tint = Color.Red) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistDialog = null }) { Text("Close", color = JungleGreen) }
            }
        )
    }
}

@Composable
fun AlbumListView(vm: MusicViewModel) {
    val bgColor = if (vm.darkMode.value) AppDesign.libraryBackgroundColor else Color.White
    val textColor = if (vm.darkMode.value) Color.White else Color.Black
    var showPlaylistDialog by remember { mutableStateOf<Album?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Albums", vm) { vm.currentLibraryView.value = "CATEGORIES" }
        LazyColumn {
            items(vm.albums) { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedAlbum.value = a; vm.currentLibraryView.value = "ALBUM SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Album, null, tint = JungleGreen); Spacer(
                    Modifier.width(
                        12.dp
                    )
                ); Column(modifier = Modifier.weight(1f)) {
                    Text(
                        a.name,
                        color = textColor,
                        fontSize = 16.sp
                    ); Text(
                    "${a.artist} - ${a.songs.size} songs",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
                }
                    IconButton(onClick = { showPlaylistDialog = a }) {
                        Icon(Icons.Default.PlaylistAdd, null, tint = JungleGreen)
                    }
                }
            }
        }
    }

    if (showPlaylistDialog != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = null },
            containerColor = AppDesign.secondaryColor,
            title = { Text("Manage Album in Playlists", color = Color.White) },
            text = {
                Column {
                    if (vm.playlists.isEmpty()) Text("No playlists created", color = Color.Gray)
                    vm.playlists.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(p.name, color = Color.White, modifier = Modifier.weight(1f).padding(8.dp))
                            IconButton(onClick = {
                                vm.addAlbumToPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) { Icon(Icons.Default.Add, "Add", tint = JungleGreen) }
                            IconButton(onClick = {
                                vm.removeAlbumFromPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) { Icon(Icons.Default.RemoveCircleOutline, "Remove", tint = Color.Red) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistDialog = null }) { Text("Close", color = JungleGreen) }
            }
        )
    }
}

@Composable
fun FolderView(
    vm: MusicViewModel,
    picker: androidx.activity.result.ActivityResultLauncher<Array<String>>
) {
    val bgColor = if (vm.darkMode.value) AppDesign.foldersBackgroundColor else Color.White
    val textColor = if (vm.darkMode.value) Color.White else Color.Black
    var showCreate by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf<Folder?>(null) }
    var showRenameDialog by remember { mutableStateOf<Folder?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredFolders = if (searchQuery.isEmpty()) vm.folders 
                          else vm.folders.filter { it.name.fuzzyMatches(searchQuery) }

    if (vm.currentFolderView.value == "LIST") {
        Scaffold(floatingActionButton = {
            Column {
                FloatingActionButton(
                    onClick = { picker.launch(arrayOf("audio/*", "video/*")) },
                    containerColor = JungleGreen,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) { Icon(Icons.Default.Add, null, tint = Color.White) }
                FloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = JungleGreen
                ) { Icon(Icons.Default.CreateNewFolder, null, tint = Color.White) }
            }
        }, containerColor = bgColor) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search folders...", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF1E1E1E),
                        unfocusedContainerColor = Color(0xFF1E1E1E),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
                    shape = RoundedCornerShape(12.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredFolders) { f ->
                        val isPlayingHere = vm.playingFolderName.value == f.name
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                vm.selectedFolder.value = f; vm.currentFolderView.value = "DETAIL"
                            }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Folder,
                                    null,
                                    tint = AppDesign.folderIconColor,
                                    modifier = Modifier.size(48.dp)
                                )
                                if (isPlayingHere) {
                                    Icon(Icons.Default.PlayCircle, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(16.dp)); Column(modifier = Modifier.weight(1f)) {
                            Text(
                                f.name,
                                color = textColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ); Text("${f.songs.size} songs", color = Color.Gray, fontSize = 14.sp)
                        }
                            
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(Icons.Default.MoreVert, null, tint = Color.Gray)
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    containerColor = Color(0xFF1E1E1E)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Add to Playlist", color = Color.White) },
                                        leadingIcon = { Icon(Icons.Default.PlaylistAdd, null, tint = JungleGreen) },
                                        onClick = { showMenu = false; showPlaylistDialog = f }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Rename", color = Color.White) },
                                        leadingIcon = { Icon(Icons.Default.AutoFixHigh, null, tint = JungleGreen) },
                                        onClick = { showMenu = false; showRenameDialog = f }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = Color.Red) },
                                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color.Red) },
                                        onClick = { showMenu = false; vm.deleteFolder(f) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        SongListView(
            vm,
            vm.selectedFolder.value?.songs.orEmpty(),
            vm.selectedFolder.value?.name ?: "Folder"
        ) { vm.currentFolderView.value = "LIST" }
    }

    if (showPlaylistDialog != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = null },
            containerColor = AppDesign.secondaryColor,
            title = { Text("Manage Folder in Playlists", color = Color.White) },
            text = {
                Column {
                    if (vm.playlists.isEmpty()) Text("No playlists created", color = Color.Gray)
                    vm.playlists.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                p.name,
                                color = Color.White,
                                modifier = Modifier.weight(1f).padding(8.dp)
                            )
                            IconButton(onClick = {
                                vm.addFolderToPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) {
                                Icon(Icons.Default.Add, "Add all", tint = JungleGreen)
                            }
                            IconButton(onClick = {
                                vm.removeFolderFromPlaylist(showPlaylistDialog!!, p)
                                showPlaylistDialog = null
                            }) {
                                Icon(Icons.Default.RemoveCircleOutline, "Remove all", tint = Color.Red)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistDialog = null }) { Text("Close", color = JungleGreen) }
            }
        )
    }
    if (showCreate) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = AppDesign.secondaryColor,
            title = { Text("New Folder", color = Color.White) },
            text = {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createNewFolder(name); showCreate = false
                }) { Text("Create", color = JungleGreen) }
            })
    }

    if (showRenameDialog != null) {
        var newName by remember { mutableStateOf(showRenameDialog!!.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            containerColor = AppDesign.secondaryColor,
            title = { Text("Rename Folder", color = Color.White) },
            text = {
                TextField(
                    value = newName,
                    onValueChange = { name -> newName = name },
                    label = { Text("New Name") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.renameFolder(showRenameDialog!!, newName)
                    showRenameDialog = null
                }) { Text("Rename", color = JungleGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = null }) { Text("Cancel", color = Color.Gray) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongListView(
    vm: MusicViewModel,
    songs: List<Song>,
    title: String,
    isPlaylist: Boolean = false,
    hasSort: Boolean = false,
    onEdit: ((Song) -> Unit)? = null,
    onBack: () -> Unit
) {
    val bgColor = if (vm.darkMode.value) AppDesign.libraryBackgroundColor else Color.White
    val textColor = if (vm.darkMode.value) Color.White else Color.Black
    var showPlaylistDialog by remember { mutableStateOf<Song?>(null) }
    val isFolder = vm.folders.any { it.name == title }
    var searchQuery by remember { mutableStateOf("") }

    val filteredSongs = if (searchQuery.isEmpty()) songs 
                        else songs.filter { it.title.fuzzyMatches(searchQuery) || it.artist.fuzzyMatches(searchQuery) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Header(title, vm, onBack)
            Spacer(Modifier.weight(1f))
            if (songs.isNotEmpty()) {
                IconButton(onClick = {
                    vm.setShuffle(false)
                    val target = filteredSongs.firstOrNull() ?: songs.first()
                    vm.playSong(target, filteredSongs.ifEmpty { songs }, sourceName = title, folderName = if (isFolder) title else null)
                }) { Icon(Icons.Default.PlayArrow, null, tint = JungleGreen) }

                IconButton(onClick = {
                    vm.setShuffle(true)
                    vm.playSong(filteredSongs.randomOrNull() ?: songs.random(), filteredSongs.ifEmpty { songs }, sourceName = title, folderName = if (isFolder) title else null)
                }) { Icon(Icons.Default.Shuffle, null, tint = JungleGreen) }
            }
            if (hasSort) {
                IconButton(onClick = {
                    vm.isSortDialogVisible.value = true
                }) { Icon(Icons.AutoMirrored.Filled.Sort, null, tint = JungleGreen) }
            }
        }

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search in $title...", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF1E1E1E),
                unfocusedContainerColor = Color(0xFF1E1E1E),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
            shape = RoundedCornerShape(12.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(filteredSongs) { s ->
                val isCur = s.id == vm.currentSong.value?.id
                var showMenu by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth().combinedClickable(
                        onClick = { 
                            if (vm.currentSong.value?.id == s.id) {
                                vm.isNowPlayingFull.value = true
                            } else {
                                vm.playSong(s, filteredSongs, sourceName = title, folderName = if (isFolder) title else null)
                            }
                        },
                        onLongClick = { onEdit?.invoke(s) }).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularImage(
                        uri = s.customArt,
                        fallbackIcon = if (s.isVideo) Icons.Default.PlayCircle else Icons.Default.MusicNote,
                        size = 40,
                        songUriForFallback = s.uri
                    )
                    Spacer(Modifier.width(12.dp)); Column(modifier = Modifier.weight(1f)) {
                    Text(
                        s.title,
                        color = if (isCur) JungleGreen else textColor,
                        fontSize = 16.sp,
                        maxLines = 1
                    ); Text(s.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
                }
                    
                    IconButton(onClick = { vm.toggleFavorite(s) }) {
                        Icon(
                            if (vm.isSongFavorite(s)) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            null,
                            tint = if (vm.isSongFavorite(s)) JungleGreen else Color.Gray
                        )
                    }

                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, null, tint = Color.Gray)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = Color(0xFF1E1E1E)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Share", color = Color.White) },
                                leadingIcon = { Icon(Icons.Default.Share, null, tint = JungleGreen) },
                                onClick = { 
                                    showMenu = false
                                    vm.songToShare.value = s
                                    vm.isShareDialogVisible.value = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isPlaylist) "Remove from Playlist" else "Add to Playlist", color = Color.White) },
                                leadingIcon = { Icon(if (isPlaylist) Icons.Default.RemoveCircleOutline else Icons.Default.PlaylistAdd, null, tint = JungleGreen) },
                                onClick = { 
                                        showMenu = false
                                        if (isPlaylist) {
                                            vm.removeSongFromPlaylist(s, vm.selectedPlaylist.value!!)
                                        } else {
                                            showPlaylistDialog = s
                                        }
                                    }
                            )
                            if (isPlaylist) {
                                DropdownMenuItem(
                                    text = { Text("Remove all from folder", color = Color.White) },
                                    leadingIcon = { Icon(Icons.Default.Folder, null, tint = JungleGreen) },
                                    onClick = {
                                        showMenu = false
                                        val folder = vm.folders.find { f -> f.songs.any { it.id == s.id } }
                                        if (folder != null) {
                                            vm.removeFolderFromPlaylist(folder, vm.selectedPlaylist.value!!)
                                        }
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete", color = Color.Red) },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color.Red) },
                                onClick = { showMenu = false; vm.deleteSong(s) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlaylistDialog != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = null },
            containerColor = AppDesign.secondaryColor,
            title = { Text("Add to Playlist", color = Color.White) },
            text = {
                Column {
                    if (vm.playlists.isEmpty()) Text("No playlists created", color = Color.Gray)
                    vm.playlists.forEach { p ->
                        Text(
                            p.name,
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth().clickable {
                                vm.addSongToPlaylist(
                                    showPlaylistDialog!!,
                                    p
                                ); showPlaylistDialog = null
                            }.padding(16.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showPlaylistDialog = null
                }) { Text("Cancel", color = JungleGreen) }
            }
        )
    }
}

@Composable
fun Header(title: String, vm: MusicViewModel, onBack: () -> Unit) {
    val textColor = if (vm.darkMode.value) Color.White else Color.Black
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(8.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                null,
                tint = textColor
            )
        }; Text(
            title,
            color = JungleGreen,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
