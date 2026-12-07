package com.jejs.trakvibe.playback

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.jejs.trakvibe.data.ScannedTrack
import kotlinx.coroutines.guava.await

class PlayerManager(context: Context) {
    private var controller: MediaController? = null
    private val appContext = context.applicationContext

    suspend fun connect() {
        if (controller != null) return
        val token = SessionToken(
            appContext,
            ComponentName(appContext, MusicService::class.java)
        )
        controller = MediaController.Builder(appContext, token).buildAsync().await()
    }

    fun playTracks(tracks: List<ScannedTrack>, startIndex: Int = 0) {
        val items = tracks.map { t ->
            MediaItem.Builder()
                .setUri(t.contentUri)
                .setMediaId(t.id.toString())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(t.title)
                        .setArtist(t.artist)
                        .setAlbumTitle(t.album)
                        .setArtworkUri(t.albumArtUri)
                        .setExtras(android.os.Bundle().apply {
                            putLong("trackId", t.id)
                            putString("trackPath", t.filePath)
                        })
                        .build()
                )
                .build()
        }
        controller?.apply {
            setMediaItems(items, startIndex, 0L)
            prepare()
            play()
        }
    }

    fun getController(): MediaController? = controller

    fun release() {
        controller?.release()
        controller = null
    }
}