package com.example.musicapp

import java.util.UUID

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val duration: Long,
    val path: String,
    val uri: String,
    val isVideo: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis(),
    val customArt: String? = null,
    val isOnline: Boolean = false
)

data class Folder(val name: String, val songs: List<Song>, val originalPath: String = "")
data class Album(val name: String, val artist: String, val songs: List<Song>)
data class Artist(val name: String, val songs: List<Song>, val customArt: String? = null)
data class Genre(val name: String, val songs: List<Song>)
data class Playlist(val id: String = UUID.randomUUID().toString(), val name: String, val songs: List<Song>)
