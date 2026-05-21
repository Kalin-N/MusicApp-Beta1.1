package com.example.musicapp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

val JungleGreen get() = AppDesign.primaryColor

fun formatTime(ms: Long): String {
    return platformFormatTime(ms)
}

fun String.fuzzyMatches(query: String): Boolean {
    if (query.isEmpty()) return true
    val s = this.lowercase()
    val q = query.lowercase()
    if (s.contains(q)) return true
    
    val words = q.split(" ").filter { it.isNotEmpty() }
    return words.all { word -> s.contains(word) }
}
