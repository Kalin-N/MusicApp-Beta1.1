package com.example.musicapp

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class MusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.music_widget)
            
            // Setup Intents for Buttons
            views.setOnClickPendingIntent(R.id.widget_prev, getPendingIntent(context, "ACTION_PREVIOUS"))
            views.setOnClickPendingIntent(R.id.widget_play_pause, getPendingIntent(context, "ACTION_PLAY_PAUSE"))
            views.setOnClickPendingIntent(R.id.widget_next, getPendingIntent(context, "ACTION_NEXT"))
            
            // Open App on Click
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_album_art, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_title, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun getPendingIntent(context: Context, action: String): PendingIntent {
            val intent = Intent(context, MusicService::class.java).apply { this.action = action }
            return PendingIntent.getService(context, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE)
        }

        fun updateAllWidgets(context: Context, song: Song?, isPlaying: Boolean) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, MusicWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            
            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.music_widget)
                if (song != null) {
                    views.setTextViewText(R.id.widget_title, song.title)
                    views.setTextViewText(R.id.widget_artist, song.artist)
                    views.setImageViewResource(R.id.widget_play_pause, 
                        if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
                    
                    // Try to load art
                    try {
                        val retriever = android.media.MediaMetadataRetriever()
                        retriever.setDataSource(context, android.net.Uri.parse(song.uri))
                        val art = retriever.embeddedPicture
                        if (art != null) {
                            val bitmap = android.graphics.BitmapFactory.decodeByteArray(art, 0, art.size)
                            views.setImageViewBitmap(R.id.widget_album_art, bitmap)
                        } else {
                            views.setImageViewResource(R.id.widget_album_art, android.R.drawable.ic_media_play)
                        }
                        retriever.release()
                    } catch (e: Exception) {
                        views.setImageViewResource(R.id.widget_album_art, android.R.drawable.ic_media_play)
                    }
                } else {
                    views.setTextViewText(R.id.widget_title, "Music++ VERY SIGMA")
                    views.setTextViewText(R.id.widget_artist, "No song playing")
                    views.setImageViewResource(R.id.widget_album_art, android.R.drawable.ic_media_play)
                    views.setImageViewResource(R.id.widget_play_pause, android.R.drawable.ic_media_play)
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}