package com.jejs.trakvibe.playback

import android.content.Intent
import android.app.PendingIntent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.DefaultMediaNotificationProvider
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.jejs.trakvibe.PlaybackWidgetProvider
import com.jejs.trakvibe.MainActivity

@OptIn(UnstableApi::class)
class MusicService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer

    override fun onCreate() {
        super.onCreate()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build().apply {
            setSmallIcon(com.jejs.trakvibe.R.drawable.ic_notification_trakvibe)
        }
        setMediaNotificationProvider(notificationProvider)

        // Configuramos el motor de audio (ExoPlayer)
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        // INICIALIZAMOS EL ECUALIZADOR AQUÍ
        EqualizerManager.init(player.audioSessionId)

        player.addListener(object : Player.Listener {
            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) = refreshWidget(player.isPlaying)
            override fun onIsPlayingChanged(isPlaying: Boolean) = refreshWidget(isPlaying)
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) = refreshWidget(player.isPlaying)
        })

        // Creamos la sesión que permite controlar la música desde notificaciones y bluetooth
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .setCallback(object : MediaSession.Callback {
                override fun onPlaybackResumption(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                    return Futures.immediateFuture(
                        MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L)
                    )
                }
            })
            .build()
    }

    // Esto conecta el servicio con la interfaz de usuario
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    private fun refreshWidget(isPlaying: Boolean) {
        val metadata = player.mediaMetadata
        PlaybackWidgetProvider.refresh(
            this,
            metadata.title?.toString(),
            metadata.artist?.toString(),
            metadata.artworkUri,
            isPlaying
        )
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        EqualizerManager.release() // Liberamos el ecualizador
        super.onDestroy()
    }

    // Si el usuario cierra la app de recientes, detenemos el servicio si no está sonando nada
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }
}