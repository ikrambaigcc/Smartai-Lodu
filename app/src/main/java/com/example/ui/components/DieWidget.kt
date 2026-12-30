package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PlayerColor
import kotlin.math.sin

@Composable
fun DieWidget(
    face: Int,
    accentColor: PlayerColor,
    enabled: Boolean,
    rolling: Boolean,
    onRoll: () -> Unit,
    size: Dp = 68.dp,
    isSpent: Boolean = false,
    testTag: String = "dice_roll_button",
    modifier: Modifier = Modifier
) {
    val shakeTransition = rememberInfiniteTransition(label = "die_shake")
    val shakePhase by shakeTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 190, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "die_shake_phase"
    )

    val idlePulse by shakeTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "die_idle_pulse"
    )

    val rotation by animateFloatAsState(
        targetValue = if (rolling) 360f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "die_spin"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            rolling -> 1.14f
            enabled -> 1.02f + idlePulse * 0.05f
            isSpent -> 0.86f
            else -> 0.94f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "die_scale"
    )

    val shakeX = if (rolling) sin(shakePhase * 2f) * 9f else 0f
    val shakeY = if (rolling) sin(shakePhase * 3f) * 6f else 0f
    val tilt = if (rolling) sin(shakePhase) * 14f else 0f

    val ringColor = if (enabled) accentColor.primaryColor else MaterialTheme.colorScheme.outline
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationX = shakeX
                translationY = shakeY
                rotationZ = rotation + tilt
                scaleX = scale
                scaleY = scale
                alpha = if (isSpent) 0.42f else 1f
            }
            .shadow(
                elevation = if (enabled) 12.dp else 3.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = accentColor.primaryColor,
                spotColor = accentColor.primaryColor
            )
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFEFF4F1), Color(0xFFDCE5DF))
                )
            )
            .border(
                width = if (enabled) 3.dp else 1.5.dp,
                color = ringColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onRoll
            )
            .testTag(testTag)
            .semantics {
                contentDescription = when {
                    isSpent -> "Used die showing $face"
                    enabled -> "Roll dice. Current face $face"
                    else -> "Dice showing $face"
                }
            }
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val r = w * 0.115f
            val pipColor = if (face == 6) accentColor.primaryColor else Color(0xFF14211C)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.65f),
                topLeft = Offset(2f, 2f),
                size = androidx.compose.ui.geometry.Size(w - 4f, h * 0.44f),
                cornerRadius = CornerRadius(w * 0.2f, w * 0.2f)
            )

            val left = w * 0.24f
            val mid = w * 0.50f
            val right = w * 0.76f
            val top = h * 0.24f
            val bottom = h * 0.76f

            val pips: List<Offset> = when (face.coerceIn(1, 6)) {
                1 -> listOf(Offset(mid, mid))
                2 -> listOf(Offset(left, top), Offset(right, bottom))
                3 -> listOf(Offset(left, top), Offset(mid, mid), Offset(right, bottom))
                4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
                5 -> listOf(
                    Offset(left, top), Offset(right, top),
                    Offset(mid, mid),
                    Offset(left, bottom), Offset(right, bottom)
                )
                else -> listOf(
                    Offset(left, top), Offset(right, top),
                    Offset(left, mid), Offset(right, mid),
                    Offset(left, bottom), Offset(right, bottom)
                )
            }

            pips.forEach { pt ->
                drawCircle(
                    color = Color.Black.copy(alpha = 0.18f),
                    radius = r * 1.05f,
                    center = Offset(pt.x, pt.y + r * 0.18f)
                )
                drawCircle(
                    color = pipColor,
                    radius = r,
                    center = pt
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = r * 0.34f,
                    center = Offset(pt.x - r * 0.24f, pt.y - r * 0.24f)
                )
            }
        }
    }
}
