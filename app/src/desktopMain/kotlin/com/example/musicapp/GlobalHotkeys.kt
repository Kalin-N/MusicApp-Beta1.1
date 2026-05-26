package com.example.musicapp

import com.sun.jna.Pointer
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.*
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.platform.win32.WinUser.MSG
import kotlinx.coroutines.*

@OptIn(DelicateCoroutinesApi::class, ExperimentalCoroutinesApi::class)
object GlobalHotkeys {
    private const val MOD_NONE = 0x0000
    private const val PM_REMOVE = 0x0001
    private const val WM_HOTKEY = 0x0312

    private const val VK_MEDIA_NEXT_TRACK = 0xB0
    private const val VK_MEDIA_PREV_TRACK = 0xB1
    private const val VK_MEDIA_PLAY_PAUSE = 0xB3

    private const val HOTKEY_ID_NEXT = 1
    private const val HOTKEY_ID_PREV = 2
    private const val HOTKEY_ID_PLAY_PAUSE = 3

    private var isRunning = false
    private val hotkeyContext = newSingleThreadContext("GlobalHotkeysThread")

    fun start(vm: MusicViewModel) {
        if (isRunning) return
        isRunning = true

        CoroutineScope(hotkeyContext).launch {
            try {
                val user32 = User32.INSTANCE

                // Register Hotkeys
                val nextReg = user32.RegisterHotKey(null, HOTKEY_ID_NEXT, MOD_NONE, VK_MEDIA_NEXT_TRACK)
                val prevReg = user32.RegisterHotKey(null, HOTKEY_ID_PREV, MOD_NONE, VK_MEDIA_PREV_TRACK)
                val ppReg = user32.RegisterHotKey(null, HOTKEY_ID_PLAY_PAUSE, MOD_NONE, VK_MEDIA_PLAY_PAUSE)
                
                println("Hotkeys registered: Next=$nextReg, Prev=$prevReg, PlayPause=$ppReg")

                val msg = MSG()
                while (isRunning) {
                    // PeekMessage must be on the same thread as RegisterHotKey
                    while (user32.PeekMessage(msg, null, 0, 0, PM_REMOVE)) {
                        if (msg.message == WM_HOTKEY) {
                            when (msg.wParam.toInt()) {
                                HOTKEY_ID_NEXT -> vm.nextSong()
                                HOTKEY_ID_PREV -> vm.previousSong()
                                HOTKEY_ID_PLAY_PAUSE -> vm.togglePlayPause()
                            }
                        }
                        user32.TranslateMessage(msg)
                        user32.DispatchMessage(msg)
                    }
                    delay(50) // Use delay instead of Thread.sleep, but we stay on this thread because it's a single thread context
                }

                user32.UnregisterHotKey(null, HOTKEY_ID_NEXT)
                user32.UnregisterHotKey(null, HOTKEY_ID_PREV)
                user32.UnregisterHotKey(null, HOTKEY_ID_PLAY_PAUSE)
                println("Hotkeys unregistered")
            } catch (e: Exception) {
                println("GlobalHotkeys error: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    fun stop() {
        isRunning = false
    }
}
