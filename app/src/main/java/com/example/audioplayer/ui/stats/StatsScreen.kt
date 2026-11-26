package com.example.audioplayer.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audioplayer.util.formatHoursMinutes
import java.time.Month
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private val RU = Locale.forLanguageTag("ru")

@Composable
fun StatsScreen(vm: StatsViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    var showPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Переключатель периодов
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Period.entries.forEach { p ->
                    FilterChip(
                        selected = state.period == p,
                        onClick = { vm.setPeriod(p) },
                        label = { Text(p.title) },
                    )
                }
            }
        }

        // Выбор месяца и года
        if (state.period == Period.MONTH) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { vm.shiftMonth(-1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий месяц")
                    }
                    TextButton(onClick = { showPicker = true }) {
                        Text(
                            text = monthTitle(state.month),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    IconButton(onClick = { vm.shiftMonth(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Следующий месяц")
                    }
                }
            }
        }

        // Сводка
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Общее время прослушивания",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatHoursMinutes(state.totalSeconds),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Прослушиваний треков: ${state.sessions}")
                    Text("Уникальных треков: ${state.uniqueTracks}")
                }
            }
        }

        // График по дням (только для месяца)
        if (state.period == Period.MONTH) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Активность по дням", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(12.dp))
                        DailyBarChart(state.dailySeconds)
                    }
                }
            }
        }

        // Топ-10
        item {
            Text("Топ-10 треков", style = MaterialTheme.typography.titleMedium)
        }

        if (state.top.isEmpty()) {
            item { Text("Нет данных за выбранный период") }
        }

        itemsIndexed(state.top) { index, t ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 12.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "${t.artist} • запусков: ${t.launches} • ${formatHoursMinutes(t.seconds)}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showPicker) {
        MonthPickerDialog(
            current = state.month,
            onDismiss = { showPicker = false },
            onPick = { vm.setMonth(it); showPicker = false },
        )
    }
}

@Composable
private fun DailyBarChart(values: List<Long>) {
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val barColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
        if (values.isEmpty()) return@Canvas
        val slot = size.width / values.size
        val barWidth = slot * 0.6f
        values.forEachIndexed { i, sec ->
            val h = size.height * (sec.toFloat() / max.toFloat())
            if (h > 0f) {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(i * slot + (slot - barWidth) / 2, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(4f, 4f),
                )
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("1", style = MaterialTheme.typography.labelSmall)
        Text("${values.size}", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MonthPickerDialog(
    current: java.time.YearMonth,
    onDismiss: () -> Unit,
    onPick: (java.time.YearMonth) -> Unit,
) {
    var year by remember(current) { mutableStateOf(current.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { year-- }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Год назад")
                }
                Text("$year", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { year++ }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Год вперёд")
                }
            }
        },
        text = {
            Column {
                (1..12).chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        row.forEach { m ->
                            TextButton(onClick = { onPick(java.time.YearMonth.of(year, m)) }) {
                                Text(Month.of(m).getDisplayName(JavaTextStyle.SHORT, RU))
                            }
                        }
                    }
                }
            }
        },
    )
}

private fun monthTitle(ym: java.time.YearMonth): String {
    val name = ym.month.getDisplayName(JavaTextStyle.FULL_STANDALONE, RU)
        .replaceFirstChar { it.uppercaseChar() }
    return "$name ${ym.year}"
}