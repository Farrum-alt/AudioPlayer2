package com.example.audioplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audioplayer.data.local.TrackEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TrackDetailsScreen(track: TrackEntity, onClose: () -> Unit) {
    val surface = Color(0xFF1B1D22)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val ext = File(track.path).extension.uppercase().ifBlank { "—" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .padding(bottom = 48.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Свернуть") }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = track.artworkUri.takeIf { it.isNotBlank() },
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .background(surface, RoundedCornerShape(20.dp)),
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.artist, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InfoChip("Формат", ext, Modifier.weight(1f))
            InfoChip("Длительность", formatDuration(track.durationMs), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InfoChip("Битрейт", if (track.bitrateKbps > 0) "${track.bitrateKbps} kb/s" else "—", Modifier.weight(1f))
            InfoChip("Частота", if (track.sampleRateHz > 0) "%.1f kHz".format(track.sampleRateHz / 1000.0) else "—", Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel("Файл")
        InfoCard {
            InfoRow("Название файла", File(track.path).name.ifBlank { "—" })
            InfoRow("Расположение", track.path.ifBlank { "—" })
            InfoRow("Размер", formatSize(track.path))
            InfoRow("Добавлено", formatDate(track.dateAdded))
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel("Теги")
        InfoCard {
            InfoRow("Название", track.title)
            InfoRow("Исполнитель", track.artist)
            InfoRow("Альбом", track.album.ifBlank { "—" })
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color(0xFF1B1D22), RoundedCornerShape(24.dp))
            .padding(14.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1B1D22), RoundedCornerShape(28.dp))
            .padding(16.dp),
        content = content,
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formatDuration(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

private fun formatSize(path: String): String {
    val bytes = File(path).length()
    return if (bytes <= 0) "—" else "%.1f MB".format(bytes / 1024.0 / 1024.0)
}

private fun formatDate(ms: Long): String {
    if (ms <= 0) return "—"
    return SimpleDateFormat("d MMM yyyy, HH:mm", Locale("ru")).format(Date(ms))
}