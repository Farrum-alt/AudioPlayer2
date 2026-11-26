package com.example.audioplayer.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.audioplayer.ui.common.AlbumCard
import com.example.audioplayer.ui.common.DetailHero
import com.example.audioplayer.ui.common.DetailTopBar
import com.example.audioplayer.ui.common.MenuAction
import com.example.audioplayer.ui.common.SectionTitle
import com.example.audioplayer.ui.common.TrackRow

/** Экран исполнителя: альбомы и треки. */
@Composable
fun ArtistScreen(
    vm: LibraryViewModel,
    name: String,
    onBack: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
) {
    val tracks by vm.tracks.collectAsState()
    val albums by vm.albums.collectAsState()

    val artistTracks = remember(tracks, name) {
        tracks
            .filter { it.artist == name }
            .sortedWith(compareBy({ it.album.lowercase() }, { it.title.lowercase() }))
    }
    val artistAlbums = remember(albums, name) {
        albums.filter { it.artist == name }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailTopBar(title = "Исполнитель", onBack = onBack)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                DetailHero(
                    artworkUri = artistTracks.firstOrNull()?.artworkUri,
                    title = name,
                    subtitle = "${artistAlbums.size} альбомов",
                    trackCount = artistTracks.size,
                    onPlay = { vm.playAll(artistTracks, 0) },
                    onAddAll = { vm.requestAdd(artistTracks) },
                )
            }

            if (artistAlbums.isNotEmpty()) {
                item { SectionTitle("Альбомы") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(artistAlbums, key = { it.albumId }) { album ->
                            AlbumCard(
                                album = album,
                                onClick = { onOpenAlbum(album.albumId) },
                                modifier = Modifier.width(150.dp),
                            )
                        }
                    }
                }
            }

            item { SectionTitle("Треки") }

            itemsIndexed(artistTracks, key = { _, t -> t.id }) { index, track ->
                TrackRow(
                    track = track,
                    onClick = { vm.playAll(artistTracks, index) },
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