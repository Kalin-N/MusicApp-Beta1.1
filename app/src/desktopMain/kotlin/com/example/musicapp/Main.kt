package com.example.musicapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.*
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.*
import java.io.File
import java.io.RandomAccessFile
import java.nio.channels.FileLock
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.initialize
import dev.gitlive.firebase.FirebaseOptions
import com.russhwolf.settings.Settings

fun main() {
    System.setProperty("kotlinx.coroutines.fast.service.loader", "false")

    // ЗАЩИТА ПРОТИВ МНОГО ИКОНИ (Single Instance Lock)
    val lock = try {
        val lockFile = File(System.getProperty("java.io.tmpdir"), "musicplusplus.lock")
        val raf = RandomAccessFile(lockFile, "rw")
        raf.channel.tryLock()
    } catch (e: Exception) {
        println("Lock file error: ${e.message}")
        null
    }

    if (lock == null) {
        println("Приложението вече работи или грешка при заключване. Излизане...")
        return
    }

    println("Starting application...")

    try {
        Firebase.initialize(
            options = FirebaseOptions(
                apiKey = "AIzaSyCZil5fTKhUqgX93j9kPrxQX1suuREMqms",
                authDomain = "musicplusplus-61816.firebaseapp.com",
                projectId = "musicplusplus-61816",
                storageBucket = "musicplusplus-61816.firebasestorage.app",
                applicationId = "1:256647801734:web:6dca9223978f2b1b83da07"
            )
        )
    } catch (e: Exception) {
        println("Firebase initialization error: ${e.message}")
    }

    application {
        val vm = remember { MusicViewModel() }
        
        // Start Global Hotkeys for SteelSeries/Razer/Headsets
        LaunchedEffect(Unit) {
            GlobalHotkeys.start(vm)
        }

        var isMainVisible by remember { mutableStateOf(true) }
        
        val trayState = rememberTrayState()
        val mainWindowState = rememberWindowState()
        val trayIcon = painterResource("drawable/icon.png")

        // Следим за минимизиране и синхронизираме с адаптивния плеър
        LaunchedEffect(mainWindowState.isMinimized) {
            if (mainWindowState.isMinimized) {
                vm.saveAdaptivePlayerEnabled(true)
            } else {
                vm.saveAdaptivePlayerEnabled(false)
            }
        }
        
        // Позволяваме на бутона в настройките да минимизира прозореца
        LaunchedEffect(vm.isAdaptivePlayerEnabled.value) {
            if (vm.isAdaptivePlayerEnabled.value) {
                mainWindowState.isMinimized = true
            } else if (mainWindowState.isMinimized) {
                mainWindowState.isMinimized = false
            }
        }

        // Tray иконката
        Tray(
            state = trayState,
            icon = trayIcon,
            tooltip = "Music++",
            onAction = { 
                vm.saveAdaptivePlayerEnabled(false)
                isMainVisible = true
                mainWindowState.isMinimized = false
            },
            menu = {
                Item("Show / Hide", onClick = { 
                    if (vm.isAdaptivePlayerEnabled.value) {
                        vm.saveAdaptivePlayerEnabled(false)
                        isMainVisible = true
                        mainWindowState.isMinimized = false
                    } else {
                        isMainVisible = !isMainVisible
                        if (isMainVisible) mainWindowState.isMinimized = false
                    }
                })
                Separator()
                Item(if (vm.isPlaying.value) "Pause" else "Play", onClick = { vm.togglePlayPause() })
                Item("Next", onClick = { vm.nextSong() })
                Item("Previous", onClick = { vm.previousSong() })
                Separator()
                Item("Exit", onClick = { 
                    try {
                        lock.release()
                    } catch (e: Exception) {}
                    exitApplication() 
                })
            }
        )

        // ОСНОВЕН ПРОЗОРЕЦ
        if (isMainVisible) {
            Window(
                onCloseRequest = { 
                    // При затваряне само скриваме, за да работи в Tray
                    isMainVisible = false 
                },
                state = mainWindowState,
                title = "Music++",
                onKeyEvent = { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.Spacebar -> {
                                vm.togglePlayPause()
                                true
                            }
                            Key.DirectionRight -> {
                                vm.seekTo((vm.playerPosition.value + 5000f).coerceAtMost(vm.playerDuration.value))
                                true
                            }
                            Key.DirectionLeft -> {
                                vm.seekTo((vm.playerPosition.value - 5000f).coerceAtLeast(0f))
                                true
                            }
                            Key.DirectionUp -> {
                                vm.setVolume((vm.volume.value + 0.05f).coerceAtMost(1f))
                                true
                            }
                            Key.DirectionDown -> {
                                vm.setVolume((vm.volume.value - 0.05f).coerceAtLeast(0f))
                                true
                            }
                            // МЕДИЙНИ БУТОНИ И КОНТРОЛИ
                            Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> { vm.togglePlayPause(); true }
                            Key.MediaNext -> { vm.nextSong(); true }
                            Key.MediaPrevious -> { vm.previousSong(); true }
                            Key.MediaStop -> { if (vm.isPlaying.value) vm.togglePlayPause(); true }
                            Key.F10 -> { vm.previousSong(); true } 
                            Key.F11 -> { vm.togglePlayPause(); true }
                            Key.F12 -> { vm.nextSong(); true }
                            else -> false
                        }
                    } else false
                }
            ) {
                SideEffect {
                    window.minimumSize = java.awt.Dimension(800, 600)
                }

                LaunchedEffect(window) {
                    val listener = object : DropTargetAdapter() {
                        override fun dragEnter(dtde: DropTargetDragEvent) {
                            if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                            } else {
                                dtde.rejectDrag()
                            }
                        }
                        override fun dragOver(dtde: DropTargetDragEvent) {
                            if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                            } else {
                                dtde.rejectDrag()
                            }
                        }
                        override fun drop(evt: DropTargetDropEvent) {
                            try {
                                if (evt.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                    evt.acceptDrop(DnDConstants.ACTION_COPY)
                                    val droppedFiles = evt.transferable.getTransferData(DataFlavor.javaFileListFlavor) as List<File>
                                    droppedFiles.forEach { file ->
                                        if (file.isDirectory) {
                                            vm.pickFolderAndScanDirectly(file.absolutePath)
                                        } else if (file.isFile && isAudioFile(file)) {
                                            vm.playDroppedFile(file)
                                        }
                                    }
                                    evt.dropComplete(true)
                                } else {
                                    evt.rejectDrop()
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                                evt.dropComplete(false)
                            }
                        }
                    }
                    window.dropTarget = DropTarget(window, DnDConstants.ACTION_COPY, listener, true)
                }
                
                App(vm)
            }
        }

        // MINI PLAYER
        if (vm.isAdaptivePlayerEnabled.value && vm.currentSong.value != null) {
            Window(
                onCloseRequest = { vm.saveAdaptivePlayerEnabled(false) },
                state = rememberWindowState(
                    width = 340.dp, 
                    height = 180.dp, 
                    position = WindowPosition(Alignment.BottomEnd)
                ),
                title = "Music++ Mini",
                undecorated = true,
                alwaysOnTop = true,
                resizable = true,
                transparent = true,
                onKeyEvent = { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.Spacebar, Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> { vm.togglePlayPause(); true }
                            Key.MediaNext, Key.F12 -> { vm.nextSong(); true }
                            Key.MediaPrevious, Key.F10 -> { vm.previousSong(); true }
                            else -> false
                        }
                    } else false
                }
            ) {
                SideEffect {
                    window.minimumSize = java.awt.Dimension(250, 140)
                    window.maximumSize = java.awt.Dimension(1000, 250)
                }
                
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF121212).copy(alpha = 0.95f),
                    modifier = Modifier.fillMaxSize(),
                    shadowElevation = 0.dp
                ) {
                    WindowDraggableArea {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MiniPlayerContent(vm)
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 16.dp, end = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Бутон за връщане към основния плейър (-)
                                IconButton(
                                    onClick = { 
                                        vm.saveAdaptivePlayerEnabled(false)
                                        isMainVisible = true
                                        mainWindowState.isMinimized = false
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Default.Remove, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }

                                // Бутон за затваряне (X)
                                IconButton(
                                    onClick = { vm.saveAdaptivePlayerEnabled(false) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun isAudioFile(file: File): Boolean {
    val exts = listOf("mp3", "wav", "m4a", "ogg", "flac")
    return exts.contains(file.extension.lowercase())
}
