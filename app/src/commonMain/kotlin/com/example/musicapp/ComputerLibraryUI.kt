package com.example.musicapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
fun ComputerLibraryView(vm: MusicViewModel, onBack: () -> Unit) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    // При влизане, ако сме на телефон, се опитваме да изтеглим списъка от компютъра
    LaunchedEffect(Unit) {
        if (!vm.isDesktop) {
            // Тук бихме извикали vm.fetchComputerSongs()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Computer Library", vm, onBack = onBack)
        
        if (vm.computerSongs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Laptop, null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                    Spacer(Modifier.height(16.dp))
                    Text("No songs found on PC", color = textColor, fontWeight = FontWeight.Bold)
                    Text("Make sure the Sync Server is running on Desktop", color = Color.Gray, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { /* vm.fetchComputerSongs() */ },
                        colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
                    ) {
                        Text("REFRESH")
                    }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(vm.computerSongs) { song ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MusicNote, null, tint = JungleGreen)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(song.title, color = textColor, fontWeight = FontWeight.Bold)
                            Text(song.artist, color = Color.Gray, fontSize = 12.sp)
                        }
                        IconButton(onClick = { vm.downloadSongFromDesktop(song) }) {
                            Icon(Icons.Default.Download, null, tint = JungleGreen)
                        }
                    }
                }
            }
        }
    }
}
