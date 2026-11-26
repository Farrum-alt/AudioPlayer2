package com.example.audioplayer.ui.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audioplayer.ui.common.AlbumRow
import com.example.audioplayer.ui.common.ArtistRow
import com.example.audioplayer.ui.common.MenuAction
import com.example.audioplayer.ui.common.SectionTitle
import com.example.audioplayer.ui.common.TrackRow
import com.example.audioplayer.ui.library.LibraryViewModel

@Composable
fun SearchScreen(
    vm: LibraryViewModel,
    onBack: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val query by vm.searchQuery.collectAsState()
    val results by vm.searchResults.collectAsState()
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { focus.requestFocus() }
    DisposableEffect(Unit) {
        onDispose { vm.setSearchQuery("") }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { vm.setSearchQuery(it) },
                placeholder = { Text("Поиск музыки") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.setSearchQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus),
            )
        }

        when {
            query.isBlank() -> Text(
                text = "Начните вводить название трека, альбома или исполнителя",
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            )

            results.tracks.isEmpty() && results.albums.isEmpty() && results.artists.isEmpty() ->
                Text(
                    text = "Ничего не найдено",
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                )

            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                if (results.artists.isNotEmpty()) {
                    item { SectionTitle("Исполнители") }
                    items(results.artists, key = { "artist_${it.name}" }) { artist ->
                        ArtistRow(artist = artist, onClick = { onOpenArtist(artist.name) })
                    }
                }
                if (results.albums.isNotEmpty()) {
                    item { SectionTitle("Альбомы") }
                    items(results.albums, key = { "album_${it.albumId}" }) { album ->
                        AlbumRow(album = album, onClick = { onOpenAlbum(album.albumId) })
                    }
                }
                if (results.tracks.isNotEmpty()) {
                    item { SectionTitle("Треки") }
                    itemsIndexed(results.tracks, key = { _, t -> "track_${t.id}" }) { index, track ->
                        TrackRow(
                            track = track,
                            onClick = { vm.playAll(results.tracks, index) },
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
    }
}