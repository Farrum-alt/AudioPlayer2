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
import java.time.YearMonth
import java.time.ZoneId

enum class Period(val title: String) {
    DAY("За день"),
    WEEK("За неделю"),
    MONTH("За месяц"),
    ALL("За всё время"),
}

data class TopTrack(
    val title: String,
    val artist: String,
    val launches: Int,
    val seconds: Long,
)

data class StatsUiState(
    val period: Period = Period.DAY,
    val month: YearMonth = YearMonth.now(),
    val totalSeconds: Long = 0,
    val sessions: Int = 0,
    val uniqueTracks: Int = 0,
    val top: List<TopTrack> = emptyList(),
    val dailySeconds: List<Long> = emptyList(), // заполняется только для режима «месяц»
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TrackRepository(AppDatabase.get(app))
    private val zone: ZoneId = ZoneId.systemDefault()

    private val period = MutableStateFlow(Period.DAY)
    private val month = MutableStateFlow(YearMonth.now())

    val state: StateFlow<StatsUiState> =
        combine(period, month) { p, m -> p to m }
            .flatMapLatest { (p, m) ->
                val (from, to) = rangeFor(p, m)
                combine(
                    repo.observeSessions(from, to),
                    repo.observeTracks(),
                ) { sessions, tracks ->
                    build(p, m, sessions, tracks.associateBy { it.id })
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun setPeriod(p: Period) { period.value = p }
    fun setMonth(ym: YearMonth) { month.value = ym }
    fun shiftMonth(delta: Long) { month.value = month.value.plusMonths(delta) }

    /** Диапазон [from, to] в миллисекундах по локальной таймзоне. */
    private fun rangeFor(p: Period, m: YearMonth): Pair<Long, Long> {
        val today = LocalDate.now(zone)
        val (start, end) = when (p) {
            Period.DAY -> today to today.plusDays(1)
            Period.WEEK -> {
                val monday = today.with(DayOfWeek.MONDAY)
                monday to monday.plusWeeks(1)
            }
            Period.MONTH -> m.atDay(1) to m.plusMonths(1).atDay(1)
            Period.ALL -> return 0L to Long.MAX_VALUE
        }
        val from = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = end.atStartOfDay(zone).toInstant().toEpochMilli() - 1
        return from to to
    }

    private fun build(
        p: Period,
        m: YearMonth,
        sessions: List<PlayHistoryEntity>,
        tracks: Map<Long, TrackEntity>,
    ): StatsUiState {
        val valid = sessions.filter { it.durationSec > 0 }

        val top = valid.groupBy { it.trackId }
            .map { (id, list) ->
                val t = tracks[id]
                TopTrack(
                    title = t?.title ?: "Удалённый трек",
                    artist = t?.artist ?: "",
                    launches = list.size,
                    seconds = list.sumOf { it.durationSec.toLong() },
                )
            }
            .sortedByDescending { it.seconds }
            .take(10)

        val daily = if (p == Period.MONTH) {
            val arr = LongArray(m.lengthOfMonth())
            valid.forEach { s ->
                val day = Instant.ofEpochMilli(s.timestamp).atZone(zone).dayOfMonth
                arr[day - 1] += s.durationSec.toLong()
            }
            arr.toList()
        } else emptyList()

        return StatsUiState(
            period = p,
            month = m,
            totalSeconds = valid.sumOf { it.durationSec.toLong() },
            sessions = valid.size,
            uniqueTracks = valid.map { it.trackId }.toSet().size,
            top = top,
            dailySeconds = daily,
        )
    }
}