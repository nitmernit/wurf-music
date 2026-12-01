package com.gerardo.wurf.playback

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.gerardo.wurf.R
import com.gerardo.wurf.data.CoverStore
import com.gerardo.wurf.data.QueueEntry
import com.gerardo.wurf.data.SettingsRepo
import com.gerardo.wurf.data.Track
import com.gerardo.wurf.data.toQueueEntry
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
    val connected: Boolean = false,
    val current: QueueEntry? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = 0,
    val speed: Float = 1f,
    val sleepingMinutes: Int = 0
)

/**
 * Conexión con el MediaSessionService. El reproductor real vive en el servicio,
 * así que la música sigue sonando con la pantalla apagada o la app cerrada.
 */
class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val appContext: Application = app
    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var pollJob: Job? = null
    private var pendingPlay: (MediaController) -> Unit = {}

    private var cachedQueue: List<QueueEntry> = emptyList()
    private var cachedQueueCount = -1

    private val _state = MutableStateFlow(PlayerUiState())
    val state = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
                events.contains(Player.EVENT_TIMELINE_CHANGED)
            ) {
                cachedQueueCount = -1
            }
            sync()
        }

        override fun onPlayerError(error: PlaybackException) {
            _messages.tryEmit(appContext.getString(R.string.toast_play_error))
            sync()
        }
    }

    init {
        val context = getApplication<Application>()
        val token = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        val built = MediaController.Builder(context, token).buildAsync()
        future = built
        built.addListener(
            {
                runCatching {
                    val c = built.get()
                    controller = c
                    c.addListener(listener)
                    val savedSpeed = SettingsRepo.get().speed.value
                    c.setPlaybackSpeed(savedSpeed)
                    pendingPlay(c)
                    sync()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
        pollJob = viewModelScope.launch {
            while (isActive) {
                if (controller != null) sync()
                delay(if (_state.value.isPlaying) 500L else 1500L)
            }
        }
    }

    private fun sync() {
        val c = controller ?: return
        val item = c.currentMediaItem
        val queue = queueOf(c)
        val duration = c.duration
        val fallbackDuration = item?.mediaMetadata?.durationMs ?: 0L
        _state.value = PlayerUiState(
            connected = true,
            current = item?.toQueueEntry(),
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = if (duration == C.TIME_UNSET || duration <= 0L) {
                fallbackDuration.coerceAtLeast(0L)
            } else {
                duration
            },
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            queue = queue,
            currentIndex = c.currentMediaItemIndex.coerceAtLeast(0),
            speed = c.playbackParameters.speed,
            sleepingMinutes = _state.value.sleepingMinutes
        )
    }

    private fun queueOf(c: MediaController): List<QueueEntry> {
        val count = c.mediaItemCount
        if (count == cachedQueueCount) return cachedQueue
        cachedQueue = if (count > 0) {
            (0 until count).map { index -> c.getMediaItemAt(index).toQueueEntry() }
        } else {
            emptyList()
        }
        cachedQueueCount = count
        return cachedQueue
    }

    fun play(tracks: List<Track>, startIndex: Int = 0, startPositionMs: Long = 0L) {
        if (tracks.isEmpty()) return
        cachedQueueCount = -1
        val index = startIndex.coerceIn(0, tracks.size - 1)
        val c = controller
        if (c == null) {
            pendingPlay = { connected ->
                connected.setMediaItems(
                    tracks.map { it.toMediaItem(CoverStore.coverFor(appContext, it.id)) },
                    index,
                    startPositionMs
                )
                connected.setPlaybackSpeed(SettingsRepo.get().speed.value)
                connected.prepare()
                connected.play()
            }
            return
        }
        c.setMediaItems(
            tracks.map { it.toMediaItem(CoverStore.coverFor(appContext, it.id)) },
            index,
            startPositionMs
        )
        c.setPlaybackSpeed(SettingsRepo.get().speed.value)
        c.prepare()
        c.play()
        sync()
    }

    /** Retoma la última pista guardada por el servicio (aunque ya no esté en la biblioteca). */
    fun playLast(last: SettingsRepo.LastSession, context: List<Track> = emptyList()) {
        if (last.uri.isBlank()) return
        val savedIndex = context.indexOfFirst {
            it.id == last.trackId || it.uri == last.uri
        }
        if (savedIndex >= 0) {
            play(context, savedIndex, last.positionMs)
            return
        }
        val track = Track(
            id = last.trackId.ifBlank { "last-session" },
            uri = last.uri,
            title = last.title,
            artist = last.artist,
            album = "",
            durationMs = 0L,
            artworkUri = last.artworkUri,
            source = Track.Source.SAF,
            mime = last.mime,
            hasVideo = last.hasVideo
        )
        play(listOf(track), 0, last.positionMs)
    }

    fun playShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val c = controller
        if (c == null) {
            play(tracks, 0)
            return
        }
        // ExoPlayer crea un orden aleatorio sin repetir hasta completar la cola.
        play(tracks, 0)
        c.shuffleModeEnabled = true
        c.repeatMode = Player.REPEAT_MODE_OFF
        sync()
    }

    /**
     * Aleatorio específico de listas: la cola se carga ya mezclada.
     * Así funciona aunque el MediaController todavía no esté conectado y
     * nunca empieza siempre por la primera canción.
     */
    fun playPlaylistShuffled(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        play(shuffled, 0)
        controller?.let { c ->
            c.shuffleModeEnabled = false
            c.repeatMode = Player.REPEAT_MODE_OFF
        }
        sync()
    }

    fun playSingle(track: Track) = play(listOf(track), 0)

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
        sync()
    }

    fun next() {
        controller?.seekToNextMediaItem()
        sync()
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3_000L) {
            c.seekTo(0L)
        } else {
            c.seekToPreviousMediaItem()
        }
        sync()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        sync()
    }

    fun seekToQueueIndex(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) {
            c.seekTo(index, 0L)
            c.play()
            sync()
        }
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
        sync()
    }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        sync()
    }

    fun setSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
        SettingsRepo.get().setSpeed(speed)
        sync()
    }

    fun setSkipSilence(enabled: Boolean) {
        SettingsRepo.get().setSkipSilence(enabled)
        controller?.sendCustomCommand(
            SessionCommand(PlaybackService.CMD_SKIP_SILENCE, Bundle.EMPTY),
            Bundle().apply { putBoolean(PlaybackService.ARG_ENABLED, enabled) }
        )
    }

    fun startSleepTimer(minutes: Int) {
        controller?.sendCustomCommand(
            SessionCommand(PlaybackService.CMD_SLEEP_TIMER, Bundle.EMPTY),
            Bundle().apply { putInt(PlaybackService.ARG_MINUTES, minutes) }
        )
        _state.value = _state.value.copy(sleepingMinutes = minutes)
    }

    fun playNext(track: Track) {
        val c = controller ?: return
        val index = (c.currentMediaItemIndex + 1).coerceIn(0, c.mediaItemCount)
        c.addMediaItem(index, track.toMediaItem(CoverStore.coverFor(appContext, track.id)))
        cachedQueueCount = -1
        sync()
    }

    fun addToQueue(track: Track) {
        controller?.addMediaItem(track.toMediaItem(CoverStore.coverFor(appContext, track.id)))
        cachedQueueCount = -1
        sync()
    }

    fun queueTracks(): List<QueueEntry> = _state.value.queue

    /** El reproductor real, para que la UI pueda adjuntar una superficie de vídeo. */
    fun controllerOrNull(): Player? = controller

    override fun onCleared() {
        pollJob?.cancel()
        controller?.removeListener(listener)
        controller?.release()
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
