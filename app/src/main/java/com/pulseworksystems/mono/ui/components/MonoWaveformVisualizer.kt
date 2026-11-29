package com.pulseworksystems.mono.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulseworksystems.mono.ui.theme.PureWhite
import kotlin.random.Random

@Composable
fun MonoWaveformVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 28,
    height: Dp = 48.dp,
    activeColor: Color = PureWhite,
    inactiveColor: Color = Color(0xFF333333)
) {
    val animatables = remember(barCount) {
        List(barCount) { Animatable(0.2f) }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            animatables.forEachIndexed { index, animatable ->
                val target = Random.nextFloat().coerceIn(0.25f, 1.0f)
                val duration = Random.nextInt(250, 600)
                animatable.animateTo(
                    targetValue = target,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = duration, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
        } else {
            animatables.forEach { animatable ->
                animatable.animateTo(0.15f, animationSpec = tween(300))
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val width = size.width
        val canvasHeight = size.height
        val totalSpacing = width * 0.3f
        val totalBarWidth = width - totalSpacing
        val barWidth = totalBarWidth / barCount
        val spacing = totalSpacing / (barCount + 1)

        for (i in 0 until barCount) {
            val factor = animatables[i].value
            val barHeight = canvasHeight * factor
            val x = spacing + i * (barWidth + spacing)
            val y = (canvasHeight - barHeight) / 2f

            drawRoundRect(
                color = if (isPlaying) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
