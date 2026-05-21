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
    var primaryColor by mutableStateOf(Color(0xFF228B22)) // Твоето JungleGreen
    var secondaryColor by mutableStateOf(Color(0xFF1E1E1E)) // Сиво за карти и ленти
    var accentColor by mutableStateOf(Color(0xFF228B22)) // Акцент (бутони, слайдери)
    
    // ФОНОВЕ (Library, Folders, Settings)
    var backgroundColor by mutableStateOf(Color(0xFF000000))
    var libraryBackgroundColor by mutableStateOf(Color(0xFF000000))
    var foldersBackgroundColor by mutableStateOf(Color(0xFF000000))
    var settingsBackgroundColor by mutableStateOf(Color(0xFF000000))
    
    // ЛОГО И ИКОНИ
    var mainLogoIcon by mutableStateOf(Icons.Default.LibraryMusic)
    var folderIconColor by mutableStateOf(Color(0xFFFFC107)) // Жълто за папките
    
    // ТЕКСТ
    var textColorPrimary by mutableStateOf(Color.White)
    var textColorSecondary by mutableStateOf(Color.Gray)

    /**
     * Примерна функция за бърза смяна на темата
     */
    fun applyMidnightTheme() {
        primaryColor = Color(0xFF1E88E5) // Синьо
        accentColor = Color(0xFF1E88E5)
        libraryBackgroundColor = Color(0xFF0D1117)
        foldersBackgroundColor = Color(0xFF0D1117)
        settingsBackgroundColor = Color(0xFF0D1117)
    }

    fun getSurfaceColor(isDark: Boolean): Color {
        return if (isDark) secondaryColor else Color(0xFFF5F5F5)
    }

    fun getBackgroundColor(isDark: Boolean): Color {
        return if (isDark) backgroundColor else Color.White
    }

    fun getTextColor(isDark: Boolean): Color {
        return if (isDark) Color.White else Color.Black
    }
}
