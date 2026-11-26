package com.example.audioplayer.ui.player

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import com.example.audioplayer.data.local.AppDatabase
import com.example.audioplayer.data.local.TrackEntity
import com.example.audioplayer.player.PlaybackManager
import kotlinx.coroutines.launch

private val IconTint = Color(0xFFB0B5C0)

/** Нижняя панель плеера: избранное, таймер сна, очередь, три точки. */
@Composable
fun PlayerActions(
    track: TrackEntity?,
    playback: PlaybackManager,
    onAddToPlaylist: (TrackEntity) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).trackDao() }
    var sleepOpen by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var infoOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        IconButton(onClick = {
            track?.let { t -> scope.launch { dao.setFavorite(t.id, !t.isFavorite) } }
        }) {
            Icon(
                imageVector = if (track?.isFavorite == true) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Избранное",
                tint = if (track?.isFavorite == true) Color(0xFFE57373) else IconTint,
            )
        }
        IconButton(onClick = { sleepOpen = true }) {
            Icon(Icons.Outlined.Bedtime, contentDescription = "Таймер сна", tint = IconTint)
        }
        IconButton(onClick = { queueOpen = true }) {
            Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = "Очередь", tint = IconTint)
        }
        Box {
            IconButton(onClick = { moreOpen = true }) {
                Icon(Icons.Default.MoreHoriz, contentDescription = "Ещё", tint = IconTint)
            }
            DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Подробнее") },
                    onClick = { moreOpen = false; infoOpen = true },
                )
                DropdownMenuItem(
                    text = { Text("Добавить в плейлист") },
                    onClick = {
                        moreOpen = false
                        track?.let { onAddToPlaylist(it) }
                    },
                )
                DropdownMenuItem(
                    text = { Text("Добавить в очередь") },
                    onClick = {
                        moreOpen = false
                        track?.let { playback.enqueue(it) }
                    },
                )
                DropdownMenuItem(
                    text = { Text("Играть следующим") },
                    onClick = {
                        moreOpen = false
                        track?.let { playback.playNext(it) }
                    },
                )
            }
        }
    }

    if (sleepOpen) SleepTimerSheet(playback, onDismiss = { sleepOpen = false })
    if (queueOpen) QueueScreenDialog(playback, onDismiss = { queueOpen = false })
    if (infoOpen && track != null) {
        Dialog(
            onDismissRequest = { infoOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                TrackDetailsScreen(track, onClose = { infoOpen = false })
            }
        }
    }
}

@Composable
private fun SleepTimerDialog(playback: PlaybackManager, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Таймер сна") },
        text = {
            Column {
                listOf(5, 10, 15, 30, 45, 60, 90).forEach { m ->
                    TextButton(onClick = {
                        playback.setSleepTimer(m)
                        onDismiss()
                    }) { Text("$m мин") }
                }
                TextButton(onClick = {
                    playback.setSleepTimer(0)
                    onDismiss()
                }) { Text("Выключить таймер") }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun QueueDialog(playback: PlaybackManager, onDismiss: () -> Unit) {
    val items = remember { playback.queueItems() }
    val current = playback.currentIndex()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Далее") },
        text = {
            LazyColumn(modifier = Modifier.height(400.dp)) {
                itemsIndexed(items) { index, item ->
                    TextButton(onClick = {
                        playback.jumpTo(index)
                        onDismiss()
                    }) {
                        Text(
                            text = (if (index == current) "▶ " else "") +
                                    (item.mediaMetadata.title?.toString() ?: ""),
                        )
                    }
                }
            }
        },
        confirmButton = {},
    )
}