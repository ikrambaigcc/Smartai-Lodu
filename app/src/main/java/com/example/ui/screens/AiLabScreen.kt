package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AiDrillEngine
import com.example.engine.LudoAiEngine
import com.example.model.AiArenaSummary
import com.example.model.AiDrillScenario
import com.example.model.AiPersonality
import com.example.model.AppSettings
import com.example.model.DrillProgress
import com.example.model.GreetingLanguage
import com.example.model.MoveOption
import com.example.model.ThemeMode
import com.example.ui.components.EvaluatedMoveCard
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.PrimaryEmeraldButton
import kotlin.math.roundToInt

/**
 * Full SmartAI Drill & Mechanism Lab:
 * - Tab 0: Interactive Tactical Drills (6 live board scenarios w/ Double Dice & bilingual feedback)
 * - Tab 1: AI Mechanism & Personality Weights (live X-Ray breakdown + personality tuner)
 * - Tab 2: AI Arena Simulator (real deterministic Easy vs Medium vs Hard batch simulation + live AI watch)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiLabScreen(
    settings: AppSettings,
    drillProgress: DrillProgress,
    arenaSummary: AiArenaSummary?,
    arenaBusy: Boolean,
    onBack: () -> Unit,
    onSelectPersonality: (AiPersonality) -> Unit,
    onToggleExternalAdapter: () -> Unit,
    onToggleAiCoach: () -> Unit,
    onToggleRiskRadar: () -> Unit,
    onToggleGreetingLanguage: () -> Unit,
    onRecordDrillAttempt: (drillId: String, correct: Boolean) -> Unit,
    onRunArenaSimulation: (games: Int, doubleDice: Boolean) -> Unit,
    onWatchLiveAiMatch: () -> Unit
) {
    BackHandler { onBack() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val isUrdu = settings.greetingLanguage == GreetingLanguage.URDU
    val drills = remember { AiDrillEngine.buildDrills() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isUrdu) "AI ڈرل اور میکنزم لیب" else "AI Drill & Mechanism Lab",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "${drillProgress.solvedDrillIds.size}/${drills.size} mastered • ${drillProgress.accuracyPercent}% accuracy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ai_lab_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleGreetingLanguage) {
                        Icon(Icons.Rounded.Translate, contentDescription = "Toggle Urdu/English")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Drills", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.School, contentDescription = null) },
                    modifier = Modifier.testTag("ai_lab_tab_drills")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Mechanism", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Psychology, contentDescription = null) },
                    modifier = Modifier.testTag("ai_lab_tab_mechanism")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("AI Arena", maxLines = 1) },
                    icon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                    modifier = Modifier.testTag("ai_lab_tab_arena")
                )
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (selectedTab) {
                    0 -> TacticalDrillsTab(
                        drills = drills,
                        progress = drillProgress,
                        settings = settings,
                        isUrdu = isUrdu,
                        onRecordAttempt = onRecordDrillAttempt
                    )
                    1 -> MechanismWeightsTab(
                        sampleDrill = drills.first(),
                        settings = settings,
                        isUrdu = isUrdu,
                        onSelectPersonality = onSelectPersonality,
                        onToggleExternalAdapter = onToggleExternalAdapter,
                        onToggleAiCoach = onToggleAiCoach,
                        onToggleRiskRadar = onToggleRiskRadar
                    )
                    2 -> AiArenaSimTab(
                        personality = settings.aiPersonality,
                        summary = arenaSummary,
                        busy = arenaBusy,
                        isUrdu = isUrdu,
                        onRunSim = onRunArenaSimulation,
                        onWatchLive = onWatchLiveAiMatch
                    )
                }
            }
        }
    }
}

@Composable
private fun TacticalDrillsTab(
    drills: List<AiDrillScenario>,
    progress: DrillProgress,
    settings: AppSettings,
    isUrdu: Boolean,
    onRecordAttempt: (drillId: String, correct: Boolean) -> Unit
) {
    var activeIndex by remember { mutableIntStateOf(0) }
    val scenario = drills[activeIndex.coerceIn(0, drills.lastIndex)]
    var pickedTokenChoices by remember(scenario.id) { mutableStateOf<List<MoveOption>>(emptyList()) }
    var lastResult by remember(scenario.id) { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showHint by remember(scenario.id) { mutableStateOf(false) }

    val coachAdvice = remember(scenario.id, settings.aiPersonality) {
        LudoAiEngine.recommendWithReason(scenario.initialState, personality = settings.aiPersonality)
    }
    val evaluated = remember(scenario.id, settings.aiPersonality) {
        LudoAiEngine.evaluateAllMoves(scenario.initialState, settings.aiPersonality)
    }
    val maxScore = evaluated.maxOfOrNull { kotlin.math.abs(it.totalScore) }?.coerceAtLeast(1.0) ?: 1.0

    fun evaluatePick(tokenId: Int, diceLabel: String?) {
        val matchesToken = tokenId == scenario.optimalTokenId
        val matchesDice = scenario.optimalDiceLabel == null || diceLabel == scenario.optimalDiceLabel
        val correct = matchesToken && matchesDice
        onRecordAttempt(scenario.id, correct)
        val explanation = if (correct) {
            if (isUrdu) scenario.lessonUrdu else scenario.lesson
        } else {
            val expected = "Token #${scenario.optimalTokenId + 1}" +
                (scenario.optimalDiceLabel?.let { " [$it]" } ?: "")
            if (isUrdu) "دوبارہ کوشش کریں! بہتر چال: $expected — ${scenario.lessonUrdu}"
            else "Try again! Best move is $expected. ${scenario.lesson}"
        }
        lastResult = correct to explanation
        pickedTokenChoices = emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Horizontal drill selector grid (2 rows of 3 for generous touch targets)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            drills.chunked(3).forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEachIndexed { colIdx, item ->
                        val idx = rowIdx * 3 + colIdx
                        val selected = idx == activeIndex
                        val solved = item.id in progress.solvedDrillIds
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeIndex = idx }
                                .testTag("drill_select_${idx + 1}"),
                            color = when {
                                selected -> MaterialTheme.colorScheme.primary
                                solved -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (solved) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Mastered",
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                }
                                Text(
                                    "D${idx + 1}${if (item.doubleDice) " 2×" else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scenario prompt card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isUrdu) scenario.titleUrdu else scenario.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = if (scenario.doubleDice) Color(0xFF0284C7) else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            if (scenario.doubleDice) "Double Dice" else scenario.difficultyLabel,
                            color = if (scenario.doubleDice) Color.White else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    if (isUrdu) scenario.promptUrdu else scenario.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showHint = !showHint },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showHint) "Hide X-Ray" else "Show AI X-Ray")
                    }
                    if (lastResult != null && activeIndex < drills.lastIndex) {
                        Button(
                            onClick = { activeIndex++ },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Next Drill", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Interactive live LudoBoardCanvas for the drill
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            LudoBoardCanvas(
                gameState = scenario.initialState,
                rotationDegrees = 0f,
                darkTheme = settings.themeMode == ThemeMode.DARK_SLATE,
                boardScale = 0.94f,
                tokenScale = settings.tokenScale,
                showMoveHints = true,
                coachAdvice = if (showHint) coachAdvice else null,
                showCoachHighlight = showHint,
                showRiskRadar = true,
                onTokenTap = { seatIdx, tokenId ->
                    if (seatIdx != 0) return@LudoBoardCanvas
                    val opts = scenario.initialState.legalMoves.filter { it.seatIndex == 0 && it.tokenId == tokenId }
                    if (opts.isEmpty()) return@LudoBoardCanvas
                    if (opts.size > 1) {
                        pickedTokenChoices = opts
                    } else {
                        evaluatePick(tokenId, opts.first().diceLabel.ifBlank { null })
                    }
                }
            )
        }

        // Double Dice choice selector inside drill
        AnimatedVisibility(visible = pickedTokenChoices.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Pick which die value to spend:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pickedTokenChoices.forEach { opt ->
                            Button(
                                onClick = { evaluatePick(opt.tokenId, opt.diceLabel) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (opt.consumedDice.size >= 2) Color(0xFF0284C7) else MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(opt.diceLabel.ifBlank { "${opt.toSteps - opt.fromSteps}" }, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        // Feedback Banner
        lastResult?.let { (correct, msg) ->
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("drill_feedback_card"),
                shape = RoundedCornerShape(16.dp),
                color = if (correct) Color(0xFFD1FAE5) else Color(0xFFFEE2E2),
                border = BorderStroke(1.5.dp, if (correct) Color(0xFF059669) else Color(0xFFDC2626))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (correct) Color(0xFF065F46) else Color(0xFF991B1B)
                    )
                    Column {
                        Text(
                            if (correct) (if (isUrdu) "شاباش! درست چال" else "Spot On! Optimal AI Move")
                            else (if (isUrdu) "غلط چال — دوبارہ کوشش کریں" else "Not Optimal — Check X-Ray"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (correct) Color(0xFF065F46) else Color(0xFF991B1B)
                        )
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (correct) Color(0xFF064E3B) else Color(0xFF7F1D1D)
                        )
                    }
                }
            }
        }

        // X-Ray Score Breakdown for the current drill
        if (showHint || lastResult != null) {
            Text(
                "AI Factor Breakdown",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            evaluated.forEachIndexed { idx, ev ->
                EvaluatedMoveCard(rank = idx + 1, evaluated = ev, maxAbsScore = maxScore, canPlay = false)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MechanismWeightsTab(
    sampleDrill: AiDrillScenario,
    settings: AppSettings,
    isUrdu: Boolean,
    onSelectPersonality: (AiPersonality) -> Unit,
    onToggleExternalAdapter: () -> Unit,
    onToggleAiCoach: () -> Unit,
    onToggleRiskRadar: () -> Unit
) {
    val active = settings.aiPersonality
    val preview = remember(active) {
        LudoAiEngine.evaluateAllMoves(sampleDrill.initialState, active)
    }
    val maxScore = preview.maxOfOrNull { kotlin.math.abs(it.totalScore) }?.coerceAtLeast(1.0) ?: 1.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "SmartAI Personality & Tactical Weights",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            if (isUrdu) "اپنا AI کھیلنے کا انداز چنیں۔ یہ سیٹنگ ہارڈ بوٹ اور AI کوچ دونوں پر لاگو ہوتی ہے۔"
            else "Choose how SmartAI weighs captures, safe stars, danger exposure, exits, and home rushes. Applies live to Hard bots & AI Move Coach.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        AiPersonality.entries.forEach { p ->
            val selected = p == active
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectPersonality(p) }
                    .testTag("personality_${p.name.lowercase()}"),
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (selected) 2.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                if (isUrdu) "${p.labelUrdu} (${p.label})" else p.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(p.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    WeightBar("Capture", p.captureWeight)
                    WeightBar("Safety", p.safetyWeight)
                    WeightBar("Risk Avoid", p.dangerPenaltyWeight)
                    WeightBar("Home Rush", p.homeLaneWeight)
                }
            }
        }

        // All AI Feature Toggles consolidated in one control panel
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("AI Feature Switches", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                MiniSwitchRow("AI Move Coach (0ms local)", settings.aiMoveCoachEnabled, onToggleAiCoach)
                MiniSwitchRow("Risk & Capture Radar (1–6 / 1–12)", settings.riskRadarEnabled, onToggleRiskRadar)
                MiniSwitchRow("External AI Adapter (safe local fallback)", settings.externalAiAdapterEnabled, onToggleExternalAdapter)
            }
        }

        // Live Formula Preview on Capture vs Advance
        Text("Live Evaluation Preview (${active.label})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        preview.forEachIndexed { idx, ev ->
            EvaluatedMoveCard(rank = idx + 1, evaluated = ev, maxAbsScore = maxScore, canPlay = false)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AiArenaSimTab(
    personality: AiPersonality,
    summary: AiArenaSummary?,
    busy: Boolean,
    isUrdu: Boolean,
    onRunSim: (games: Int, doubleDice: Boolean) -> Unit,
    onWatchLive: () -> Unit
) {
    var useDoubleDice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (isUrdu) "AI بمقابلہ AI ایرینا سمیولیٹر" else "AI vs AI Arena Simulator",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Runs real full Ludo matches offline pitting Easy vs Medium vs Hard Balanced vs Hard ${personality.label} with rotated starting turns.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MiniSwitchRow("Simulate with Double Dice (2× 1–6)", useDoubleDice) { useDoubleDice = !useDoubleDice }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(12, 24, 48).forEach { count ->
                        Button(
                            onClick = { onRunSim(count, useDoubleDice) },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("run_arena_${count}")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("$count Games", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (summary != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("arena_results_card"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${summary.gamesSimulated} Games Completed in ${summary.durationMs}ms",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "${if (summary.doubleDice) "Double Dice" else "Single Die"} • Avg ${summary.avgTurnsPerGame.roundToInt()} turns/game",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    summary.winsByDifficulty.entries.sortedByDescending { it.value }.forEach { (botName, wins) ->
                        val winPct = if (summary.gamesSimulated > 0) (wins * 100f / summary.gamesSimulated) else 0f
                        val avgCap = summary.avgCapturesByDifficulty[botName] ?: 0f
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(botName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "$wins wins (${winPct.roundToInt()}%) • ${"%.1f".format(avgCap)} cap/g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((winPct / 100f).coerceIn(0.04f, 1f))
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }

        PrimaryEmeraldButton(
            text = "Watch 4-Bot Live Match",
            onClick = onWatchLive,
            icon = Icons.Rounded.PlayArrow,
            testTag = "watch_live_ai_match_button",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun WeightBar(label: String, weight: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(68.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((weight / 1.8f).coerceIn(0.1f, 1f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Text(
            "${"%.2f".format(weight)}×",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun MiniSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
