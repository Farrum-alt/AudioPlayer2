package com.example.audioplayer.service

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.audioplayer.data.local.AppDatabase
import com.example.audioplayer.data.local.PlayHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Фоновый сервис. MediaSessionService сам переводит себя в foreground
 * (тип mediaPlayback) во время воспроизведения и показывает медиа-уведомление
 * в шторке и на экране блокировки.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private lateinit var db: AppDatabase

    // Main: доступ к player допустим только из главного потока
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var tickJob: Job? = null

    /** ID текущей сессии прослушивания; сбрасывается при смене трека. */
    private var currentSessionId: Long? = null

    override fun onCreate() {
        super.onCreate()
        db = AppDatabase.get(this)

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true   // аудиофокус: звонки, другие плееры
            )
            .setHandleAudioBecomingNoisy(true) // пауза при отключении наушников
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) startTicking() else stopTicking()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                // Новый трек (или повтор того же) = новая сессия прослушивания
                currentSessionId = null
            }
        })

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    /** Каждую реально проигранную секунду добавляем к текущей сессии. Паузы и перемотка не считаются. */
    private fun startTicking() {
        if (tickJob?.isActive == true) return
        tickJob = scope.launch {
            while (true) {
                delay(1_000)
                recordListeningSecond()
            }
        }
    }

    private fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    private suspend fun recordListeningSecond() {
        val trackId = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val dao = db.playHistoryDao()
        val sessionId = currentSessionId ?: dao.insert(
            PlayHistoryEntity(trackId = trackId, timestamp = System.currentTimeMillis())
        ).also { currentSessionId = it }
        dao.addSeconds(sessionId, 1)
    }

    override fun onDestroy() {
        scope.cancel()
        mediaSession?.run {
            release()
            mediaSession = null
        }
        player.release()
        super.onDestroy()
    }
}