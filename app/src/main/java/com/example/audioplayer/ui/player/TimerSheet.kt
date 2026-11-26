package com.example.audioplayer.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.consume
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audioplayer.player.PlaybackManager
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MAX_MINUTES = 120

private val SheetBg = Color(0xFF0B0C0F)
private val CardBg = Color(0xFF181B22)
private val TrackColor = Color(0xFF22252D)
private val TickColor = Color(0xFF3A3E49)
private val AccentColor = Color(0xFFC9CCD8)
private val MutedText = Color(0xFF7D8290)
private val BrightText = Color(0xFFE8EAF0)

private data class Preset(val label: String, val minutes: Int)

private val presets = listOf(
    Preset("5m", 5),
    Preset("10m", 10),
    Preset("15m", 15),
    Preset("30m", 30),
    Preset("45m", 45),
    Preset("1h", 60),
    Preset("1h 30m", 90)
)

/**
 * Таймер сна: лист снизу. Закрывается кнопкой «свернуть» (стрелка вниз) или свайпом вниз
 * за шапку. Кнопки «Отмена» и «Запустить» идут сразу под настройками, без пустоты внизу.
 */
@Composable
fun SleepTimerSheet(playback: PlaybackManager, onDismiss: () -> Unit) {
    var minutesF by remember { mutableFloatStateOf(15f) }
    var finishCurrent by remember { mutableStateOf(false) }
    var fadeOut by remember { mutableStateOf(true) }
    var pickerOpen by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val offsetY = remember { Animatable(0f) }
    val closeThreshold = with(density) { 120.dp.toPx() }
    val hiddenPx = with(density) { 900.dp.toPx() }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    fun animatedDismiss() {
        scope.launch {
            offsetY.animateTo(hiddenPx, closeSpring)
            currentOnDismiss()
        }
    }

    val minutes = minutesF.roundToInt().coerceIn(0, MAX_MINUTES)

    Dialog(
        onDismissRequest = { animatedDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = offsetY.value },
                color = SheetBg,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Шапка: за неё можно свайпнуть вниз, чтобы закрыть таймер
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalDragTracker(scope, offsetY) { distance, velocity ->
                                if (distance > closeThreshold || velocity > 900f) {
                                    offsetY.animateTo(hiddenPx, closeSpring, velocity)
                                    currentOnDismiss()
                                } else {
                                    offsetY.animateTo(0f, springBack, velocity)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .size(width = 36.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(TickColor)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ВОСПРОИЗВЕДЕНИЕ",
                                    fontSize = 11.sp,
                                    letterSpacing = 1.5.sp,
                                    color = MutedText
                                )
                                Text(
                                    text = "Таймер сна",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BrightText
                                )
                            }
                            IconButton(onClick = { animatedDismiss() }) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Свернуть",
                                    tint = AccentColor
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(CardBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bedtime,
                                    contentDescription = null,
                                    tint = AccentColor
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    SleepDial(
                        minutes = minutesF,
                        onChange = { minutesF = it },
                        onCenterTap = { pickerOpen = true }
                    )

                    val finishAt = LocalTime.now()
                        .plusMinutes(minutes.toLong())
                        .format(DateTimeFormatter.ofPattern("HH:mm"))
                    Text(
                        text = "ОСТАНОВИТСЯ В $finishAt",
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                        color = MutedText
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.take(6).forEach { p ->
                            PresetChip(
                                label = p.label,
                                selected = minutes == p.minutes,
                                modifier = Modifier.weight(1f)
                            ) { minutesF = p.minutes.toFloat() }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val last = presets.last()
                        PresetChip(
                            label = last.label,
                            selected = minutes == last.minutes,
                            modifier = Modifier.width(96.dp)
                        ) { minutesF = last.minutes.toFloat() }
                    }

                    Spacer(Modifier.height(16.dp))

                    SettingRow(
                        icon = Icons.Filled.MusicNote,
                        title = "Доиграть текущий трек",
                        subtitle = "Не обрывать трек на середине",
                        checked = finishCurrent,
                        onCheckedChange = { finishCurrent = it }
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingRow(
                        icon = Icons.Filled.VolumeUp,
                        title = "Затухание",
                        subtitle = "Последние 10 сек",
                        checked = fadeOut,
                        onCheckedChange = { fadeOut = it }
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActionButton(
                            text = "Отмена",
                            filled = false,
                            enabled = true,
                            modifier = Modifier.weight(1f),
                            onClick = { animatedDismiss() }
                        )
                        ActionButton(
                            text = "Запустить",
                            filled = true,
                            enabled = minutes > 0,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                playback.setSleepTimer(minutes, finishCurrent)
                                animatedDismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    if (pickerOpen) {
        MinutePickerDialog(
            initial = minutes,
            onConfirm = {
                minutesF = it.toFloat()
                pickerOpen = false
            },
            onDismiss = { pickerOpen = false }
        )
    }
}

@Composable
private fun SleepDial(
    minutes: Float,
    onChange: (Float) -> Unit,
    onCenterTap: () -> Unit
) {
    val density = LocalDensity.current
    val boxSize = 280.dp
    val centerPx = with(density) { (boxSize / 2).toPx() }

    val minutesState by rememberUpdatedState(minutes)
    val onChangeState by rememberUpdatedState(onChange)
    val lastAngle = remember { mutableFloatStateOf(0f) }

    fun angleOf(p: Offset): Float {
        val dx = (p.x - centerPx).toDouble()
        val dy = (p.y - centerPx).toDouble()
        val deg = Math.toDegrees(atan2(dx, -dy))
        return ((deg + 360.0) % 360.0).toFloat()
    }

    val total = minutes.roundToInt().coerceIn(0, MAX_MINUTES)
    val hours = total / 60
    val mins = total % 60
    val bigText: String
    val unitText: String
    when {
        total >= 60 && mins == 0 -> { bigText = "$hours"; unitText = "ч" }
        total >= 60 -> { bigText = "$hours:${mins.toString().padStart(2, '0')}"; unitText = "ч : мин" }
        else -> { bigText = "$total"; unitText = "мин" }
    }

    Box(
        modifier = Modifier
            .size(boxSize)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { p -> lastAngle.floatValue = angleOf(p) },
                    onDrag = { change, _ ->
                        val a = angleOf(change.position)
                        var d = a - lastAngle.floatValue
                        if (d > 180f) d -= 360f
                        if (d < -180f) d += 360f
                        lastAngle.floatValue = a
                        val next = (minutesState + d / 360f * MAX_MINUTES)
                            .coerceIn(0f, MAX_MINUTES.toFloat())
                        onChangeState(next)
                        change.consume()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val ringR = 100.dp.toPx()
            val strokeW = 10.dp.toPx()

            drawCircle(
                color = TrackColor,
                radius = ringR,
                center = c,
                style = Stroke(width = strokeW)
            )

            // 120 делений: 1 деление = 1 минута, каждое 5-е длиннее
            for (i in 0 until 120) {
                val rad = Math.toRadians(i * 3.0)
                val isLong = i % 5 == 0
                val r1 = if (isLong) 110.dp.toPx() else 113.dp.toPx()
                val r2 = 118.dp.toPx()
                val sinR = sin(rad).toFloat()
                val cosR = cos(rad).toFloat()
                drawLine(
                    color = TickColor,
                    start = Offset(c.x + r1 * sinR, c.y - r1 * cosR),
                    end = Offset(c.x + r2 * sinR, c.y - r2 * cosR),
                    strokeWidth = if (isLong) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val sweep = total / MAX_MINUTES.toFloat() * 360f
            if (sweep > 0f) {
                drawArc(
                    color = AccentColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(c.x - ringR, c.y - ringR),
                    size = Size(ringR * 2, ringR * 2),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            val knobRad = Math.toRadians(sweep.toDouble())
            val knob = Offset(
                c.x + ringR * sin(knobRad).toFloat(),
                c.y - ringR * cos(knobRad).toFloat()
            )
            drawCircle(color = AccentColor, radius = 12.dp.toPx(), center = knob)
            drawCircle(color = SheetBg, radius = 4.dp.toPx(), center = knob)
        }

        // Подписи делений
        val labels = listOf(
            "15" to 15, "30" to 30, "45" to 45,
            "1h" to 60, "1h30" to 90, "2h" to 120
        )
        labels.forEach { (text, value) ->
            val deg = Math.toRadians(value / 120.0 * 360.0)
            val r = 132.dp
            Box(
                modifier = Modifier
                    .offset(
                        x = r * sin(deg).toFloat(),
                        y = -(r * cos(deg).toFloat())
                    )
                    .size(width = 36.dp, height = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = text, fontSize = 11.sp, color = MutedText)
            }
        }

        // Крупное число в центре: нажатие открывает ввод точного значения
        Column(
            modifier = Modifier.clickable(onClick = onCenterTap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = bigText,
                fontSize = 64.sp,
                fontWeight = FontWeight.Medium,
                color = BrightText
            )
            Text(
                text = unitText,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                color = MutedText
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (selected) AccentColor else CardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) SheetBg else MutedText,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(TrackColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AccentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = BrightText
            )
            Text(text = subtitle, fontSize = 13.sp, color = MutedText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SheetBg,
                checkedTrackColor = AccentColor,
                uncheckedThumbColor = MutedText,
                uncheckedTrackColor = TrackColor,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    filled: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (filled) AccentColor.copy(alpha = if (enabled) 1f else 0.35f) else CardBg
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (filled) SheetBg else BrightText
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinutePickerDialog(
    initial: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableFloatStateOf(initial.coerceAtLeast(1).toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text("Минуты", color = BrightText) },
        text = {
            Column {
                Text(
                    text = "${value.roundToInt()} мин",
                    fontSize = 28.sp,
                    color = BrightText
                )
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 1f..MAX_MINUTES.toFloat(),
                    steps = MAX_MINUTES - 2
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.roundToInt()) }) {
                Text("Готово", color = AccentColor)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = MutedText)
            }
        }
    )
}