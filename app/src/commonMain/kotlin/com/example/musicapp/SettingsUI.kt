package com.example.musicapp

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
fun SettingsMenuView(vm: MusicViewModel, onNavigate: (String) -> Unit) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header(Res.settings, vm) {}
        
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
            item {
                SectionHeader("General", isDark)
                SettingsItem("Scan for Music", "Find new songs on your device", Icons.Default.Refresh, isDark) {
                    vm.scanForMusic()
                }
                SettingsItem("Sleep Timer", "Automatically stop playback", Icons.Default.AccessTime, isDark) {
                    vm.isSleepTimerDialogVisible.value = true
                }
                SettingsItem("Language", vm.currentLanguage.value, Icons.Default.Language, isDark) {
                    vm.isLanguageDialogVisible.value = true
                }
                
                SectionHeader("Appearance", isDark)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DarkMode, null, tint = JungleGreen, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(16.dp))
                        Text("Dark Mode", color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Switch(
                        checked = vm.darkMode.value,
                        onCheckedChange = { vm.setDarkMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen)
                    )
                }
                SettingsItem("Theme Colors", "Customize app colors", Icons.Default.Palette, isDark) {
                    onNavigate("SETTINGS")
                }

                SectionHeader("Library & Filters", isDark)
                FilterSwitch("Auto Scan on Startup", vm.autoScan.value, isDark) { vm.saveAutoScan(it) }
                FilterSwitch("Filter Short Tracks (<30s)", vm.filterShortTracks.value, isDark) { vm.saveFilterShortTracks(it) }
                FilterSwitch("Filter Files with No Metadata", vm.filterNoMetadata.value, isDark) { vm.saveFilterNoMetadata(it) }
                
                SettingsItem("Category Order", "Drag to reorder library tabs", Icons.Default.Reorder, isDark) {
                    // This could open a dialog or a new view, for now it's managed in LibraryView via long press
                    // but we can add a dedicated reorder item here if needed.
                }

                SectionHeader("Account", isDark)
                if (vm.currentUserEmail.value != null) {
                    SettingsItem("Logout", "Logged in as ${vm.currentUserName.value}", Icons.Default.Logout, isDark) {
                        vm.logout()
                    }
                } else {
                    SettingsItem("Login / Register", "Sync your favorites and playlists", Icons.Default.Login, isDark) {
                        vm.isLoginVisible.value = true
                    }
                }

                SectionHeader("Support", isDark)
                SettingsItem("Identify Music", "What song is this?", Icons.Default.Mic, isDark) {
                    // identifyMusic needs a context, which we handle in platform specific way
                    // On Android we pass the activity context
                }
                SettingsItem("About", "Version 1.4, Developer Info", Icons.Default.Info, isDark) {
                    onNavigate("ABOUT")
                }
                
                Spacer(Modifier.height(32.dp))
            }
        }
    }

    if (vm.isLanguageDialogVisible.value) {
        LanguageDialog(vm)
    }
}

@Composable
fun SectionHeader(title: String, isDark: Boolean) {
    Text(
        text = title.uppercase(),
        color = JungleGreen,
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingsItem(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, isDark: Boolean, onClick: () -> Unit) {
    val textColor = AppDesign.getTextColor(isDark)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = JungleGreen, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun FilterSwitch(title: String, checked: Boolean, isDark: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val textColor = AppDesign.getTextColor(isDark)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = textColor, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen)
        )
    }
}

@Composable
fun LanguageDialog(vm: MusicViewModel) {
    val languages = listOf("English", "Български", "Русский", "Deutsch", "日本語")
    AlertDialog(
        onDismissRequest = { vm.isLanguageDialogVisible.value = false },
        containerColor = AppDesign.getSurfaceColor(vm.darkMode.value),
        title = { Text("Select Language", color = AppDesign.getTextColor(vm.darkMode.value)) },
        text = {
            Column {
                languages.forEach { lang ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.setLanguage(lang)
                            vm.isLanguageDialogVisible.value = false
                        }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vm.currentLanguage.value == lang,
                            onClick = {
                                vm.setLanguage(lang)
                                vm.isLanguageDialogVisible.value = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = JungleGreen)
                        )
                        Text(lang, color = AppDesign.getTextColor(vm.darkMode.value), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.isLanguageDialogVisible.value = false }) {
                Text("Cancel", color = JungleGreen)
            }
        }
    )
}

@Composable
fun SettingsView(vm: MusicViewModel, onBack: () -> Unit) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Appearance", vm, onBack)
        
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Customize the look of Music++", color = Color.Gray, fontSize = 14.sp)
            Spacer(Modifier.height(24.dp))
            
            // Color pickers could go here
            ColorOption("Primary Color", AppDesign.primaryColor) { /* Open picker */ }
            ColorOption("Accent Color", AppDesign.accentColor) { /* Open picker */ }
            
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = { AppDesign.applyMidnightTheme() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AppDesign.secondaryColor)
            ) {
                Text("Reset to Default Theme", color = Color.White)
            }
        }
    }
}

@Composable
fun ColorOption(title: String, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.Gray)
        Box(modifier = Modifier.size(32.dp).background(color, RoundedCornerShape(8.dp)))
    }
}

@Composable
fun LoginOverlay(vm: MusicViewModel) {
    // This is handled via vm.isLoginVisible in App.kt or similar
}
