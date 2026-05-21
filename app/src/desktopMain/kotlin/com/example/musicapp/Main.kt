package com.example.musicapp

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    val vm = MusicViewModel()
    Window(onCloseRequest = ::exitApplication, title = "Music++") {
        App(vm)
    }
}
