package com.example.audioplayer.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.example.audioplayer.util.formatClock
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size

/** Слайдер с таймкодами: 00:01 слева, 04:27 справа. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    onDragChange: (Boolean) -> Unit,
    dragValue: Float?,
    onDragValue: (Float?) -> Unit,
) {
    val duration = durationMs.coerceAtLeast(1L)
    val progress = dragValue ?: (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val shown = (progress * duration).toLong()

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = progress,
            onValueChange = { onDragValue(it) },
            onValueChangeFinished = {
                dragValue?.let { onSeek((it * duration).toLong()) }
                onDragValue(null)
            },
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFD6D9E3),
                activeTrackColor = Color(0xFFD6D9E3),
                inactiveTrackColor = Color(0xFF3A3D46),
            ),
            thumb = {
                Box(Modifier.size(12.dp).background(Color(0xFFD6D9E3), CircleShape))
            },
            track = { sliderState ->
                Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0xFF3A3D46), CircleShape)) {
                    Box(
                        Modifier
                            .fillMaxWidth(sliderState.value.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(Color(0xFFD6D9E3), CircleShape)
                    )
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatClock(shown), color = Color(0xFFE6E8EE), fontSize = 14.sp)
            Text(formatClock(durationMs), color = Color(0xFFE6E8EE), fontSize = 14.sp)
        }
    }
}

/** Ряд: повтор · назад · play/pause · вперёд · shuffle. */
@Composable
fun TransportRow(
    isPlaying: Boolean,
    repeatMode: Int,
    shuffle: Boolean,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
    onShuffle: () -> Unit,
) {
    val muted = Color(0xFF7D8190)
    val active = Color(0xFFE6E8EE)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onRepeat) {
            Icon(
                imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne
                else Icons.Default.Repeat,
                contentDescription = "Повтор",
                tint = if (repeatMode != Player.REPEAT_MODE_OFF) active else muted,
                modifier = Modifier.size(28.dp),
            )
        }
        IconButton(onClick = onPrev) {
            Icon(Icons.Default.SkipPrevious, contentDescription = "Назад",
                tint = active, modifier = Modifier.size(36.dp))
        }
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(Color(0xFFC5C8D6), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(88.dp)) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Играть",
                    tint = Color(0xFF1B1D22),
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        IconButton(onClick = onNext) {
            Icon(Icons.Default.SkipNext, contentDescription = "Вперёд",
                tint = active, modifier = Modifier.size(36.dp))
        }
        IconButton(onClick = onShuffle) {
            Icon(Icons.Default.Shuffle, contentDescription = "Перемешать",
                tint = if (shuffle) active else muted, modifier = Modifier.size(28.dp))
        }
    }
}