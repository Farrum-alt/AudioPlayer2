package com.example.audioplayer.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audioplayer.data.local.TrackEntity
import com.example.audioplayer.service.PlaybackService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

data class PlayerState(
    val mediaId: String? = null,
    val title: String = "",
    val artist: String = "",
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
)

/**
 * Синглтон-мост к PlaybackService через MediaController.
 * Все вызовы выполняются на главном потоке.
 */
class PlaybackManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val controllerReady = CompletableDeferred<MediaController>()
    private var controller: MediaController? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    init {
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({
            val c = future.get()
            controller = c
            c.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = publish(player)
            })
            publish(c)
            controllerReady.complete(c)
        }, ContextCompat.getMainExecutor(appContext))

        // Позиция обновляется раз в 500 мс, только пока играет
        scope.launch {
            while (isActive) {
                delay(500)
                controller?.let { c ->
                    if (c.isPlaying) _state.value = _state.value.copy(positionMs = c.currentPosition)
                }
            }
        }
    }

    private fun publish(p: Player) {
        val md = p.currentMediaItem?.mediaMetadata
        _state.value = PlayerState(
            mediaId = p.currentMediaItem?.mediaId,
            title = md?.title?.toString().orEmpty(),
            artist = md?.artist?.toString().orEmpty(),
            artworkUri = md?.artworkUri?.toString(),
            isPlaying = p.isPlaying,
            positionMs = p.currentPosition,
            durationMs = max(p.duration, 0L),
            repeatMode = p.repeatMode,
            shuffle = p.shuffleModeEnabled,
        )
    }

    private fun withController(block: (MediaController) -> Unit) {
        scope.launch { block(controllerReady.await()) }
    }

    /** Очередь = весь список в пользовательском порядке, старт с выбранного трека. */
    fun playQueue(tracks: List<TrackEntity>, startIndex: Int) = withController { c ->
        c.setMediaItems(tracks.map { it.toMediaItem() }, startIndex, 0L)
        c.prepare()
        c.play()
    }
    fun enqueue(track: TrackEntity) = withController {
        it.addMediaItem(track.toMediaItem())
    }

    fun playNext(track: TrackEntity) = withController {
        it.addMediaItem(it.currentMediaItemIndex + 1, track.toMediaItem())
    }
    /** Синхронизирует перестановку в списке с очередью плеера, если она совпадает по размеру. */
    fun moveInQueue(from: Int, to: Int, listSize: Int) = withController { c ->
        if (c.mediaItemCount == listSize && from in 0 until listSize && to in 0 until listSize) {
            c.moveMediaItem(from, to)
            fun enqueue(track: TrackEntity) = withController {
                it.addMediaItem(track.toMediaItem())
            }

            fun playNext(track: TrackEntity) = withController {
                it.addMediaItem(it.currentMediaItemIndex + 1, track.toMediaItem())
            }
        }
    }

    fun togglePlayPause() = withController { if (it.isPlaying) it.pause() else it.play() }
    fun next() = withController { it.seekToNextMediaItem() }
    fun previous() = withController { it.seekToPreviousMediaItem() }
    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }

    fun cycleRepeat() = withController {
        it.repeatMode = when (it.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL   // повтор списка
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE   // повтор одного трека
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    private fun TrackEntity.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())   // сюда попадает ID для статистики
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(Uri.parse(artworkUri))
                    .build()
            )
            .build()

    private var sleepJob: kotlinx.coroutines.Job? = null

    /** Ставит паузу через minutes минут. 0 — отменить таймер. */
    fun setSleepTimer(minutes: Int, finishCurrent: Boolean = false) {
        sleepJob?.cancel()
        sleepJob = null
        if (minutes <= 0) return
        sleepJob = scope.launch {
            kotlinx.coroutines.delay(minutes * 60_000L)
            val c = controllerReady.await()
            if (finishCurrent) {
                // ждём конца текущего трека, потом пауза
                while (c.isPlaying && c.duration - c.currentPosition > 500) {
                    kotlinx.coroutines.delay(500)
                }
            }
            c.pause()
        }
    }

    fun sleepTimerActive(): Boolean = sleepJob?.isActive == true

    /** Список очереди текущего плеера. */
    fun queueItems(): List<MediaItem> {
        val c = controller ?: return emptyList()
        return (0 until c.mediaItemCount).map { c.getMediaItemAt(it) }
    }

    /** Текущий индекс в очереди. */
    fun currentIndex(): Int = controller?.currentMediaItemIndex ?: -1

    /** Переход к элементу очереди по индексу. */
    fun jumpTo(index: Int) = withController { it.seekToDefaultPosition(index); it.play() }

    /** Переставить элемент очереди. */
    fun moveQueueItem(from: Int, to: Int) = withController { it.moveMediaItem(from, to) }

    companion object {
        @Volatile private var instance: PlaybackManager? = null

        fun get(context: Context): PlaybackManager =
            instance ?: synchronized(this) {
                instance ?: PlaybackManager(context).also { instance = it }
            }
    }
}