package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.LudoRulesEngine
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesGuideScreen(
    onBack: () -> Unit,
    onQuickPlay: () -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rules & How-to-Play Guide", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("rules_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Visual mini board legend header
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MiniBoardDiagram()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "International Ludo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Move all 4 oversized pawns clockwise around the 52-tile track and land exactly inside your colored Home triangle to win.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                GuideRuleCard(
                    icon = Icons.Rounded.Casino,
                    accent = LudoRed,
                    title = "1. Yard Exit on 6",
                    badge = "+${LudoRulesEngine.POINTS_EXIT_YARD} pts",
                    description = "All tokens begin safely inside your corner yard. Roll a 6 to launch a token onto your colored start square and earn a bonus roll."
                )
                GuideRuleCard(
                    icon = Icons.Rounded.Star,
                    accent = LudoGreen,
                    title = "2. Safe Stars & Start Tiles",
                    badge = "+${LudoRulesEngine.POINTS_SAFE_LANDING} pts",
                    description = "All 4 start tiles and 4 green Star squares protect pawns from capture. Multiple players can safely share the same star tile — SmartAI Ludo fans stacked pawns so every token stays clickable."
                )
                GuideRuleCard(
                    icon = Icons.Rounded.Bolt,
                    accent = LudoBlue,
                    title = "3. Captures & Bonus Rolls",
                    badge = "+${LudoRulesEngine.POINTS_CAPTURE} pts",
                    description = "Land on an unprotected opponent pawn to send it back to its yard! Capturing earns +50 points and grants an immediate bonus dice roll. Rolling 6 or entering Home also awards a bonus roll."
                )
                GuideRuleCard(
                    icon = Icons.Rounded.Block,
                    accent = Color(0xFFDC2626),
                    title = "4. Three Consecutive 6s Penalty",
                    badge = "International",
                    description = "Rolling a third 6 in a row forfeits the third roll cleanly and passes the turn to the next player with a clear warning banner. Switch to Quick Friendly preset in Setup to disable this penalty."
                )
                GuideRuleCard(
                    icon = Icons.Rounded.Home,
                    accent = LudoYellow,
                    title = "5. Exact Home Stretch Entry",
                    badge = "+${LudoRulesEngine.POINTS_HOME_ENTRY} pts",
                    description = "After step 50, enter your private 5-tile colored lane where opponents cannot capture you. You need the exact dice value to land inside the center Home triangle."
                )

                // Scoring formula table
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Live Scoring Formula", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        ScoreRow("Token Exit from Yard", "+${LudoRulesEngine.POINTS_EXIT_YARD} pts")
                        ScoreRow("Track / Home Progress", "+${LudoRulesEngine.POINTS_PER_STEP} pt / step")
                        ScoreRow("Safe Star Landing", "+${LudoRulesEngine.POINTS_SAFE_LANDING} pts")
                        ScoreRow("Opponent Capture", "+${LudoRulesEngine.POINTS_CAPTURE} pts / pawn")
                        ScoreRow("Reach Home Triangle", "+${LudoRulesEngine.POINTS_HOME_ENTRY} pts / pawn")
                        ScoreRow("Match Rank Bonus", "1st +${LudoRulesEngine.POINTS_WIN_FIRST} • 2nd +${LudoRulesEngine.POINTS_WIN_SECOND} • 3rd +${LudoRulesEngine.POINTS_WIN_THIRD}")
                    }
                }

                // AI Difficulty Breakdown
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("SmartAI Difficulty Behavior", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        AiTierRow("Easy", LudoGreen, "Relaxed casual play. Mostly random legal moves with occasional misses on captures or safe squares.")
                        AiTierRow("Medium", LudoYellow, "Balanced tactical bot. Prioritizes launching tokens on 6, capturing unprotected rivals, and landing on safe stars.")
                        AiTierRow("Hard", LudoRed, "Weighted strategic evaluator. Tracks danger zones, protects leaders, stalks opponents ahead, sprints into Home stretch, and maximizes match score.")
                    }
                }

                // Safe & casual note
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "SmartAI Ludo is strictly a casual, family-friendly skill board game — zero gambling, real-money wagering, crypto, or login required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                com.example.ui.components.PrimaryEmeraldButton(
                    text = "Play Now",
                    onClick = onQuickPlay,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun GuideRuleCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    badge: String,
    description: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AiTierRow(tier: String, color: Color, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = color.copy(alpha = 0.2f),
            modifier = Modifier.width(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
                Text(tier, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.ExtraBold)
            }
        }
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MiniBoardDiagram() {
    Canvas(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF065F46))) {
        val w = size.width
        val h = size.height
        val yard = w * 0.36f
        drawRect(LudoRed, Offset.Zero, androidx.compose.ui.geometry.Size(yard, yard))
        drawRect(LudoGreen, Offset(w - yard, 0f), androidx.compose.ui.geometry.Size(yard, yard))
        drawRect(LudoBlue, Offset(0f, h - yard), androidx.compose.ui.geometry.Size(yard, yard))
        drawRect(LudoYellow, Offset(w - yard, h - yard), androidx.compose.ui.geometry.Size(yard, yard))
        drawRect(Color.White, Offset(yard, 0f), androidx.compose.ui.geometry.Size(w - yard * 2, h))
        drawRect(Color.White, Offset(0f, yard), androidx.compose.ui.geometry.Size(w, h - yard * 2))
        // Star in center
        val cx = w / 2f
        val cy = h / 2f
        val path = Path()
        for (i in 0 until 10) {
            val a = -PI / 2.0 + i * (PI / 5.0)
            val r = if (i % 2 == 0) w * 0.14f else w * 0.06f
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, Color(0xFF059669))
    }
}
