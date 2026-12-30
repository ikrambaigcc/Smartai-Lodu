package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.engine.LudoBoardLayout
import com.example.model.AiCoachAdvice
import com.example.model.GameState
import com.example.model.PlayerColor
import com.example.model.TurnPhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderedTokenPos(
    val seatIndex: Int,
    val tokenId: Int,
    val color: PlayerColor,
    val gridX: Float,
    val gridY: Float,
    val isMovable: Boolean,
    val isCoachRecommended: Boolean,
    val scaleFactor: Float,
    val isHome: Boolean
)

/**
 * High-visibility, rotatable 15x15 International Ludo board Canvas.
 * Features oversized glossy pawns with crisp borders & drop shadows,
 * fanned/offset stacked tokens, animated pulse rings on legal moves,
 * and inverse-rotation hit-testing so taps stay pinpoint accurate at 0/90/180/270°.
 */
@Composable
fun LudoBoardCanvas(
    gameState: GameState,
    rotationDegrees: Float,
    darkTheme: Boolean,
    boardScale: Float = 1.0f,
    tokenScale: Float = 1.2f,
    showMoveHints: Boolean = true,
    coachAdvice: AiCoachAdvice? = null,
    showCoachHighlight: Boolean = true,
    showRiskRadar: Boolean = true,
    pendingConfirmTokenKey: String? = null,
    onTokenTap: (seatIndex: Int, tokenId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedRotation by animateFloatAsState(
        targetValue = rotationDegrees,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "board_rotation"
    )
    val clampedBoardScale = boardScale.coerceIn(0.80f, 1.0f)
    val clampedTokenScale = tokenScale.coerceIn(0.95f, 1.38f)

    val pulseTransition = rememberInfiniteTransition(label = "movable_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )

    val latestRendered = remember { mutableStateOf<List<RenderedTokenPos>>(emptyList()) }
    val isHumanMovePhase = gameState.phase == TurnPhase.WAIT_MOVE && gameState.activePlayer?.isAi == false
    val legalSet = remember(gameState.legalMoves, gameState.phase, gameState.currentTurnIndex) {
        if (isHumanMovePhase) {
            gameState.legalMoves.map { "${it.seatIndex}_${it.tokenId}" }.toSet()
        } else emptySet()
    }
    val coachTokenKey = if (showCoachHighlight && isHumanMovePhase && coachAdvice != null) {
        "${coachAdvice.seatIndex}_${coachAdvice.tokenId}"
    } else null

    val boardFrameColor = if (darkTheme) Color(0xFF1F3047) else Color(0xFFDAE5DC)
    val trackTileColor = if (darkTheme) Color(0xFF17243A) else Color(0xFFFBFCF9)
    val trackGridLine = if (darkTheme) Color(0xFF314461) else Color(0xFFCBD6CC)
    val safeStarTint = if (darkTheme) Color(0xFF0E4B3A) else Color(0xFFD1FAE5)
    val starIconColor = if (darkTheme) Color(0xFF34D399) else Color(0xFF059669)
    val yardInnerBg = if (darkTheme) Color(0xFF0F192A) else Color(0xFFFFFFFF)

    Box(
        modifier = modifier
            .fillMaxWidth(clampedBoardScale)
            .aspectRatio(1f)
            .shadow(12.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(boardFrameColor)
            .border(3.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            .padding(6.dp)
            .testTag("ludo_board_canvas")
            .semantics { contentDescription = "Interactive Ludo game board" }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .pointerInput(animatedRotation, legalSet, gameState.players) {
                    detectTapGestures { tapOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val cell = minOf(w, h) / LudoBoardLayout.GRID_SIZE
                        val cx = w / 2f
                        val cy = h / 2f

                        // Inverse rotate tap back into unrotated board space
                        val rad = (-animatedRotation * PI / 180.0)
                        val dx = tapOffset.x - cx
                        val dy = tapOffset.y - cy
                        val ux = (dx * cos(rad) - dy * sin(rad) + cx).toFloat()
                        val uy = (dx * sin(rad) + dy * cos(rad) + cy).toFloat()

                        val tapGridX = ux / cell
                        val tapGridY = uy / cell

                        val rendered = latestRendered.value
                        // First check movable tokens with generous oversized hit radius
                        val movableHit = rendered
                            .filter { it.isMovable }
                            .minByOrNull { hypot(tapGridX - it.gridX, tapGridY - it.gridY) }
                            ?.takeIf { hypot(tapGridX - it.gridX, tapGridY - it.gridY) <= 0.92f }

                        if (movableHit != null) {
                            onTokenTap(movableHit.seatIndex, movableHit.tokenId)
                        } else {
                            // Fallback to nearest token if within tile radius
                            val anyHit = rendered
                                .minByOrNull { hypot(tapGridX - it.gridX, tapGridY - it.gridY) }
                                ?.takeIf { hypot(tapGridX - it.gridX, tapGridY - it.gridY) <= 0.65f }
                            if (anyHit != null) {
                                onTokenTap(anyHit.seatIndex, anyHit.tokenId)
                            }
                        }
                    }
                }
        ) {
            val boardSide = minOf(size.width, size.height)
            val cell = boardSide / LudoBoardLayout.GRID_SIZE
            val pivot = Offset(size.width / 2f, size.height / 2f)

            rotate(degrees = animatedRotation, pivot = pivot) {
                // Base board surface
                drawRect(
                    color = trackTileColor,
                    topLeft = Offset.Zero,
                    size = Size(boardSide, boardSide)
                )

                // Draw 4 corner 6x6 yards
                drawCornerYard(0f, 0f, cell, PlayerColor.RED, yardInnerBg, darkTheme)
                drawCornerYard(9f * cell, 0f, cell, PlayerColor.GREEN, yardInnerBg, darkTheme)
                drawCornerYard(9f * cell, 9f * cell, cell, PlayerColor.YELLOW, yardInnerBg, darkTheme)
                drawCornerYard(0f, 9f * cell, cell, PlayerColor.BLUE, yardInnerBg, darkTheme)

                // Draw outer 52-square track
                LudoBoardLayout.MAIN_TRACK.forEachIndexed { globalIdx, coord ->
                    val left = coord.col * cell
                    val top = coord.row * cell
                    val startColor = PlayerColor.entries.firstOrNull { it.startIndex == globalIdx }
                    val isStar = LudoBoardLayout.isStarGlobalIndex(globalIdx)

                    val tileFill = when {
                        startColor != null -> startColor.primaryColor.copy(alpha = if (darkTheme) 0.42f else 0.28f)
                        isStar -> safeStarTint
                        else -> trackTileColor
                    }

                    drawRect(
                        color = tileFill,
                        topLeft = Offset(left, top),
                        size = Size(cell, cell)
                    )
                    drawRect(
                        color = trackGridLine,
                        topLeft = Offset(left, top),
                        size = Size(cell, cell),
                        style = Stroke(width = 1.2f)
                    )

                    if (isStar) {
                        drawStarIcon(
                            center = Offset(left + cell / 2f, top + cell / 2f),
                            outerRadius = cell * 0.34f,
                            color = starIconColor
                        )
                    } else if (startColor != null) {
                        // Crisp directional arrow/star marker on start squares
                        drawStarIcon(
                            center = Offset(left + cell / 2f, top + cell / 2f),
                            outerRadius = cell * 0.29f,
                            color = startColor.primaryColor.copy(alpha = 0.85f)
                        )
                    }

                    // Risk & Capture Radar: danger badge on threatened main-track cells
                    val threatCount = if (showRiskRadar) gameState.dangerThreats[globalIdx] ?: 0 else 0
                    if (threatCount > 0) {
                        drawRect(
                            color = Color(0xFFEF4444).copy(alpha = 0.14f + pulse * 0.12f),
                            topLeft = Offset(left + 1.5f, top + 1.5f),
                            size = Size(cell - 3f, cell - 3f)
                        )
                        drawRect(
                            color = Color(0xFFDC2626).copy(alpha = 0.65f + pulse * 0.25f),
                            topLeft = Offset(left + 2f, top + 2f),
                            size = Size(cell - 4f, cell - 4f),
                            style = Stroke(width = 2.6f)
                        )
                        val badgeCenter = Offset(left + cell * 0.78f, top + cell * 0.22f)
                        drawCircle(
                            color = if (threatCount >= 2) Color(0xFFB91C1C) else Color(0xFFD97706),
                            radius = cell * 0.17f,
                            center = badgeCenter
                        )
                        drawCircle(
                            color = Color.White,
                            radius = cell * 0.17f,
                            center = badgeCenter,
                            style = Stroke(width = 1.6f)
                        )
                        // Small crisp exclamation mark inside badge
                        drawLine(
                            color = Color.White,
                            start = Offset(badgeCenter.x, badgeCenter.y - cell * 0.09f),
                            end = Offset(badgeCenter.x, badgeCenter.y + cell * 0.02f),
                            strokeWidth = 2.2f
                        )
                        drawCircle(
                            color = Color.White,
                            radius = cell * 0.03f,
                            center = Offset(badgeCenter.x, badgeCenter.y + cell * 0.08f)
                        )
                    }
                }

                // Draw 5-tile colored home lanes
                LudoBoardLayout.HOME_LANES.forEach { (color, coords) ->
                    coords.forEach { coord ->
                        val left = coord.col * cell
                        val top = coord.row * cell
                        drawRect(
                            color = color.primaryColor.copy(alpha = if (darkTheme) 0.78f else 0.86f),
                            topLeft = Offset(left, top),
                            size = Size(cell, cell)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.42f),
                            topLeft = Offset(left, top),
                            size = Size(cell, cell),
                            style = Stroke(width = 1.2f)
                        )
                    }
                }

                // Draw central 3x3 Home triangles
                drawHomeCenter(cell)

                // Compute fanned/offset token positions so stacked pawns stay visible & clickable
                val grouped = mutableMapOf<String, MutableList<Triple<Int, Int, Pair<PlayerColor, Int>>>>()
                val renderedList = mutableListOf<RenderedTokenPos>()

                gameState.players.forEach { player ->
                    player.tokens.forEach { token ->
                        val key = LudoBoardLayout.stackKey(player.color, token.steps)
                        if (key != null) {
                            grouped.getOrPut(key) { mutableListOf() }
                                .add(Triple(player.seatIndex, token.id, Pair(player.color, token.steps)))
                        } else {
                            val (gx, gy) = LudoBoardLayout.tokenGridPosition(player.color, token.id, token.steps)
                            val tokenKey = "${player.seatIndex}_${token.id}"
                            val isMovable = tokenKey in legalSet
                            renderedList += RenderedTokenPos(
                                seatIndex = player.seatIndex,
                                tokenId = token.id,
                                color = player.color,
                                gridX = gx,
                                gridY = gy,
                                isMovable = isMovable,
                                isCoachRecommended = tokenKey == coachTokenKey,
                                scaleFactor = if (token.isHome) 0.66f else 1.06f,
                                isHome = token.isHome
                            )
                        }
                    }
                }

                // Dynamic fan/offset spacing scaled slightly with tokenScale so oversized pawns stay clickable
                val fanBoost = ((clampedTokenScale - 0.95f) * 0.16f).coerceIn(0f, 0.08f)
                grouped.values.forEach { stack ->
                    val count = stack.size
                    val offsets = when (count) {
                        1 -> listOf(0f to 0f)
                        2 -> listOf((-0.24f - fanBoost) to -0.14f, (0.24f + fanBoost) to 0.14f)
                        3 -> listOf((-0.25f - fanBoost) to 0.17f, (0.25f + fanBoost) to 0.17f, 0f to (-0.23f - fanBoost))
                        else -> listOf(
                            (-0.25f - fanBoost) to (-0.24f - fanBoost),
                            (0.25f + fanBoost) to (-0.24f - fanBoost),
                            (-0.25f - fanBoost) to (0.24f + fanBoost),
                            (0.25f + fanBoost) to (0.24f + fanBoost)
                        )
                    }
                    val scale = when (count) {
                        1 -> 1.02f
                        2 -> 0.78f
                        else -> 0.64f
                    }
                    stack.forEachIndexed { idx, (seatIndex, tokenId, colorSteps) ->
                        val (baseX, baseY) = LudoBoardLayout.tokenGridPosition(
                            colorSteps.first,
                            tokenId,
                            colorSteps.second
                        )
                        val off = offsets.getOrElse(idx) {
                            val angle = idx * (2f * PI.toFloat() / count)
                            (cos(angle) * (0.26f + fanBoost)) to (sin(angle) * (0.26f + fanBoost))
                        }
                        val tokenKey = "${seatIndex}_${tokenId}"
                        renderedList += RenderedTokenPos(
                            seatIndex = seatIndex,
                            tokenId = tokenId,
                            color = colorSteps.first,
                            gridX = baseX + off.first,
                            gridY = baseY + off.second,
                            isMovable = tokenKey in legalSet,
                            isCoachRecommended = tokenKey == coachTokenKey,
                            scaleFactor = scale,
                            isHome = false
                        )
                    }
                }

                // Draw destination move hint target tiles when enabled
                if ((showMoveHints || pendingConfirmTokenKey != null) && isHumanMovePhase) {
                    val hintMoves = if (pendingConfirmTokenKey != null) {
                        gameState.legalMoves.filter { "${it.seatIndex}_${it.tokenId}" == pendingConfirmTokenKey }
                    } else {
                        gameState.legalMoves
                    }
                    hintMoves.forEach { move ->
                        val pColor = gameState.players.getOrNull(move.seatIndex)?.color ?: return@forEach
                        val (destX, destY) = LudoBoardLayout.tokenGridPosition(pColor, move.tokenId, move.toSteps)
                        val destCenter = Offset(destX * cell, destY * cell)
                        val isFocused = pendingConfirmTokenKey == "${move.seatIndex}_${move.tokenId}"
                        val isCombo = move.consumedDice.size >= 2
                        val targetColor = when {
                            move.isCapture -> Color(0xFFDC2626)
                            isFocused -> Color(0xFFF59E0B)
                            isCombo -> Color(0xFF0284C7) // Sky-cyan glow for combined Double Dice jump
                            else -> Color(0xFF059669)
                        }
                        drawCircle(
                            color = targetColor.copy(alpha = if (isFocused) 0.36f else 0.20f + pulse * 0.14f),
                            radius = cell * (if (isFocused) 0.56f else if (isCombo) 0.48f else 0.44f),
                            center = destCenter
                        )
                        drawCircle(
                            color = targetColor,
                            radius = cell * (0.34f + pulse * 0.14f),
                            center = destCenter,
                            style = Stroke(width = if (isFocused || isCombo) 4.5f else 3f)
                        )
                        if (gameState.doubleDiceEnabled && isCombo) {
                            drawCircle(
                                color = Color(0xFF38BDF8),
                                radius = cell * 0.11f,
                                center = destCenter
                            )
                        }
                    }
                }

                // Draw non-movable tokens first, then movable, then coach-recommended/selected on top
                val sortedForDraw = renderedList.sortedBy {
                    when {
                        pendingConfirmTokenKey == "${it.seatIndex}_${it.tokenId}" -> 3
                        it.isCoachRecommended -> 2
                        it.isMovable -> 1
                        else -> 0
                    }
                }
                latestRendered.value = sortedForDraw

                sortedForDraw.forEach { tok ->
                    val center = Offset(tok.gridX * cell, tok.gridY * cell)
                    val baseRadius = (cell * 0.40f * tok.scaleFactor * clampedTokenScale)
                        .coerceAtMost(cell * 0.52f)
                    drawOversizedToken(
                        center = center,
                        radius = baseRadius,
                        color = tok.color,
                        isMovable = tok.isMovable,
                        isCoachRecommended = tok.isCoachRecommended,
                        pulse = pulse,
                        isHome = tok.isHome,
                        isLastMoved = gameState.lastMoveTokenKey == "${tok.seatIndex}_${tok.tokenId}",
                        isSelectedForConfirm = pendingConfirmTokenKey == "${tok.seatIndex}_${tok.tokenId}"
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCornerYard(
    left: Float,
    top: Float,
    cell: Float,
    color: PlayerColor,
    innerBg: Color,
    darkTheme: Boolean
) {
    val yardSize = cell * 6f
    drawRect(
        color = color.primaryColor,
        topLeft = Offset(left, top),
        size = Size(yardSize, yardSize)
    )
    val pad = cell * 0.85f
    drawRoundRect(
        color = innerBg,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2, yardSize - pad * 2),
        cornerRadius = CornerRadius(cell * 0.7f, cell * 0.7f)
    )
    // Soft inner frame border
    drawRoundRect(
        color = color.darkBorder.copy(alpha = if (darkTheme) 0.6f else 0.25f),
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2, yardSize - pad * 2),
        cornerRadius = CornerRadius(cell * 0.7f, cell * 0.7f),
        style = Stroke(width = 2.5f)
    )

    // Draw 4 recessed pawn pedestals inside yard
    LudoBoardLayout.YARD_SLOTS[color]?.forEach { (gx, gy) ->
        val center = Offset(gx * cell, gy * cell)
        drawCircle(
            color = color.lightTint.copy(alpha = if (darkTheme) 0.22f else 0.9f),
            radius = cell * 0.62f,
            center = center
        )
        drawCircle(
            color = color.primaryColor,
            radius = cell * 0.62f,
            center = center,
            style = Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawHomeCenter(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val s = 3f * cell
    val cx = left + s / 2f
    val cy = top + s / 2f

    // Red left triangle
    drawPath(
        path = Path().apply {
            moveTo(left, top)
            lineTo(cx, cy)
            lineTo(left, top + s)
            close()
        },
        color = PlayerColor.RED.primaryColor
    )
    // Green top triangle
    drawPath(
        path = Path().apply {
            moveTo(left, top)
            lineTo(left + s, top)
            lineTo(cx, cy)
            close()
        },
        color = PlayerColor.GREEN.primaryColor
    )
    // Yellow right triangle
    drawPath(
        path = Path().apply {
            moveTo(left + s, top)
            lineTo(left + s, top + s)
            lineTo(cx, cy)
            close()
        },
        color = PlayerColor.YELLOW.primaryColor
    )
    // Blue bottom triangle
    drawPath(
        path = Path().apply {
            moveTo(left, top + s)
            lineTo(cx, cy)
            lineTo(left + s, top + s)
            close()
        },
        color = PlayerColor.BLUE.primaryColor
    )

    // Crisp white dividing lines & golden center gem
    drawLine(Color.White.copy(alpha = 0.85f), Offset(left, top), Offset(left + s, top + s), strokeWidth = 3f)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(left + s, top), Offset(left, top + s), strokeWidth = 3f)
    drawRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(s, s),
        style = Stroke(width = 3.5f)
    )
    drawCircle(
        color = Color.White,
        radius = cell * 0.28f,
        center = Offset(cx, cy)
    )
    drawStarIcon(Offset(cx, cy), cell * 0.21f, Color(0xFF059669))
}

private fun DrawScope.drawOversizedToken(
    center: Offset,
    radius: Float,
    color: PlayerColor,
    isMovable: Boolean,
    isCoachRecommended: Boolean = false,
    pulse: Float,
    isHome: Boolean,
    isLastMoved: Boolean,
    isSelectedForConfirm: Boolean = false
) {
    // AI Move Coach double pulsing emerald/cyan halo behind the recommended pawn
    if (isCoachRecommended && !isSelectedForConfirm) {
        drawCircle(
            color = Color(0xFF10B981).copy(alpha = 0.28f + pulse * 0.18f),
            radius = radius * (1.42f + pulse * 0.22f),
            center = center
        )
        drawCircle(
            color = Color(0xFF06B6D4),
            radius = radius * (1.28f + pulse * 0.34f),
            center = center,
            style = Stroke(width = 4.6f)
        )
    }

    // Animated pulse ring for clickable movable tokens or selected confirm halo
    if (isSelectedForConfirm) {
        drawCircle(
            color = Color(0xFFF59E0B).copy(alpha = 0.45f),
            radius = radius * 1.48f,
            center = center
        )
        drawCircle(
            color = Color(0xFFFBBF24),
            radius = radius * (1.28f + pulse * 0.28f),
            center = center,
            style = Stroke(width = 5.5f)
        )
    } else if (isMovable) {
        val ringR = radius * (1.12f + pulse * 0.56f)
        drawCircle(
            color = color.primaryColor.copy(alpha = (1f - pulse) * 0.72f),
            radius = ringR,
            center = center,
            style = Stroke(width = 5f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = radius * 1.18f,
            center = center,
            style = Stroke(width = 3f)
        )
    } else if (isLastMoved && !isHome) {
        drawCircle(
            color = Color(0xFFFBBF24).copy(alpha = 0.85f),
            radius = radius * 1.18f,
            center = center,
            style = Stroke(width = 3f)
        )
    }

    // Drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.28f),
        radius = radius * 1.03f,
        center = Offset(center.x, center.y + radius * 0.2f)
    )

    // Outer white rim for high visibility on colored & dark tiles
    drawCircle(
        color = Color.White,
        radius = radius,
        center = center
    )

    // Glossy 3D radial fill
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.55f),
                color.primaryColor,
                color.darkBorder
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.45f
        ),
        radius = radius * 0.84f,
        center = center
    )

    // Inner crown ring
    drawCircle(
        color = color.onColor.copy(alpha = 0.82f),
        radius = radius * 0.42f,
        center = center,
        style = Stroke(width = 2.4f)
    )

    // Specular glossy highlight dot
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = radius * 0.19f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f)
    )
}

private fun DrawScope.drawStarIcon(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2.0 + i * (PI / 5.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
