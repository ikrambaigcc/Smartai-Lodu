package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.Emerald400
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val startOffset: Float,
    val speed: Float,
    val sway: Float,
    val widthDp: Float,
    val heightDp: Float,
    val spinSpeed: Float,
    val color: Color
)

@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier) {
    val palette = listOf(LudoRed, Emerald400, LudoYellow, LudoBlue, Color(0xFFFFFFFF))
    val pieces = remember {
        val rng = Random(42)
        List(58) {
            ConfettiPiece(
                xFraction = rng.nextFloat(),
                startOffset = rng.nextFloat(),
                speed = 0.7f + rng.nextFloat() * 0.9f,
                sway = 18f + rng.nextFloat() * 34f,
                widthDp = 6f + rng.nextFloat() * 7f,
                heightDp = 10f + rng.nextFloat() * 10f,
                spinSpeed = 160f + rng.nextFloat() * 280f,
                color = palette[rng.nextInt(palette.size)]
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti_loop")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_tick"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        pieces.forEach { p ->
            val progress = (tick * p.speed + p.startOffset) % 1f
            val y = -40f + progress * (h + 80f)
            val x = p.xFraction * w + sin(progress * 6.28f * 2f) * p.sway
            val deg = progress * p.spinSpeed
            rotate(degrees = deg, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = 0.9f),
                    topLeft = Offset(x - p.widthDp, y - p.heightDp / 2f),
                    size = Size(p.widthDp * 2f, p.heightDp)
                )
            }
        }
    }
}
