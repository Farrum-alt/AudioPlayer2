package com.example.audioplayer.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.data.local.AppDatabase
import com.example.audioplayer.data.local.PlayHistoryEntity
import com.example.audioplayer.data.local.TrackEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class StatsPeriod(val title: String, val subtitle: String) {
    WEEK("Неделя", "На этой неделе"),
    MONTH("Месяц", "В этом месяце"),
    ALL("Всё время", "За всё время"),
}

data class TopTrackStat(
    val title: String,
    val artist: String,
    val artworkUri: String,
    val plays: Int,
)

data class TopArtistStat(
    val name: String,
    val artworkUri: String,
    val plays: Int,
)

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.WEEK,
    val totalSeconds: Long = 0,
    val sessions: Int = 0,
    val avgSessionSeconds: Long = 0,
    val longestSessionSeconds: Long = 0,
    val uniqueTracks: Int = 0,
    val uniqueArtists: Int = 0,
    val uniqueAlbums: Int = 0,
    val streakDays: Int = 0,
    val topArtist: TopArtistStat? = null,
    /** [день недели 0..6, пн = 0][слот суток 0..5, по 4 часа]: число сеансов */
    val heat: List<List<Int>> = List(7) { List(6) { 0 } },
    val topTracks: List<TopTrackStat> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TrackRepository(AppDatabase.get(app))
    private val zone: ZoneId = ZoneId.systemDefault()

    private val period = MutableStateFlow(StatsPeriod.WEEK)

    /** Вся история нужна для серии дней подряд, она не зависит от выбранного периода. */
    private val allSessions = repo.observeSessions(0L, Long.MAX_VALUE)

    val state: StateFlow<StatsUiState> =
        period
            .flatMapLatest { p ->
                val (from, toMs) = rangeFor(p)
                combine(
                    repo.observeSessions(from, toMs),
                    allSessions,
                    repo.observeTracks(),
                ) { sessions, all, tracks ->
                    build(p, sessions, all, tracks.associateBy { it.id })
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun setPeriod(p: StatsPeriod) {
        period.value = p
    }

    /** Диапазон [from, to] в миллисекундах по локальной таймзоне. */
    private fun rangeFor(p: StatsPeriod): Pair<Long, Long> {
        if (p == StatsPeriod.ALL) return 0L to Long.MAX_VALUE
        val today = LocalDate.now(zone)
        val start = if (p == StatsPeriod.WEEK) today.with(DayOfWeek.MONDAY) else today.withDayOfMonth(1)
        val end = if (p == StatsPeriod.WEEK) start.plusWeeks(1) else start.plusMonths(1)
        val from = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val toMs = end.atStartOfDay(zone).toInstant().toEpochMilli() - 1
        return from to toMs
    }

    private fun build(
        p: StatsPeriod,
        sessions: List<PlayHistoryEntity>,
        all: List<PlayHistoryEntity>,
        tracks: Map<Long, TrackEntity>,
    ): StatsUiState {
        val valid = sessions.filter { it.durationSec > 0 }
        val durations = valid.map { it.durationSec.toLong() }

        val heat = List(7) { IntArray(6) }
        valid.forEach { s ->
            val dt = Instant.ofEpochMilli(s.timestamp).atZone(zone)
            heat[dt.dayOfWeek.value - 1][dt.hour / 4] += 1
        }

        val topTracks = valid.groupBy { it.trackId }
            .map { (id, list) ->
                val t = tracks[id]
                TopTrackStat(
                    title = t?.title ?: "Удалённый трек",
                    artist = t?.artist.orEmpty(),
                    artworkUri = t?.artworkUri.orEmpty(),
                    plays = list.size,
                )
            }
            .sortedByDescending { it.plays }
            .take(10)

        val topArtist = valid
            .groupBy { tracks[it.trackId]?.artist.orEmpty() }
            .filterKeys { it.isNotBlank() }
            .maxByOrNull { it.value.size }
            ?.let { (name, list) ->
                TopArtistStat(
                    name = name,
                    artworkUri = list.firstNotNullOfOrNull { s ->
                        tracks[s.trackId]?.artworkUri?.takeIf { it.isNotBlank() }
                    }.orEmpty(),
                    plays = list.size,
                )
            }

        return StatsUiState(
            period = p,
            totalSeconds = durations.sum(),
            sessions = valid.size,
            avgSessionSeconds = if (durations.isEmpty()) 0L else durations.average().toLong(),
            longestSessionSeconds = durations.maxOrNull() ?: 0L,
            uniqueTracks = valid.map { it.trackId }.toSet().size,
            uniqueArtists = valid.mapNotNull { tracks[it.trackId]?.artist }
                .filter { it.isNotBlank() }.toSet().size,
            uniqueAlbums = valid.mapNotNull { tracks[it.trackId]?.albumId }
                .filter { it != 0L }.toSet().size,
            streakDays = streakDays(all),
            topArtist = topArtist,
            heat = heat.map { it.toList() },
            topTracks = topTracks,
        )
    }

    /** Сколько дней подряд есть прослушивания. Если сегодня ещё ничего не слушали, считаем от вчера. */
    private fun streakDays(all: List<PlayHistoryEntity>): Int {
        val days = all.filter { it.durationSec > 0 }
            .map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
            .toSet()
        var day = LocalDate.now(zone)
        if (day !in days) day = day.minusDays(1)
        var count = 0
        while (day in days) {
            count++
            day = day.minusDays(1)
        }
        return count
    }
}