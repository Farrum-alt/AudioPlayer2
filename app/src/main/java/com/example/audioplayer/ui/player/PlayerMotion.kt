package com.example.audioplayer.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity

private val PlayerBg = Color(0xFF0B0C0F)

// Пружины: открытие мягко доезжает с небольшим «дыханием», закрытие без отскока.
internal val openSpring = spring<Float>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
internal val closeSpring = spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)
internal val springBack = spring<Float>(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)

/**
 * Полноэкранный плеер, который раскрывается из мини-плеера (origin = границы обложки мини-плеера
 * в координатах корня). Свайп вниз двигает плеер за пальцем и сворачивает его в мини-плеер,
 * если протянули больше 20% высоты или отпустили с достаточной скоростью.
 *
 * open     — показан ли плеер (ставится из AppRoot, например при нажатии на трек)
 * onClosed — вызывается после завершения анимации сворачивания; сюда ставим open = false
 * content  — сам экран плеера; collapse передаём в кнопку «свернуть»
 */
@Composable
fun ExpandingPlayerHost(
    open: Boolean,
    origin: Rect?,
    onClosed: () -> Unit,
    content: @Composable (collapse: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var mounted by remember { mutableStateOf(false) }
    val currentOnClosed by rememberUpdatedState(onClosed)

    suspend fun close(velocity: Float) {
        coroutineScope {
            launch { dragY.animateTo(0f, closeSpring) }
            launch { progress.animateTo(0f, closeSpring, velocity) }
        }
        mounted = false
        currentOnClosed()
    }

    val collapse: () -> Unit = { scope.launch { close(0f) } }

    LaunchedEffect(open) {
        if (open) {
            mounted = true
            progress.animateTo(1f, openSpring)
        } else if (mounted) {
            close(0f)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (!mounted) return@BoxWithConstraints

        val fullW = constraints.maxWidth.toFloat()
        val fullH = constraints.maxHeight.toFloat()
        val from = origin ?: Rect(0f, fullH - fullW * 0.2f, fullW * 0.2f, fullH)

        val dragFactor = (1f - dragY.value / (fullH * 0.6f)).coerceIn(0f, 1f)
        val eff = (progress.value * dragFactor).coerceIn(0f, 1f)

        val startScale = (from.width / fullW).coerceIn(0.05f, 1f)
        val scale = lerp(startScale, 1f, eff)
        val tx = lerp(from.left, 0f, eff)
        val ty = lerp(from.top, 0f, eff) + dragY.value
        val density = LocalDensity.current
        val radius = (1f - eff) * with(density) { 16.dp.toPx() }
        val contentAlpha = lerp(0.25f, 1f, eff)

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = tx
                    translationY = ty
                    transformOrigin = TransformOrigin(0f, 0f)
                    alpha = contentAlpha
                    shape = RoundedCornerShape(CornerSize(radius))
                    clip = radius > 0.5f
                }
                .background(PlayerBg)
                .verticalDragTracker(scope, dragY) { distance, velocity ->
                    if (distance > fullH * 0.2f || velocity > 900f) {
                        close(velocity)
                    } else {
                        dragY.animateTo(0f, springBack, velocity)
                    }
                }
        ) {
            content(collapse)
        }
    }
}

/**
 * Перетаскивание вниз по вертикали: offset следует за пальцем (только вниз, не уходит вверх),
 * при отпускании вызывается onRelease(смещение, скорость px/с).
 */
fun Modifier.verticalDragTracker(
    scope: CoroutineScope,
    offset: Animatable<Float, AnimationVector1D>,
    onRelease: suspend (distance: Float, velocity: Float) -> Unit
): Modifier = pointerInput(Unit) {
    var velocity = 0f
    var lastNs = 0L
    detectVerticalDragGestures(
        onDragStart = {
            velocity = 0f
            lastNs = System.nanoTime()
        },
        onDragEnd = { scope.launch { onRelease(offset.value, velocity) } },
        onDragCancel = { scope.launch { onRelease(offset.value, 0f) } },
        onVerticalDrag = { change, dy ->
            change.consume()
            val now = System.nanoTime()
            val dt = (now - lastNs).coerceAtLeast(1L) / 1_000_000_000f
            velocity = dy / dt
            lastNs = now
            val next = (offset.value + dy).coerceAtLeast(0f)
            scope.launch { offset.snapTo(next) }
        }
    )
}