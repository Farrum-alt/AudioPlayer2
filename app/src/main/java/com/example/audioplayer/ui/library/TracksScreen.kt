package com.example.audioplayer.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Reorder
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audioplayer.data.local.TrackEntity
import com.example.audioplayer.ui.common.MenuAction
import com.example.audioplayer.ui.common.TrackRow
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun TracksTab(vm: LibraryViewModel, modifier: Modifier = Modifier) {
    val tracks by vm.sortedTracks.collectAsState()
    val allTracks by vm.tracks.collectAsState()
    val mode by vm.sortMode.collectAsState()
    var orderOpen by remember { mutableStateOf(false) }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            SortBar(
                mode = mode,
                onSelect = { vm.setSortMode(it) },
                onEditOrder = { orderOpen = true },
            )
        }

        itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
            TrackRow(
                track = track,
                onClick = { vm.playAll(tracks, index) },
                actions = listOf(
                    MenuAction("Добавить в плейлист", Icons.Default.PlaylistAdd) {
                        vm.requestAdd(listOf(track))
                    },
                ),
            )
        }
    }

    if (orderOpen) {
        ManualOrderDialog(
            initial = allTracks,
            onDismiss = { orderOpen = false },
            onSave = {
                vm.saveManualOrder(it)
                orderOpen = false
            },
        )
    }
}

@Composable
private fun SortBar(
    mode: SortMode,
    onSelect: (SortMode) -> Unit,
    onEditOrder: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            FilterChip(
                selected = true,
                onClick = { menuOpen = true },
                label = { Text(mode.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Sort, contentDescription = null) },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                SortMode.entries.forEach { m ->
                    DropdownMenuItem(
                        text = { Text((if (m == mode) "✓  " else "     ") + m.title) },
                        onClick = {
                            menuOpen = false
                            onSelect(m)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (mode == SortMode.CUSTOM) {
            TextButton(onClick = onEditOrder) {
                Icon(Icons.Default.Reorder, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Порядок")
            }
        }
    }
}

/** Отдельное окно, где можно перетаскивать треки и сохранить новый порядок. */
@Composable
private fun ManualOrderDialog(
    initial: List<TrackEntity>,
    onDismiss: () -> Unit,
    onSave: (List<TrackEntity>) -> Unit,
) {
    val draft = remember { mutableStateListOf<TrackEntity>().apply { addAll(initial) } }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        draft.add(to.index, draft.removeAt(from.index))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    Spacer(Modifier.weight(1f))
                    Text("Порядок треков", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { onSave(draft.toList()) },
                        shape = RoundedCornerShape(50),
                    ) { Text("Сохранить") }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                ) {
                    itemsIndexed(draft, key = { _, t -> t.id }) { _, track ->
                        ReorderableItem(reorderState, key = track.id) { dragging ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Text(
                                        text = track.artist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Перетащить",
                                    modifier = Modifier
                                        .draggableHandle()
                                        .padding(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}