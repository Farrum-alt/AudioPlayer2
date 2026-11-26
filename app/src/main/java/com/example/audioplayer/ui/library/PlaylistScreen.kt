package com.example.audioplayer.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.data.local.AppDatabase
import com.example.audioplayer.player.PlaybackManager
import com.example.audioplayer.ui.common.DetailHero
import com.example.audioplayer.ui.common.DetailTopBar
import com.example.audioplayer.ui.common.MenuAction
import com.example.audioplayer.ui.common.TrackRow

/** Экран плейлиста: треки в сохранённом порядке, удаление треков и самого плейлиста. */
@Composable
fun PlaylistScreen(
    playlistId: Long,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val repo = remember { TrackRepository(AppDatabase.get(context)) }

    val vm: PlaylistDetailViewModel = viewModel(
        key = "playlist_$playlistId",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PlaylistDetailViewModel(repo, playlistId) as T
        },
    )

    val playlist by vm.playlist.collectAsState()
    val tracks by vm.tracks.collectAsState()
    val playback = remember { PlaybackManager.get(context) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(
            title = playlist?.name ?: "Плейлист",
            onBack = onBack,
            actions = {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить плейлист")
                }
            },
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                DetailHero(
                    artworkUri = tracks.firstOrNull()?.artworkUri,
                    title = playlist?.name.orEmpty(),
                    subtitle = "Плейлист",
                    trackCount = tracks.size,
                    onPlay = { if (tracks.isNotEmpty()) playback.playQueue(tracks, 0) },
                )
            }

            if (tracks.isEmpty()) {
                item {
                    Text(
                        text = "В плейлисте пока нет треков. Добавьте их через меню трека на других экранах.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }

            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                TrackRow(
                    track = track,
                    onClick = { playback.playQueue(tracks, index) },
                    actions = listOf(
                        MenuAction("Убрать из плейлиста", Icons.Default.Delete) {
                            vm.removeTrack(track.id)
                        },
                    ),
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить плейлист?") },
            text = { Text("Треки останутся в библиотеке.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete(onBack)
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            },
        )
    }
}