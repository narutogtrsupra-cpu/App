package com.auria.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.auria.music.ui.theme.Spacing

/**
 * Animated loading shimmer. The animation value is read only while drawing, so a
 * shimmering list does not recompose on every frame.
 */
@Composable
fun Modifier.shimmer(): Modifier {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerProgress",
    )
    return this.drawBehind {
        val width = size.width.coerceAtLeast(1f)
        val startX = -width + 2f * width * progress.value
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(startX, 0f),
                end = Offset(startX + width, 0f),
            ),
        )
    }
}

/** A rounded placeholder block. Give it a size through [modifier]. */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.small,
) {
    Box(modifier = modifier.clip(shape).shimmer())
}

/** Placeholder matching MediaCard (square artwork + two text lines). */
@Composable
fun SkeletonMediaCard(
    modifier: Modifier = Modifier,
    cardSize: Dp = 148.dp,
) {
    Column(modifier = modifier.width(cardSize)) {
        SkeletonBox(Modifier.size(cardSize), MaterialTheme.shapes.medium)
        Spacer(Modifier.height(Spacing.sm))
        SkeletonBox(Modifier.fillMaxWidth(0.8f).height(14.dp))
        Spacer(Modifier.height(Spacing.xs))
        SkeletonBox(Modifier.fillMaxWidth(0.5f).height(12.dp))
    }
}

/** Placeholder matching TrackRow. */
@Composable
fun SkeletonTrackRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(Modifier.size(52.dp), MaterialTheme.shapes.small)
        Spacer(Modifier.width(Spacing.md))
        Column(modifier = Modifier.weight(1f)) {
            SkeletonBox(Modifier.fillMaxWidth(0.6f).height(14.dp))
            Spacer(Modifier.height(Spacing.xs))
            SkeletonBox(Modifier.fillMaxWidth(0.35f).height(12.dp))
        }
    }
}
