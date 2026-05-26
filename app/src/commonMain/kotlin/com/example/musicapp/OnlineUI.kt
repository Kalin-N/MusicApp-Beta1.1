package com.example.musicapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OnlineSearchView(vm: MusicViewModel) {
    var searchQuery by remember { mutableStateOf("") }
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header(Res.online_music, vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
        
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search songs online (No Ads)...", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = if (isDark) AppDesign.secondaryColor else Color(0xFFE0E0E0),
                unfocusedContainerColor = if (isDark) AppDesign.secondaryColor else Color(0xFFE0E0E0),
                focusedTextColor = textColor,
                unfocusedTextColor = textColor
            ),
            leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
            trailingIcon = {
                if (vm.isOnlineSearching.value) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = JungleGreen, strokeWidth = 2.dp)
                } else {
                    Icon(
                        Icons.Default.Language, 
                        null, 
                        tint = JungleGreen,
                        modifier = Modifier.clickable { 
                            if (searchQuery.isNotBlank()) vm.searchOnline(searchQuery) 
                        }
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (searchQuery.isNotBlank()) vm.searchOnline(searchQuery)
            }),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        if (vm.onlineSongs.isEmpty() && !vm.isOnlineSearching.value) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Find any song in the world", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(vm.onlineSongs) { song ->
                    val isCur = song.id == vm.currentSong.value?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { 
                                vm.playSong(song, vm.onlineSongs, sourceName = "Online Results")
                                vm.isNowPlayingFull.value = true // Отваряме екрана веднага
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformCircularImage(
                            uri = song.customArt,
                            fallbackIcon = Icons.Default.MusicNote,
                            size = 48,
                            songUriForFallback = null
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                song.title,
                                color = if (isCur) JungleGreen else textColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(song.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
                        }
                        if (isCur) {
                            Icon(Icons.Default.PlayCircle, null, tint = JungleGreen)
                        }
                    }
                }
            }
        }
    }
}
