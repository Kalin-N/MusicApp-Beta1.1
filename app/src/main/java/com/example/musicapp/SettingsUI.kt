  package com.example.musicapp

import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun LoginOverlay(vm: MusicViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }

    val textFieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = JungleGreen,
        focusedLabelColor = JungleGreen,
        unfocusedLabelColor = Color.Gray,
        focusedIndicatorColor = JungleGreen,
        unfocusedIndicatorColor = Color.Gray
    )

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.9f))
            .padding(32.dp), contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.AccountCircle,
                    null,
                    tint = JungleGreen,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    if (isRegister) "Create Account" else "Welcome to Music++ VERY SIGMA",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isRegister) "Fill details to register" else "Login to your account",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(24.dp))

                TextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                TextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val icon =
                            if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(icon, null, tint = JungleGreen)
                        }
                    },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isRegister) {
                    Spacer(Modifier.height(12.dp))
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = {
                        if (isRegister) vm.register(
                            email,
                            password,
                            name
                        ) else vm.login(email, password)
                    },
                    enabled = email.isNotBlank() && password.isNotBlank() && (!isRegister || name.isNotBlank()),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
                ) {
                    Text(if (isRegister) "Register" else "Login", color = Color.White)
                }

                TextButton(onClick = { isRegister = !isRegister }) {
                    Text(
                        if (isRegister) "Already have an account? Login" else "Don't have an account? Register",
                        color = JungleGreen
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsMenuView(vm: MusicViewModel, onNavigate: (String) -> Unit) {
    val bgColor = if (vm.darkMode.value) AppDesign.settingsBackgroundColor else Color.White

    Column(
        modifier = Modifier.fillMaxSize().background(bgColor).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Settings & Tools",
            color = JungleGreen,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth().clickable { onNavigate("SETTINGS") },
            colors = CardDefaults.cardColors(containerColor = AppDesign.secondaryColor)
        ) {
            Row(
                modifier = Modifier.padding(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Settings, null, tint = JungleGreen, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(16.dp))
                Text("App Settings", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth().clickable { onNavigate("WIDGETS") },
            colors = CardDefaults.cardColors(containerColor = AppDesign.secondaryColor)
        ) {
            Row(
                modifier = Modifier.padding(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Widgets, null, tint = JungleGreen, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(16.dp))
                Text("Widget Preview", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SettingsView(vm: MusicViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current;
    val infinite = rememberInfiniteTransition(label = "shazam")
    val scale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (vm.isRecognizing.value) 1.2f else 1f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "s"
    )

    Column(
        modifier = Modifier.fillMaxSize()
            .background(if (vm.darkMode.value) AppDesign.settingsBackgroundColor else Color.White)
    ) {
        Header("Settings", vm, onBack)
        Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
            Text(stringResource(R.string.user_account), color = JungleGreen, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Logged in as",
                        color = Color.Gray,
                        fontSize = 12.sp
                    ); Text(
                    vm.currentUserName.value ?: "User",
                    color = if (vm.darkMode.value) Color.White else Color.Black,
                    fontWeight = FontWeight.Bold
                )
                }
                TextButton(onClick = { vm.logout() }) { Text(stringResource(R.string.switch_user), color = Color.Red) }
            }
            HorizontalDivider(
                color = Color.DarkGray,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Text(stringResource(R.string.general), color = JungleGreen, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    .clickable { vm.isLanguageDialogVisible.value = true },
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.language),
                    color = if (vm.darkMode.value) Color.White else Color.Black
                ); Text(vm.currentLanguage.value, color = JungleGreen)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.dark_mode),
                    color = if (vm.darkMode.value) Color.White else Color.Black
                ); Switch(
                checked = vm.darkMode.value,
                onCheckedChange = { vm.setDarkMode(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen)
            )
            }

            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Sleep Timer",
                        color = if (vm.darkMode.value) Color.White else Color.Black
                    ); Text(
                    if (vm.isSleepTimerActive.value) vm.sleepTimerRemaining.value else "${vm.sleepTimerValue.floatValue.toInt()} min",
                    color = JungleGreen
                )
                }
                Slider(
                    value = vm.sleepTimerValue.floatValue,
                    onValueChange = { vm.sleepTimerValue.floatValue = it },
                    valueRange = 0f..120f,
                    steps = 23, // 120 / 5 = 24 segments, so 23 dots in between
                    colors = SliderDefaults.colors(
                        thumbColor = JungleGreen,
                        activeTrackColor = JungleGreen
                    )
                )
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (vm.isSleepTimerActive.value) TextButton(onClick = { vm.cancelSleepTimer() }) {
                        Text(
                            "Cancel",
                            color = Color.Red
                        )
                    }
                    else TextButton(
                        onClick = { vm.startSleepTimer() },
                        enabled = vm.sleepTimerValue.floatValue > 0
                    ) { Text("Start", color = JungleGreen) }
                }
            }

            HorizontalDivider(
                color = Color.DarkGray,
                modifier = Modifier.padding(vertical = 8.dp)
            ); Text("Integrations", color = JungleGreen, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.padding(vertical = 16.dp).clickable {
                vm.identifyMusic(ctx)
            }, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(50.dp).scale(scale).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(JungleGreen, Color.Blue))),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Mic, null, tint = Color.White) }
                Spacer(Modifier.width(16.dp)); Column {
                Text(
                    "Song Identification (Shazam Style)",
                    color = if (vm.darkMode.value) Color.White else Color.Black,
                    fontWeight = FontWeight.Bold
                ); Text(
                if (vm.isRecognizing.value) "Listening..." else "Tap to identify music around you",
                color = Color.Gray,
                fontSize = 12.sp
            )
            }
            }
            Button(
                onClick = { openLink(ctx, "spotify:home", "https://open.spotify.com") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Icon(Icons.Default.Link, null, tint = JungleGreen); Text(
                " Open Spotify",
                color = if (vm.darkMode.value) Color.White else Color.Black
            )
            }
            Button(
                onClick = {
                    openLink(
                        ctx,
                        "https://www.youtube.com",
                        "https://www.youtube.com"
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Icon(Icons.Default.PlayCircle, null, tint = JungleGreen); Text(
                " Open YouTube",
                color = if (vm.darkMode.value) Color.White else Color.Black
            )
            }

            HorizontalDivider(
                color = Color.DarkGray,
                modifier = Modifier.padding(vertical = 8.dp)
            ); Text("Audio & Library", color = JungleGreen, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Auto-Scan for Music",
                    color = if (vm.darkMode.value) Color.White else Color.Black
                ); Switch(
                checked = vm.autoScan.value,
                onCheckedChange = {
                    vm.autoScan.value = it
                    vm.saveAutoScan(it)
                    if (it) vm.scanForMusic()
                }, colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen))
            }

            var showFilterConfirm by remember { mutableStateOf<String?>(null) }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Filter tracks < 30s",
                    color = if (vm.darkMode.value) Color.White else Color.Black
                ); Switch(
                checked = vm.filterShortTracks.value,
                onCheckedChange = {
                    if (it) showFilterConfirm = "SHORT"
                    else { vm.saveFilterShortTracks(false); vm.scanForMusic() }
                }, colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Filter unknown metadata",
                    color = if (vm.darkMode.value) Color.White else Color.Black
                ); Switch(
                checked = vm.filterNoMetadata.value,
                onCheckedChange = {
                    if (it) showFilterConfirm = "METADATA"
                    else { vm.saveFilterNoMetadata(false); vm.scanForMusic() }
                }, colors = SwitchDefaults.colors(checkedThumbColor = JungleGreen))
            }

            if (showFilterConfirm != null) {
                AlertDialog(
                    onDismissRequest = { showFilterConfirm = null },
                    containerColor = AppDesign.secondaryColor,
                    title = { Text("Clean Library", color = Color.White) },
                    text = {
                        Text(
                            if (showFilterConfirm == "SHORT")
                                "Do you want to hide all tracks shorter than 30 seconds? This is useful to remove ringtones and voice notes."
                            else
                                "Do you want to hide all tracks that have 'Unknown' artist or title?",
                            color = Color.Gray
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            if (showFilterConfirm == "SHORT") vm.saveFilterShortTracks(true)
                            else vm.saveFilterNoMetadata(true)
                            vm.scanForMusic()
                            showFilterConfirm = null
                        }) { Text("Yes, Filter", color = JungleGreen) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showFilterConfirm = null }) { Text("Cancel", color = Color.Gray) }
                    }
                )
            }

            Button(
                onClick = { vm.isEqDialogVisible.value = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E1E))
            ) { Text("Equalizer & Effects", color = JungleGreen) }
            Button(
                onClick = {
                    vm.scanForMusic(); Toast.makeText(
                    ctx,
                    "Scanning...",
                    Toast.LENGTH_SHORT
                ).show()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E1E))
            ) { Text("Scan for Music", color = JungleGreen) }
            Button(
                onClick = {
                    vm.favoriteSongs.clear(); Toast.makeText(
                    ctx,
                    "Cleared",
                    Toast.LENGTH_SHORT
                ).show()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E1E))
            ) { Text("Clear Favorites", color = Color.White) }

            HorizontalDivider(
                color = Color.DarkGray,
                modifier = Modifier.padding(vertical = 8.dp)
            ); Text("About", color = JungleGreen, fontWeight = FontWeight.Bold)
            Text("Music++ VERY SIGMA v1.1-beta", color = Color.White)
            Text("Created by Sigma Developer", color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun WidgetsPreview(onBack: () -> Unit) {
    val vm: MusicViewModel = viewModel()
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Header("Widget Preview", vm, onBack)
        
        Text("Classic Sigma Player (4x1)", color = JungleGreen, modifier = Modifier.padding(top = 16.dp))
        Card(
            modifier = Modifier.fillMaxWidth().height(100.dp).padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = AppDesign.secondaryColor)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(60.dp).background(Color.DarkGray, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.MusicNote, null, tint = JungleGreen)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sigma Song", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Sigma Artist", color = Color.Gray, fontSize = 12.sp)
                }
                Icon(Icons.Default.SkipPrevious, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.PlayArrow, null, tint = JungleGreen, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.SkipNext, null, tint = Color.White)
            }
        }

        Text("Mini Sigma Button (1x1)", color = JungleGreen, modifier = Modifier.padding(top = 16.dp))
        Card(
            modifier = Modifier.size(80.dp).padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
            shape = CircleShape
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, null, tint = JungleGreen, modifier = Modifier.size(40.dp))
            }
        }

        Text("Detailed Sigma List (4x2)", color = JungleGreen, modifier = Modifier.padding(top = 16.dp))
        Card(
            modifier = Modifier.fillMaxWidth().height(160.dp).padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = AppDesign.secondaryColor)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, null, tint = JungleGreen, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Current: Sigma Track", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Up Next: Phonk Night", color = Color.Gray, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Icon(Icons.Default.Shuffle, null, tint = Color.Gray)
                    Icon(Icons.Default.SkipPrevious, null, tint = Color.White)
                    Icon(Icons.Default.Pause, null, tint = JungleGreen)
                    Icon(Icons.Default.SkipNext, null, tint = Color.White)
                    Icon(Icons.Default.Repeat, null, tint = Color.Gray)
                }
            }
        }

        Text(
            "Long-press your home screen to add these widgets!",
            color = Color.Gray,
            modifier = Modifier.padding(top = 24.dp),
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}
