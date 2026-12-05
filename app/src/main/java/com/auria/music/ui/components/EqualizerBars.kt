package com.auria.music.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

/**
 * Three-bar "now playing" indicator. When [animating] is false (paused) the bars
 * freeze at fixed heights and no animation runs at all.
 */
@Composable
fun EqualizerBars(
    modifier: Modifier = Modifier,
    animating: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    if (animating) {
        AnimatedBars(modifier, color)
    } else {
        Canvas(modifier = modifier.size(width = 18.dp, height = 16.dp)) {
            drawBars(0.35f, 0.6f, 0.45f, color)
        }
    }
}

@Composable
private fun AnimatedBars(modifier: Modifier, color: Color) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    val bar1 = transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar1",
    )
    val bar2 = transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(560, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar2",
    )
    val bar3 = transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bar3",
    )
    Canvas(modifier = modifier.size(width = 18.dp, height = 16.dp)) {
        drawBars(bar1.value, bar2.value, bar3.value, color)
    }
}

private fun DrawScope.drawBars(h1: Float, h2: Float, h3: Float, color: Color) {
    // Three bars and two gaps, each one fifth of the width.
    val barWidth = size.width / 5f
    val heights = floatArrayOf(h1, h2, h3)
    for (i in 0 until 3) {
        val height = size.height * heights[i]
        drawRoundRect(
            color = color,
            topLeft = Offset(x = i * 2f * barWidth, y = size.height - height),
            size = Size(barWidth, height),
            cornerRadius = CornerRadius(barWidth / 2f),
        )
    }
}
