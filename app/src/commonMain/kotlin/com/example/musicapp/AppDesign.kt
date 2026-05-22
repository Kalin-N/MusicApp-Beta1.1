package com.example.musicapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.LibraryMusic

/**
 * КЛАС ЗА ДИЗАЙН
 * Тук можеш да променяш цветовете, иконите и фоновете на цялото приложение от едно място.
 */
object AppDesign {
    // ОСНОВНИ ЦВЕТОВЕ
    var primaryColor by mutableStateOf(Color(0xFF406A3A)) // Flat Dark Green
    var secondaryColor by mutableStateOf(Color(0xFF1B2E1A)) // Lighter Hunter Green for surfaces
    var accentColor by mutableStateOf(Color(0xFFA28D33)) // Luxor Gold (replacing pink highlights)
    
    // ФОНОВЕ (Library, Folders, Settings)
    var backgroundColor by mutableStateOf(Color(0xFF132212)) // Hunter Green (Xona)
    var libraryBackgroundColor by mutableStateOf(Color(0xFF132212))
    var foldersBackgroundColor by mutableStateOf(Color(0xFF132212))
    var settingsBackgroundColor by mutableStateOf(Color(0xFF132212))
    
    // ЛОГО И ИКОНИ
    var mainLogoIcon by mutableStateOf(Icons.Default.LibraryMusic)
    var iconColor by mutableStateOf(Color(0xFFB1A658)) // Husk color for Library icons
    var folderIconColor by mutableStateOf(Color(0xFFB1A658)) // Husk color for folders
    
    // ТЕКСТ
    var textColorPrimary by mutableStateOf(Color.White)
    var textColorSecondary by mutableStateOf(Color.Gray)

    /**
     * Превключва темата обратно към Default
     */
    fun applyMidnightTheme() {
        primaryColor = Color(0xFF406A3A) // Flat Dark Green
        accentColor = Color(0xFFA28D33) // Luxor Gold
        backgroundColor = Color(0xFF132212) // Hunter Green
        libraryBackgroundColor = Color(0xFF132212)
        foldersBackgroundColor = Color(0xFF132212)
        settingsBackgroundColor = Color(0xFF132212)
        secondaryColor = Color(0xFF1B2E1A)
        iconColor = Color(0xFFB1A658)
        folderIconColor = Color(0xFFB1A658)
        textColorPrimary = Color.White
    }

    fun getSurfaceColor(isDark: Boolean): Color {
        return if (isDark) secondaryColor else Color(0xFFF5F5F5)
    }

    fun getBackgroundColor(isDark: Boolean): Color {
        return if (isDark) backgroundColor else Color.White
    }

    fun getTextColor(isDark: Boolean): Color {
        return if (isDark) textColorPrimary else Color.Black
    }
}
