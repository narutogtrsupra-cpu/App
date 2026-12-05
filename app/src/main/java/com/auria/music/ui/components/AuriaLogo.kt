package com.auria.music.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auria.music.ui.theme.auria

/**
 * The Auria logo: an open ring (a sound wave that has not closed yet) with a play
 * triangle inside, filled with the accent gradient.
 *
 * @param progress draw progress from 0f to 1f, read during drawing only, so animating
 * it (splash screen, loading) never recomposes this composable.
 */
@Composable
fun AuriaLogo(
    modifier: Modifier = Modifier,
    logoSize: Dp = 96.dp,
    progress: () -> Float = { 1f },
) {
    val extras = MaterialTheme.auria
    Canvas(modifier = modifier.size(logoSize)) {
        val p = progress().coerceIn(0f, 1f)
        val stroke = size.minDimension * 0.09f
        val inset = stroke / 2f
        val brush = Brush.linearGradient(
            colors = listOf(extras.accent, extras.accentEnd),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )

        drawArc(
            brush = brush,
            startAngle = 140f,
            sweepAngle = 280f * p,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )

        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.2f
        val triangle = Path().apply {
            moveTo(cx - r * 0.6f, cy - r)
            lineTo(cx - r * 0.6f, cy + r)
            lineTo(cx + r * 0.95f, cy)
            close()
        }
        drawPath(path = triangle, brush = brush, alpha = p)
    }
}

/** Branded loading indicator: the logo draws itself repeatedly while gently pulsing. */
@Composable
fun AuriaLoading(
    modifier: Modifier = Modifier,
    logoSize: Dp = 56.dp,
) {
    val transition = rememberInfiniteTransition(label = "loading")
    val scale = transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loadingScale",
    )
    val sweep = transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loadingSweep",
    )
    AuriaLogo(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        logoSize = logoSize,
        progress = { sweep.value },
    )
}
