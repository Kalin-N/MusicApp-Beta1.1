package com.example.musicapp

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Опростен интерфейс за търсене на музика онлайн.
 * Тъй като не искаме реклами, ще използваме API, което извлича само аудио.
 */
interface OnlineMusicService {
    @GET("search")
    suspend fun searchOnline(
        @Query("q") query: String,
        @Query("type") type: String = "video"
    ): List<InvidiousResult>
}

data class InvidiousResult(
    val title: String?,
    val videoId: String?,
    val author: String?,
    val lengthSeconds: Long?,
    val videoThumbnails: List<InvidiousThumb>?
)

data class InvidiousThumb(
    val url: String?,
    val quality: String?
)
