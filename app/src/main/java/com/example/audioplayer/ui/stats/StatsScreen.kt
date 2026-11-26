package com.example.audioplayer.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage

private val ScreenBg = Color(0xFF0B0C0F)
private val CardDark = Color(0xFF16181E)
private val CardSoft = Color(0xFF22252D)
private val CardHero = Color(0xFF3B404D)
private val PillSelected = Color(0xFF474C5A)
private val TextMain = Color(0xFFE8EAF0)
private val TextMuted = Color(0xFF8A8F9C)
private val HeatAccent = Color(0xFFF1EEFF)

private val WEEKDAY_LABELS = listOf("П", "В", "С", "Ч", "П", "С", "В")
private val SLOT_LABELS = listOf("Ночь", "Рассвет", "Утро", "День", "Вечер", "Ночь")

/** Экран статистики прослушиваний: периоды, сводка, серия дней, сеансы, тепловая карта и топ треков. */
@Composable
fun StatsScreen(vm: StatsViewModel = viewModel()) {
    val state by vm.state.collectAsState()

    val subtitle = buildString {
        append(state.period.subtitle)
        append(" · ${state.uniqueTracks} треков")
        append(" · ${state.uniqueArtists} исполнителей")
        append(" · ${state.uniqueAlbums} альбомов")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Статистика\nпрослушиваний",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 40.sp,
                color = TextMain,
            )
        }
        item {
            Text(text = subtitle, fontSize = 14.sp, color = TextMuted)
        }
        item {
            PeriodSwitch(selected = state.period, onSelect = vm::setPeriod)
        }
        item {
            HeroCard(totalSeconds = state.totalSeconds, label = state.period.subtitle.uppercase())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StreakCard(days = state.streakDays, modifier = Modifier.weight(1f))
                TopArtistCard(artist = state.topArtist, modifier = Modifier.weight(1f))
            }
        }
        item {
            SessionsCard(
                count = state.sessions,
                avgSeconds = state.avgSessionSeconds,
                longestSeconds = state.longestSessionSeconds,
            )
        }
        item {
            HeatCard(heat = state.heat)
        }
        item {
            TopTracksCard(tracks = state.topTracks)
        }
    }
}

@Composable
private fun PeriodSwitch(selected: StatsPeriod, onSelect: (StatsPeriod) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(CardDark)
            .padding(4.dp),
    ) {
        StatsPeriod.values().forEach { p ->
            val isSelected = p == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) PillSelected else Color.Transparent)
                    .clickable { onSelect(p) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = p.title,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) TextMain else TextMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HeroCard(totalSeconds: Long, label: String) {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(CardHero)
            .padding(20.dp),
    ) {
        Text(
            text = "ВСЕГО ПРОСЛУШАНО · $label",
            fontSize = 12.sp,
            letterSpacing = 1.2.sp,
            color = TextMuted,
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${totalSeconds / 60}",
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = HeatAccent,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "мин",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMuted,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hours > 0) "${hours}ч ${minutes}м" else "${minutes}м",
            fontSize = 16.sp,
            color = TextMain,
        )
    }
}

@Composable
private fun StreakCard(days: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(CardDark)
            .padding(18.dp)
            .aspectRatio(0.9f),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(
            imageVector = Icons.Filled.LocalFireDepartment,
            contentDescription = null,
            tint = HeatAccent,
            modifier = Modifier.size(36.dp),
        )
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$days",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "дней",
                    fontSize = 14.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Text(
                text = "ДНЕЙ ПОДРЯД",
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun TopArtistCard(artist: TopArtistStat?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(CardSoft)
            .padding(18.dp)
            .aspectRatio(0.9f),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        ArtworkBox(uri = artist?.artworkUri.orEmpty(), size = 64.dp, corner = 16.dp)
        Column {
            Text(
                text = "ТОП-ИСПОЛНИТЕЛЬ",
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                color = TextMuted,
            )
            Text(
                text = artist?.name ?: "—",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist?.let { "${it.plays} прослушиваний" } ?: "нет данных",
                fontSize = 13.sp,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun SessionsCard(count: Int, avgSeconds: Long, longestSeconds: Long) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(CardDark)
            .padding(20.dp),
    ) {
        Text(text = "Сеансы", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            SessionStat(value = "$count", label = "всего", modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .width(1.dp)
                    .height(44.dp)
                    .background(TextMuted.copy(alpha = 0.4f))
            )
            SessionStat(value = formatMinutes(avgSeconds), label = "ср. длительность", modifier = Modifier.weight(1f).padding(start = 12.dp))
            Box(
                Modifier
                    .width(1.dp)
                    .height(44.dp)
                    .background(TextMuted.copy(alpha = 0.4f))
            )
            SessionStat(value = formatMinutes(longestSeconds), label = "самый долгий", modifier = Modifier.weight(1f).padding(start = 12.dp))
        }
    }
}

@Composable
private fun SessionStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextMain, maxLines = 1)
        Text(text = label, fontSize = 12.sp, color = TextMuted, maxLines = 1)
    }
}

@Composable
private fun HeatCard(heat: List<List<Int>>) {
    val max = heat.maxOfOrNull { row -> row.maxOrNull() ?: 0 } ?: 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(CardDark)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Когда вы слушаете",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = "ЗА ПЕРИОД", fontSize = 11.sp, letterSpacing = 1.sp, color = TextMuted)
        }
        Spacer(Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(24.dp))
            SLOT_LABELS.forEach { label ->
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        WEEKDAY_LABELS.forEachIndexed { day, dayLabel ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dayLabel,
                    fontSize = 12.sp,
                    color = TextMuted,
                    modifier = Modifier.width(24.dp),
                    textAlign = TextAlign.Center,
                )
                heat[day].forEach { count ->
                    val intensity = if (max == 0 || count == 0) 0f else (count.toFloat() / max).coerceIn(0.25f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 3.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (count == 0) CardSoft else lerp(CardSoft, HeatAccent, intensity)
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TopTracksCard(tracks: List<TopTrackStat>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(CardDark)
            .padding(vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Топ треков",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextMain,
                modifier = Modifier.weight(1f),
            )
            Text(text = "ПРОСЛУШИВАНИЙ", fontSize = 11.sp, letterSpacing = 1.sp, color = TextMuted)
        }
        Spacer(Modifier.height(12.dp))

        if (tracks.isEmpty()) {
            Text(
                text = "За этот период прослушиваний пока нет",
                fontSize = 14.sp,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }

        tracks.forEachIndexed { index, track ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${index + 1}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain,
                    modifier = Modifier.width(28.dp),
                    textAlign = TextAlign.Center,
                )
                ArtworkBox(uri = track.artworkUri, size = 52.dp, corner = 12.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        fontSize = 13.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${track.plays}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ArtworkBox(uri: String, size: androidx.compose.ui.unit.Dp, corner: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(CardSoft),
        contentAlignment = Alignment.Center,
    ) {
        if (uri.isNotBlank()) {
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(size / 2.5f),
            )
        }
    }
}

private fun formatMinutes(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return if (h > 0) "${h}ч ${m}м" else "${m}м"
}