package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.LudoAiEngine
import com.example.engine.LudoRulesEngine
import com.example.model.GameState
import com.example.model.GreetingLanguage
import com.example.model.PostMatchRecap
import com.example.model.ScoreSnapshot
import com.example.ui.components.AvatarView
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.PrimaryEmeraldButton

@Composable
fun WinnerScreen(
    gameState: GameState,
    postMatchRecap: PostMatchRecap? = null,
    greetingLanguage: GreetingLanguage,
    onToggleGreetingLanguage: () -> Unit,
    onRematch: () -> Unit,
    onContinueRankings: () -> Unit,
    onChangeMode: () -> Unit
) {
    BackHandler { onChangeMode() }

    val rankings = LudoRulesEngine.sortedRankings(gameState)
    val winner = rankings.firstOrNull()
    val hasUnfinishedOpponents = gameState.players.count { !it.hasFinished } >= 2

    val greetingTitle = when (greetingLanguage) {
        GreetingLanguage.ENGLISH -> "Congratulations, ${winner?.name ?: "Champion"}!"
        GreetingLanguage.URDU -> "مبارک ہو، ${winner?.name ?: "فاتح"}!"
    }
    val greetingSubtitle = when (greetingLanguage) {
        GreetingLanguage.ENGLISH -> "Victory achieved with all 4 tokens safely Home!"
        GreetingLanguage.URDU -> "شاندار جیت! تمام چار گوٹیاں کامیابی سے گھر پہنچ گئیں!"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            // 60fps Confetti layer
            ConfettiOverlay(modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Language toggle pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            onClick = onToggleGreetingLanguage,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Translate,
                                    contentDescription = "Toggle Urdu/English greeting",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (greetingLanguage == GreetingLanguage.ENGLISH) "اردو / EN" else "EN / اردو",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Trophy Hero Banner
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_trophy_banner_1798454459687)
                    } else null
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(24.dp))
                            .border(2.dp, Color(0xFFF59E0B), RoundedCornerShape(24.dp))
                    ) {
                        AsyncImage(
                            model = R.drawable.img_trophy_banner_1798454459687,
                            contentDescription = "Victory trophy banner",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xD9052E1E)),
                                        startY = 60f
                                    )
                                )
                        )
                        if (winner != null) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarView(
                                    name = winner.name,
                                    color = winner.color,
                                    avatarPath = winner.avatarPath,
                                    isAi = winner.isAi,
                                    size = 56.dp,
                                    borderWidth = 3.dp
                                )
                                Column {
                                    Text(
                                        greetingTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        greetingSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }

                    // Match summary strip
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            SummaryMetric("Time Played", formatDuration(gameState.elapsedSeconds))
                            SummaryMetric("Total Turns", "${gameState.turnNumber}")
                            SummaryMetric("Captures", "${gameState.players.sumOf { it.captures }}")
                            SummaryMetric("Rules", gameState.rulesPreset.label)
                        }
                    }

                    // Post-Match AI Recap Card (EN / Urdu toggleable)
                    val recap = postMatchRecap ?: LudoAiEngine.generatePostMatchRecap(gameState)
                    Surface(
                        modifier = Modifier.fillMaxWidth().testTag("winner_ai_recap_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    if (greetingLanguage == GreetingLanguage.URDU) "میچ کا AI خلاصہ" else "Post-Match AI Recap",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                if (greetingLanguage == GreetingLanguage.URDU) recap.headlineUrdu else recap.headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (greetingLanguage == GreetingLanguage.URDU) recap.turningPointUrdu else recap.turningPoint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    if (greetingLanguage == GreetingLanguage.URDU) {
                                        "تجزیہ: ${recap.luckVsStrategyUrdu} • کل کٹاؤ ${recap.totalCaptures} • کل چھکے ${recap.totalSixes}"
                                    } else {
                                        "${recap.luckVsStrategy} • ${recap.totalCaptures} captures • ${recap.totalSixes} sixes"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Final Rankings
                    rankings.forEachIndexed { idx, player ->
                        val breakdown = gameState.scoreBreakdowns[player.seatIndex] ?: ScoreSnapshot()
                        val badge = when (idx) {
                            0 -> "1st"
                            1 -> "2nd"
                            2 -> "3rd"
                            else -> "4th"
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = if (idx == 0) player.color.primaryColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (idx == 0) 2.dp else 1.dp,
                                if (idx == 0) player.color.primaryColor else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (idx == 0) Color(0xFFF59E0B) else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                badge,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (idx == 0) Color(0xFF3B2404) else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        AvatarView(
                                            name = player.name,
                                            color = player.color,
                                            avatarPath = player.avatarPath,
                                            isAi = player.isAi,
                                            size = 42.dp
                                        )
                                        Column {
                                            Text(
                                                player.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "Home ${player.tokensHome}/4 • Captures ${player.captures} • 6s ${player.sixesRolled}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        "${player.score} pts",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Breakdown: Exit +${breakdown.exitBonus} • Dist +${breakdown.distancePoints} • Safe +${breakdown.safeBonus} • Captures +${breakdown.capturePoints} • Home +${breakdown.homeBonus} • Win +${breakdown.winBonus}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    PrimaryEmeraldButton(
                        text = "Play Again (Rematch)",
                        onClick = onRematch,
                        icon = Icons.Rounded.Replay,
                        testTag = "winner_rematch_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (hasUnfinishedOpponents) {
                        OutlinedButton(
                            onClick = onContinueRankings,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Continue for 2nd / 3rd / 4th Rankings")
                        }
                    }

                    OutlinedButton(
                        onClick = onChangeMode,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("winner_change_mode_button")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Change Mode / Lobby")
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
