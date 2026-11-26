package com.example.audioplayer.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.audioplayer.data.albumId
import com.example.audioplayer.ui.common.DetailHero
import com.example.audioplayer.ui.common.DetailTopBar
import com.example.audioplayer.ui.common.MenuAction
import com.example.audioplayer.ui.common.TrackRow

/** Экран одного альбома: шапка, кнопки и список треков. */
@Composable
fun AlbumScreen(
    vm: LibraryViewModel,
    albumId: Long,
    onBack: () -> Unit,
) {
    val tracks by vm.tracks.collectAsState()
    val albumTracks = remember(tracks, albumId) {
        tracks.filter { it.albumId() == albumId }
    }
    val first = albumTracks.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(title = "Альбом", onBack = onBack)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                DetailHero(
                    artworkUri = first?.artworkUri,
                    title = first?.album?.ifBlank { "Без альбома" } ?: "Альбом",
                    subtitle = first?.artist.orEmpty(),
                    trackCount = albumTracks.size,
                    onPlay = { vm.playAll(albumTracks, 0) },
                    onAddAll = { vm.requestAdd(albumTracks) },
                )
            }

            itemsIndexed(albumTracks, key = { _, t -> t.id }) { index, track ->
                TrackRow(
                    track = track,
                    onClick = { vm.playAll(albumTracks, index) },
                    actions = listOf(
                        MenuAction("Добавить в плейлист", Icons.Default.PlaylistAdd) {
                            vm.requestAdd(listOf(track))
                        },
                    ),
                )
            }
        }
    }
}