package com.example.audioplayer.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.example.audioplayer.data.local.PlaylistSummary
import com.example.audioplayer.data.local.TrackEntity
import com.example.audioplayer.ui.common.AlbumCard
import com.example.audioplayer.ui.common.ArtworkImage
import com.example.audioplayer.ui.common.ArtistRow
import com.example.audioplayer.ui.common.MenuAction
import com.example.audioplayer.ui.common.SectionTitle
import com.example.audioplayer.ui.common.TrackRow
import com.example.audioplayer.util.formatHoursMinutes

// ---------- Главная ----------

@Composable
fun HomeTab(
    vm: LibraryViewModel,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    val home by vm.home.collectAsState()
    val all by vm.tracks.collectAsState()

    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ShortcutCircle("История", Icons.Default.History, Color(0xFF1E2A4A)) {
                    vm.playAll(home.history)
                }
                ShortcutCircle("Избранное", Icons.Default.Favorite, Color(0xFF4A1E2E)) {
                    vm.playAll(home.favorites)
                }
                ShortcutCircle("Популярное", Icons.Default.TrendingUp, Color(0xFF3F3414)) {
                    vm.playAll(home.popular)
                }
                ShortcutCircle("Перемешать", Icons.Default.Shuffle, Color(0xFF14352B)) {
                    vm.playShuffled(all)
                }
            }
        }

        item { SectionTitle("Недавно добавленные треки") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(home.recentlyAdded, key = { _, t -> t.id }) { index, track ->
                    Column(
                        modifier = Modifier
                            .width(130.dp)
                            .clickable { vm.playAll(home.recentlyAdded, index) },
                    ) {
                        ArtworkImage(model = track.artworkUri, modifier = Modifier.size(130.dp))
                        Text(
                            text = track.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = track.artist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { SectionTitle("Недавно прослушанные альбомы") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(home.recentAlbums, key = { it.albumId }) { album ->
                    AlbumCard(
                        album = album,
                        onClick = { onOpenAlbum(album.albumId) },
                        modifier = Modifier.width(150.dp),
                    )
                }
            }
        }

        item { SectionTitle("Недавние исполнители") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(home.recentArtists, key = { it.name }) { artist ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(110.dp)
                            .clickable { onOpenArtist(artist.name) },
                    ) {
                        ArtworkImage(
                            model = artist.artworkUri,
                            modifier = Modifier.size(100.dp),
                            shape = CircleShape,
                        )
                        Text(
                            text = artist.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun ShortcutCircle(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFFE6E8EE))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

// ---------- Альбомы ----------

@Composable
fun AlbumsTab(vm: LibraryViewModel, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    val albums by vm.albums.collectAsState()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        gridItems(albums, key = { it.albumId }) { album ->
            AlbumCard(album = album, onClick = { onOpen(album.albumId) })
        }
    }
}

// ---------- Плейлисты ----------

@Composable
fun PlaylistsTab(vm: LibraryViewModel, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    val playlists by vm.playlists.collectAsState()
    var creating by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth()) {
        if (playlists.isEmpty()) {
            Text(
                text = "Плейлистов пока нет. Создайте первый или добавьте треки через меню трека.",
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                textAlign = TextAlign.Center,
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(playlists, key = { it.id }) { playlist ->
                PlaylistRow(playlist = playlist, onClick = { onOpen(playlist.id) })
            }
        }

        FloatingActionButton(
            onClick = { creating = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = "Новый плейлист")
        }
    }

    if (creating) {
        NamePlaylistDialog(
            onDismiss = { creating = false },
            onConfirm = {
                vm.createPlaylist(it)
                creating = false
            },
        )
    }
}

@Composable
private fun PlaylistRow(playlist: PlaylistSummary, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.PlaylistPlay, contentDescription = null)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = playlist.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "${playlist.trackCount} треков",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NamePlaylistDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый плейлист") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text("Создать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}