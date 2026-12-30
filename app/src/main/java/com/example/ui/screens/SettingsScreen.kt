package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AiPersonality
import com.example.model.AiSpeed
import com.example.model.AppSettings
import com.example.model.BoardSizePreset
import com.example.model.GreetingLanguage
import com.example.model.ThemeMode
import com.example.model.TokenSizePreset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onOpenRulesGuide: () -> Unit,
    onOpenAiLab: () -> Unit = {},
    onOpenBrandingKit: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleVoiceCallout: () -> Unit = {},
    onSetAudioVolume: (Float) -> Unit = {},
    onToggleDoubleDice: () -> Unit = {},
    onToggleAiMoveCoach: () -> Unit = {},
    onToggleRiskRadar: () -> Unit = {},
    onToggleExternalAiAdapter: () -> Unit = {},
    onSetAiPersonality: (AiPersonality) -> Unit = {},
    onToggleAutoRotateBoard: () -> Unit,
    onToggleAutoRotateToCurrent: () -> Unit,
    onToggleKeepAiFixedRotation: () -> Unit = {},
    onToggleShowMoveHints: () -> Unit,
    onToggleConfirmBeforeMove: () -> Unit,
    onToggleTurnTimer: () -> Unit,
    onToggleAiAutoFill: () -> Unit,
    onToggleOfflineOnlineFallback: () -> Unit,
    onToggleKeepScreenAwake: () -> Unit,
    onToggleBackgroundStateSave: () -> Unit,
    onSetBoardSizePreset: (BoardSizePreset) -> Unit = {},
    onSetBoardScale: (Float) -> Unit = {},
    onSetTokenSizePreset: (TokenSizePreset) -> Unit = {},
    onSetTokenScale: (Float) -> Unit = {},
    onSetAiSpeed: (AiSpeed) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDefaultRotation: (Float) -> Unit,
    onSetGreetingLanguage: (GreetingLanguage) -> Unit,
    onClearLocalData: () -> Unit
) {
    BackHandler { onBack() }
    var showConfirmClear by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Guide", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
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
                // Guidance intro banner
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Every toggle takes effect immediately and is saved locally on your device. Read the short guidance beneath each switch to customize your table.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // 1. Audio & Feel
                SectionHeader("Audio, Voice & Feedback")
                SettingCard {
                    ToggleRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Sound Effects",
                        guidance = "OFF mutes synthesized PCM clicks, dice rattles, landing pops, capture zings, and victory chimes.",
                        checked = settings.soundEnabled,
                        onToggle = onToggleSound,
                        testTag = "toggle_sound"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Master Audio Volume", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${(settings.audioVolume * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = settings.audioVolume,
                            onValueChange = onSetAudioVolume,
                            valueRange = 0f..1f,
                            enabled = settings.soundEnabled
                        )
                    }
                    ToggleRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = "Voice Dice Callout (1–6)",
                        guidance = "Speaks rolled numbers aloud using your device's built-in offline Text-to-Speech (EN/UR).",
                        checked = settings.voiceCalloutEnabled,
                        onToggle = onToggleVoiceCallout,
                        testTag = "toggle_voice_callout"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Haptics / Vibration",
                        guidance = "ON gives crisp tactile buzzes when rolling dice, capturing pawns, or rolling three 6s.",
                        checked = settings.hapticsEnabled,
                        onToggle = onToggleHaptics,
                        testTag = "toggle_haptics"
                    )
                }

                // 2. SmartAI Helpers & Double Dice
                SectionHeader("SmartAI Helpers & Dice Mode")
                SettingCard {
                    ToggleRow(
                        icon = Icons.Rounded.Casino,
                        title = "Double Dice Mode (2× 1–6)",
                        guidance = "ON rolls two 1–6 dice together with individual or combined sum moves. Takes effect on new matches.",
                        checked = settings.doubleDiceEnabled,
                        onToggle = onToggleDoubleDice,
                        testTag = "toggle_double_dice"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "AI Move Coach",
                        guidance = "Highlights the best token in emerald/cyan with a 1-line tactical reason at 0ms offline latency.",
                        checked = settings.aiMoveCoachEnabled,
                        onToggle = onToggleAiMoveCoach,
                        testTag = "toggle_ai_coach"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.Shield,
                        title = "Risk & Capture Radar",
                        guidance = "Shows warning badges on unprotected squares where an opponent can capture within 1–6 (or 1–12) steps.",
                        checked = settings.riskRadarEnabled,
                        onToggle = onToggleRiskRadar,
                        testTag = "toggle_risk_radar"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.CloudDone,
                        title = "Optional External AI Adapter",
                        guidance = "No API key embedded in client code. Toggleable adapter safely falls back to 0ms Local Tactical AI offline.",
                        checked = settings.externalAiAdapterEnabled,
                        onToggle = onToggleExternalAiAdapter,
                        testTag = "toggle_external_ai_adapter"
                    )
                    Text("AI Tactical Personality", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiPersonality.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { p ->
                                    PillChoice(
                                        label = p.label,
                                        selected = settings.aiPersonality == p,
                                        onClick = { onSetAiPersonality(p) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAiLab,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_ai_lab_button")
                    ) {
                        Text("Open AI Drill & Mechanism Lab", fontWeight = FontWeight.Bold)
                    }
                }

                // 3. Oversized Board & Token Geometry
                SectionHeader("Board & Token Sizing")
                SettingCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Board Size (${(settings.boardScale * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BoardSizePreset.entries.take(3).forEach { preset ->
                                PillChoice(
                                    label = preset.label,
                                    selected = settings.boardSizePreset == preset,
                                    onClick = { onSetBoardSizePreset(preset) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BoardSizePreset.entries.drop(3).forEach { preset ->
                                PillChoice(
                                    label = preset.label,
                                    selected = settings.boardSizePreset == preset,
                                    onClick = { onSetBoardSizePreset(preset) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Slider(
                        value = settings.boardScale,
                        onValueChange = onSetBoardScale,
                        valueRange = 0.80f..1.0f
                    )

                    Text(
                        "Token Size (${(settings.tokenScale * 100).roundToInt()}%)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TokenSizePreset.entries.forEach { preset ->
                            PillChoice(
                                label = preset.label,
                                selected = settings.tokenSizePreset == preset,
                                onClick = { onSetTokenSizePreset(preset) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Slider(
                        value = settings.tokenScale,
                        onValueChange = onSetTokenScale,
                        valueRange = 0.95f..1.38f
                    )
                    Text(
                        "Oversized & Jumbo tokens automatically adjust fan spacing so stacked pawns stay easy to tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 4. Board Rotation & Clarity
                SectionHeader("Board Rotation & Visual Hints")
                SettingCard {
                    ToggleRow(
                        icon = Icons.Rounded.ScreenRotation,
                        title = "Auto-Rotate Board",
                        guidance = "Allows smooth spring-animated 0°/90°/180°/270° rotation controls during matches.",
                        checked = settings.autoRotateBoard,
                        onToggle = onToggleAutoRotateBoard,
                        testTag = "toggle_auto_rotate_board"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.RotateRight,
                        title = "Rotate to Current Player",
                        guidance = "Automatically rotates the board toward whoever rolls next — ideal for Pass & Play around a table.",
                        checked = settings.autoRotateToCurrent,
                        onToggle = onToggleAutoRotateToCurrent,
                        testTag = "toggle_rotate_current"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.SmartToy,
                        title = "Keep AI Fixed (Auto-Rotate)",
                        guidance = "Prevents the board from spinning during bot turns so the table stays steady while AI plays.",
                        checked = settings.keepAiFixedRotation,
                        onToggle = onToggleKeepAiFixedRotation,
                        testTag = "toggle_keep_ai_fixed"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.Visibility,
                        title = "Show Move Hints",
                        guidance = "Highlights exact destination squares in emerald (or red for captures, sky-blue for Double Dice combos).",
                        checked = settings.showMoveHints,
                        onToggle = onToggleShowMoveHints,
                        testTag = "toggle_move_hints"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = "Confirm Before Move",
                        guidance = "Two-step safety mode: first tap previews your move destination; second tap or 'Move' confirms it.",
                        checked = settings.confirmBeforeMove,
                        onToggle = onToggleConfirmBeforeMove,
                        testTag = "toggle_confirm_move"
                    )
                    Text("Default Starting Angle", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0f, 90f, 180f, 270f).forEach { deg ->
                            PillChoice(
                                label = "${deg.toInt()}°",
                                selected = settings.defaultBoardRotationDeg == deg,
                                onClick = { onSetDefaultRotation(deg) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3. Gameplay Automation & Reliability
                SectionHeader("Gameplay & Background Survival")
                SettingCard {
                    ToggleRow(
                        icon = Icons.Rounded.Timer,
                        title = "Turn Timer (20s)",
                        guidance = "Adds a visual countdown bar on human turns and auto-rolls/moves if time expires.",
                        checked = settings.turnTimerEnabled,
                        onToggle = onToggleTurnTimer,
                        testTag = "toggle_turn_timer"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.SmartToy,
                        title = "AI Auto-Fill",
                        guidance = "Automatically fills empty seats with SmartAI bots so 1P, 2P, and 3P matches always feel lively.",
                        checked = settings.aiAutoFillEnabled,
                        onToggle = onToggleAiAutoFill,
                        testTag = "toggle_ai_autofill"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.CloudDone,
                        title = "Offline / Online Fallback",
                        guidance = "Gracefully switches guest online rooms to local AI play when offline or disconnected.",
                        checked = settings.offlineOnlineFallback,
                        onToggle = onToggleOfflineOnlineFallback,
                        testTag = "toggle_offline_fallback"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.WbSunny,
                        title = "Keep Screen Awake",
                        guidance = "Prevents your screen from dimming or locking while you're in an active Ludo match.",
                        checked = settings.keepScreenAwake,
                        onToggle = onToggleKeepScreenAwake,
                        testTag = "toggle_keep_awake"
                    )
                    ToggleRow(
                        icon = Icons.Rounded.Save,
                        title = "Background State Save",
                        guidance = "Auto-saves your active match on every turn and whenever the app is paused so progress is never lost.",
                        checked = settings.backgroundStateSave,
                        onToggle = onToggleBackgroundStateSave,
                        testTag = "toggle_bg_save"
                    )
                }

                // 4. AI Speed, Theme & Greeting Language
                SectionHeader("Personalization")
                SettingCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Move Speed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiSpeed.entries.forEach { speed ->
                            PillChoice(
                                label = speed.label,
                                selected = settings.aiSpeed == speed,
                                onClick = { onSetAiSpeed(speed) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Board Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            PillChoice(
                                label = mode.label,
                                selected = settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Winner Greeting Language", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GreetingLanguage.entries.forEach { lang ->
                            PillChoice(
                                label = lang.label,
                                selected = settings.greetingLanguage == lang,
                                onClick = { onSetGreetingLanguage(lang) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Guides & Kit Shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenRulesGuide,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rules Guide")
                    }
                    OutlinedButton(
                        onClick = onOpenBrandingKit,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Release Kit")
                    }
                }

                OutlinedButton(
                    onClick = onOpenPrivacyPolicy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_privacy_policy_button")
                ) {
                    Text("Privacy Policy (com.smartai.ludo)", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { showConfirmClear = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Local Data", fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("Clear all local data?") },
            text = { Text("This removes all saved avatars, player names, streaks, active saved match, match history, and resets preferences.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmClear = false
                        onClearLocalData()
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
    )
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    guidance: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(guidance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PillChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
