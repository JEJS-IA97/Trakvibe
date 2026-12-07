package com.jejs.trakvibe

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.RemoteViews
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.jejs.trakvibe.playback.MusicService

class PlaybackWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val title = preferences.getString(KEY_TITLE, "TrakVibe") ?: "TrakVibe"
        val artist = preferences.getString(KEY_ARTIST, "Tu música") ?: "Tu música"
        val artwork = preferences.getString(KEY_ARTWORK, null)
        val isPlaying = preferences.getBoolean(KEY_IS_PLAYING, false)
        widgetIds.forEach { id -> manager.updateAppWidget(id, createViews(context, id, title, artist, artwork, isPlaying)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action !in setOf(ACTION_TOGGLE, ACTION_NEXT, ACTION_PREVIOUS)) return

        val pendingResult = goAsync()
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        val controllerFuture = MediaController.Builder(context, token).buildAsync()
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                when (intent.action) {
                    ACTION_TOGGLE -> if (controller.isPlaying) controller.pause() else controller.play()
                    ACTION_NEXT -> controller.seekToNext()
                    ACTION_PREVIOUS -> controller.seekToPrevious()
                }
                controller.release()
            } catch (_: Exception) {
                // The service may not have a resumable queue yet.
            } finally {
                pendingResult.finish()
            }
        }, MoreExecutors.directExecutor())
    }

    companion object {
        private const val PREFERENCES = "playback_widget"
        private const val KEY_TITLE = "title"
        private const val KEY_ARTIST = "artist"
        private const val KEY_ARTWORK = "artwork"
        private const val KEY_IS_PLAYING = "is_playing"
        private const val ACTION_TOGGLE = "com.jejs.trakvibe.widget.TOGGLE"
        private const val ACTION_NEXT = "com.jejs.trakvibe.widget.NEXT"
        private const val ACTION_PREVIOUS = "com.jejs.trakvibe.widget.PREVIOUS"

        fun refresh(context: Context, title: String?, artist: String?, artworkUri: Uri?, isPlaying: Boolean) {
            val appContext = context.applicationContext
            appContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                .putString(KEY_TITLE, title ?: "TrakVibe")
                .putString(KEY_ARTIST, artist ?: "Tu música")
                .putString(KEY_ARTWORK, artworkUri?.toString())
                .putBoolean(KEY_IS_PLAYING, isPlaying)
                .apply()

            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, PlaybackWidgetProvider::class.java))
            ids.forEach { id ->
                manager.updateAppWidget(id, createViews(appContext, id, title ?: "TrakVibe", artist ?: "Tu música", artworkUri?.toString(), isPlaying))
            }
        }

        private fun createViews(context: Context, widgetId: Int, title: String, artist: String, artwork: String?, isPlaying: Boolean): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_playback)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_artist, artist)
            views.setImageViewResource(R.id.widget_artwork, R.drawable.trakvibe_mark)
            artwork?.let { uriString -> loadArtwork(context, uriString)?.let { views.setImageViewBitmap(R.id.widget_artwork, it) } }
            views.setImageViewResource(R.id.widget_play_pause, if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)

            views.setOnClickPendingIntent(R.id.widget_previous, commandIntent(context, ACTION_PREVIOUS, widgetId * 10 + 1))
            views.setOnClickPendingIntent(R.id.widget_play_pause, commandIntent(context, ACTION_TOGGLE, widgetId * 10 + 2))
            views.setOnClickPendingIntent(R.id.widget_next, commandIntent(context, ACTION_NEXT, widgetId * 10 + 3))

            val openApp = PendingIntent.getActivity(
                context,
                widgetId * 10 + 4,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_artwork, openApp)
            views.setOnClickPendingIntent(R.id.widget_title, openApp)
            views.setOnClickPendingIntent(R.id.widget_artist, openApp)
            return views
        }

        private fun commandIntent(context: Context, action: String, requestCode: Int) = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, PlaybackWidgetProvider::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        private fun loadArtwork(context: Context, artworkUri: String): Bitmap? = try {
            val uri = Uri.parse(artworkUri)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            var sampleSize = 1
            while (options.outWidth / sampleSize > 256 || options.outHeight / sampleSize > 256) sampleSize *= 2
            options.inJustDecodeBounds = false
            options.inSampleSize = sampleSize
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val source = BitmapFactory.decodeStream(stream, null, options) ?: return null
                Bitmap.createScaledBitmap(source, 128, 128, true).also { if (it !== source) source.recycle() }
            }
        } catch (_: Exception) {
            null
        }
    }
}
