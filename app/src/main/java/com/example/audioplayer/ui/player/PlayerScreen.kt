package com.example.audioplayer.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.audioplayer.data.local.AppDatabase
import com.example.audioplayer.data.local.TrackEntity
import com.example.audioplayer.player.PlaybackManager
import com.example.audioplayer.ui.library.LibraryViewModel
import kotlinx.coroutines.flow.flowOf

private val BgTop = Color(0xFF23262D)
private val BgBottom = Color(0xFF1B1D22)

@Composable
fun PlayerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val player = remember { PlaybackManager.get(context) }
    val state by player.state.collectAsState()
    val libraryVm: LibraryViewModel = viewModel()

    val dao = remember { AppDatabase.get(context).trackDao() }
    val trackId = state.mediaId?.toLongOrNull()
    val track by remember(trackId) {
        if (trackId == null) flowOf(null) else dao.observeById(trackId)
    }.collectAsState(initial = null)

    var dragValue by remember { mutableStateOf<Float?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Свернуть", tint = Color.White)
            }
        }

        AsyncImage(
            model = state.artworkUri?.takeIf { it.isNotBlank() },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF111214)),
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = state.title,
            color = Color(0xFFF2F3F7),
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = state.artist,
            color = Color(0xFF9AA0AE),
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(16.dp))

        TransportRow(
            isPlaying = state.isPlaying,
            repeatMode = state.repeatMode,
            shuffle = state.shuffle,
            onTogglePlay = { player.togglePlayPause() },
            onPrev = { player.previous() },
            onNext = { player.next() },
            onRepeat = { player.cycleRepeat() },
            onShuffle = { player.toggleShuffle() },
        )

        Spacer(Modifier.height(12.dp))

        SeekBar(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            onSeek = { player.seekTo(it) },
            onDragChange = {},
            dragValue = dragValue,
            onDragValue = { dragValue = it },
        )

        Spacer(Modifier.height(8.dp))

        track?.let { t ->
            Text(
                text = t.techLine(),
                color = Color(0xFF7D8190),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.weight(1f))

        PlayerActions(
            track = track,
            playback = player,
            onAddToPlaylist = { libraryVm.requestAdd(listOf(it)) },
        )

        Spacer(Modifier.height(8.dp))
    }
}