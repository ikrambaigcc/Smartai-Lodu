package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.LudoAiEngine
import com.example.model.AiPersonality
import com.example.model.EvaluatedMove
import com.example.model.GameState
import com.example.model.MoveOption
import com.example.model.ThreatDetail
import kotlin.math.roundToInt

/**
 * Live "AI Brain X-Ray" modal sheet showing:
 * - Ranked factor-by-factor evaluation breakdown for every legal move
 * - Easy vs Medium vs Hard decision comparison on the current board state
 * - Detailed Risk & Capture Radar attacker list with exact tile distances
 * - One-tap button to execute any inspected move or jump into AI Drill Lab
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiXRaySheet(
    gameState: GameState,
    personality: AiPersonality,
    onApplyMove: (MoveOption) -> Unit,
    onOpenAiLab: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val evaluated = LudoAiEngine.evaluateAllMoves(gameState, personality)
    val comparisons = LudoAiEngine.compareDifficulties(gameState, personality)
    val threats: List<ThreatDetail> = LudoAiEngine.detailedThreats(gameState, gameState.currentTurnIndex)
    val maxAbsScore = evaluated.maxOfOrNull { kotlin.math.abs(it.totalScore) }?.coerceAtLeast(1.0) ?: 1.0
    val isHumanMove = gameState.activePlayer?.isAi == false

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            "AI Brain X-Ray",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "${personality.label} evaluator • 0ms offline engine",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenAiLab()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("xray_open_lab_button")
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Drill Lab", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Live Risk & Capture Radar Details
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (threats.isEmpty()) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color(0xFFFEF2F2),
                border = BorderStroke(
                    1.dp,
                    if (threats.isEmpty()) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    else Color(0xFFEF4444).copy(alpha = 0.6f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (threats.isEmpty()) MaterialTheme.colorScheme.primary else Color(0xFFDC2626),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (threats.isEmpty()) "Risk Radar: All pawns clear"
                            else "Risk Radar: ${threats.size} active threat${if (threats.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (threats.isEmpty()) MaterialTheme.colorScheme.primary else Color(0xFF991B1B)
                        )
                    }
                    if (threats.isEmpty()) {
                        Text(
                            "No opponent sits within ${if (gameState.doubleDiceEnabled) "1–12" else "1–6"} steps behind your unprotected pawns.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        threats.take(4).forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(t.attackerColor.primaryColor)
                                    )
                                    Text(
                                        "Token #${t.myTokenId + 1} ← ${t.attackerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF7F1D1D),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    "${t.distanceSteps} step${if (t.distanceSteps == 1) "" else "s"} behind",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB91C1C),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Easy vs Medium vs Hard Decision Comparison
            if (comparisons.isNotEmpty()) {
                Text(
                    "Easy vs Medium vs Hard Comparison",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                comparisons.forEach { cmp ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    cmp.difficulty.label,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val pickText = cmp.chosenMove?.let {
                                    "Token #${it.tokenId + 1}" + if (it.diceLabel.isNotBlank()) " [${it.diceLabel}]" else ""
                                } ?: "None"
                                Text(pickText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    cmp.rationale,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Factor-by-factor ranked move breakdown
            if (evaluated.isNotEmpty()) {
                Text(
                    "Weighted Tactical Move Scores (${evaluated.size} legal)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                evaluated.forEachIndexed { idx, evalMove ->
                    EvaluatedMoveCard(
                        rank = idx + 1,
                        evaluated = evalMove,
                        maxAbsScore = maxAbsScore,
                        canPlay = isHumanMove,
                        onPlay = {
                            onDismiss()
                            onApplyMove(evalMove.move)
                        }
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        "Roll the dice first to inspect every legal move's live factor-by-factor AI evaluation!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EvaluatedMoveCard(
    rank: Int,
    evaluated: EvaluatedMove,
    maxAbsScore: Double,
    canPlay: Boolean,
    onPlay: (() -> Unit)? = null
) {
    val isBest = rank == 1
    val barFraction by animateFloatAsState(
        targetValue = (evaluated.totalScore.coerceAtLeast(0.0) / maxAbsScore).toFloat().coerceIn(0.06f, 1f),
        animationSpec = spring(dampingRatio = 0.8f),
        label = "eval_bar"
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isBest) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (isBest) 1.5.dp else 1.dp,
            if (isBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isBest) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        "#${rank} Token #${evaluated.move.tokenId + 1}" +
                            if (evaluated.move.diceLabel.isNotBlank()) " [${evaluated.move.diceLabel}]" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = if (isBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            evaluated.summaryTag,
                            color = if (isBest) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    "${evaluated.totalScore.roundToInt()} score",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Animated horizontal score bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (isBest) MaterialTheme.colorScheme.primary else Color(0xFF0284C7))
                )
            }

            // Exact weighted factor chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                evaluated.factors.forEach { f ->
                    val sign = if (f.isPositive) "+" else ""
                    val bg = if (f.isPositive) Color(0xFFD1FAE5) else Color(0xFFFEE2E2)
                    val fg = if (f.isPositive) Color(0xFF065F46) else Color(0xFF991B1B)
                    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            "${f.label} $sign${f.delta.roundToInt()}",
                            color = fg,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (canPlay && onPlay != null) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        "Play This Move (+${evaluated.move.scoreGain} pts)",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
