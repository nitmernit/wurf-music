package com.gerardo.wurf.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.gerardo.wurf.MainActivity
import com.gerardo.wurf.R
import com.gerardo.wurf.data.SettingsRepo
import com.gerardo.wurf.widget.PlaybackWidgetProvider
import com.gerardo.wurf.widget.WidgetState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Servicio de reproducción en segundo plano. Mantiene la sesión multimedia,
 * la notificación con controles, la pantalla de bloqueo y el temporizador.
 */
class PlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private var sleepRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        val settings = SettingsRepo.get()

        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        exo.skipSilenceEnabled = settings.skipSilence.value
        exo.setPlaybackSpeed(settings.speed.value)
        player = exo

        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, exo)
            .setSessionActivity(sessionActivity)
            .setCallback(SessionCallback())
            .build()

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(this).apply {
                setSmallIcon(R.drawable.ic_stat_music)
            }
        )

        exo.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (mediaItem != null) {
                    SettingsRepo.get().addRecent(mediaItem.mediaId)
                }
                saveState()
                updateWidget()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                saveState()
                updateWidget()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                saveState()
                updateWidget()
            }

            override fun onPlayerError(error: PlaybackException) {
                saveState()
                updateWidget()
            }
        })

        updateWidget()
        handler.post(eqWatcher)
        handler.postDelayed(stateSaver, 10_000L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            PlaybackWidgetProvider.ACTION_TOGGLE -> {
                val exo = player
                if (exo != null) {
                    if (exo.isPlaying) exo.pause() else exo.play()
                }
            }
            PlaybackWidgetProvider.ACTION_NEXT -> player?.seekToNextMediaItem()
            PlaybackWidgetProvider.ACTION_PREVIOUS -> player?.seekToPreviousMediaItem()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val exo = player
        if (exo == null || !exo.isPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        EqualizerManager.release()
        WidgetState.clear(this)
        PlaybackWidgetProvider.refresh(this)
        val session = mediaSession
        val exo = player
        session?.release()
        exo?.release()
        mediaSession = null
        player = null
        super.onDestroy()
    }

    private fun updateWidget() {
        val exo = player
        val item = exo?.currentMediaItem
        val metadata = item?.mediaMetadata
        WidgetState.write(
            this,
            title = metadata?.title?.toString().orEmpty(),
            artist = metadata?.artist?.toString().orEmpty(),
            playing = exo?.isPlaying == true
        )
        PlaybackWidgetProvider.refresh(this)
    }

    private fun setSleepTimer(minutes: Int) {
        sleepRunnable?.let { handler.removeCallbacks(it) }
        sleepRunnable = null
        if (minutes <= 0) return
        val runnable = Runnable {
            player?.pause()
            sleepRunnable = null
        }
        sleepRunnable = runnable
        handler.postDelayed(runnable, minutes * 60_000L)
    }

    private fun saveState() {
        val exo = player ?: return
        val item = exo.currentMediaItem ?: return
        val md = item.mediaMetadata
        val uri = item.localConfiguration?.uri?.toString() ?: return
        val mime = item.localConfiguration?.mimeType
            ?: md.extras?.getString("wurf_mime")
        val hasVideo = md.extras?.getBoolean("wurf_has_video") == true ||
            mime?.startsWith("video/") == true
        SettingsRepo.get().lastSession = SettingsRepo.LastSession(
            trackId = item.mediaId,
            uri = uri,
            title = md.title?.toString().orEmpty(),
            artist = md.artist?.toString().orEmpty(),
            artworkUri = md.artworkUri?.toString(),
            positionMs = exo.currentPosition.coerceAtLeast(0L),
            mime = mime,
            hasVideo = hasVideo
        )
    }

    private val stateSaver = object : Runnable {
        override fun run() {
            if (player?.isPlaying == true) saveState()
            handler.postDelayed(this, 10_000L)
        }
    }

    private val eqWatcher = object : Runnable {
        override fun run() {
            val session = player?.audioSessionId ?: 0
            if (session != 0) {
                EqualizerManager.attach(session)
            }
            handler.postDelayed(this, if (session != 0) 5_000L else 800L)
        }
    }

    private inner class SessionCallback : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val commands = SessionCommandsCompat.build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                CMD_SLEEP_TIMER -> setSleepTimer(args.getInt(ARG_MINUTES, 0))
                CMD_SKIP_SILENCE -> {
                    player?.skipSilenceEnabled = args.getBoolean(ARG_ENABLED, false)
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    companion object {
        const val CMD_SLEEP_TIMER = "com.gerardo.wurf.SLEEP_TIMER"
        const val CMD_SKIP_SILENCE = "com.gerardo.wurf.SKIP_SILENCE"
        const val ARG_MINUTES = "minutes"
        const val ARG_ENABLED = "enabled"
    }
}

private object SessionCommandsCompat {
    fun build(): androidx.media3.session.SessionCommands =
        MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
            .buildUpon()
            .add(SessionCommand(PlaybackService.CMD_SLEEP_TIMER, Bundle.EMPTY))
            .add(SessionCommand(PlaybackService.CMD_SKIP_SILENCE, Bundle.EMPTY))
            .build()
}
