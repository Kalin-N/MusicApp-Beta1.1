package com.example.musicapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.StreamInfoItem

object YouTubeExtractor {
    private var isInitialized = false

    fun init(context: Any? = null) {
        if (!isInitialized) {
            try {
                NewPipe.init(YouTubeDownloader())
                isInitialized = true
            } catch (e: Exception) {
                e.printStackTrace()
                // Do not set isInitialized to true, so it can retry or fail gracefully
            }
        }
    }

    suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        try {
            val service = ServiceList.YouTube
            val searchInfo = SearchInfo.getInfo(service, service.searchQHFactory.fromQuery(query))
            searchInfo.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { item ->
                    Song(
                        id = item.url.hashCode().toLong(),
                        title = item.name ?: "Unknown",
                        artist = item.uploaderName ?: "Unknown",
                        album = "YouTube",
                        genre = "Online",
                        duration = item.duration * 1000L,
                        path = "",
                        uri = item.url,
                        isVideo = false,
                        dateAdded = System.currentTimeMillis(),
                        customArt = item.thumbnails.firstOrNull()?.url,
                        isOnline = true
                    )
                }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun extractStreamUrl(youtubeUrl: String): String? = withContext(Dispatchers.IO) {
        try {
            val service = ServiceList.YouTube
            val streamInfo = StreamInfo.getInfo(service, youtubeUrl)
            // Get the best audio stream
            streamInfo.audioStreams
                .filter { it.format?.name?.lowercase()?.contains("m4a") == true || it.format?.name?.lowercase()?.contains("webm") == true }
                .maxByOrNull { it.bitrate }?.content
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun getRelatedSongs(youtubeUrl: String): List<Song> = withContext(Dispatchers.IO) {
        try {
            val service = ServiceList.YouTube
            val streamInfo = StreamInfo.getInfo(service, youtubeUrl)
            streamInfo.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { item ->
                    Song(
                        id = item.url.hashCode().toLong(),
                        title = item.name ?: "Unknown",
                        artist = item.uploaderName ?: "Unknown",
                        album = "YouTube",
                        genre = "Online",
                        duration = item.duration * 1000L,
                        path = "",
                        uri = item.url,
                        isVideo = false,
                        dateAdded = System.currentTimeMillis(),
                        customArt = item.thumbnails.firstOrNull()?.url,
                        isOnline = true
                    )
                }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}

class YouTubeDownloader : org.schabi.newpipe.extractor.downloader.Downloader() {
    private val client = okhttp3.OkHttpClient.Builder().build()
    private val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36"

    override fun execute(request: org.schabi.newpipe.extractor.downloader.Request): org.schabi.newpipe.extractor.downloader.Response {
        val builder = okhttp3.Request.Builder()
            .url(request.url())
            .method(request.httpMethod(), null)
            .addHeader("User-Agent", USER_AGENT)

        request.headers().forEach { (key, values) ->
            values.forEach { value -> builder.addHeader(key, value) }
        }

        val response = client.newCall(builder.build()).execute()
        val body = response.body?.string() ?: ""
        return org.schabi.newpipe.extractor.downloader.Response(response.code, response.message, response.headers.toMultimap(), body, response.request.url.toString())
    }
}
