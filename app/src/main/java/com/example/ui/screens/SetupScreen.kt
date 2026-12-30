package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Difficulty
import com.example.model.RulesPreset
import com.example.model.SeatConfig
import com.example.ui.components.AvatarView
import com.example.ui.components.PrimaryEmeraldButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    seats: List<SeatConfig>,
    rulesPreset: RulesPreset,
    doubleDiceEnabled: Boolean = false,
    defaultRotationDeg: Float,
    onBack: () -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatAi: (Int) -> Unit,
    onUpdateSeatDifficulty: (Int, Difficulty) -> Unit,
    onCycleSeatColor: (Int) -> Unit,
    onPickSeatAvatar: (Int, Uri) -> Unit,
    onRemoveSeatAvatar: (Int) -> Unit,
    onSelectRulesPreset: (RulesPreset) -> Unit,
    onToggleDoubleDice: () -> Unit = {},
    onSelectDefaultRotation: (Float) -> Unit,
    onStartMatch: () -> Unit
) {
    BackHandler { onBack() }

    var pendingAvatarSeat by remember { mutableIntStateOf(-1) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && pendingAvatarSeat >= 0) {
            onPickSeatAvatar(pendingAvatarSeat, uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Setup & Seat Config", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("setup_back_button")) {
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
                Text(
                    "Assign Human or SmartAI Bot per seat, tap a color badge to swap colors, and upload optional local avatars.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                seats.forEach { seat ->
                    SeatConfigCard(
                        seat = seat,
                        onNameChange = { onUpdateSeatName(seat.seatIndex, it) },
                        onToggleAi = { onToggleSeatAi(seat.seatIndex) },
                        onDifficultySelect = { onUpdateSeatDifficulty(seat.seatIndex, it) },
                        onCycleColor = { onCycleSeatColor(seat.seatIndex) },
                        onUploadAvatar = {
                            pendingAvatarSeat = seat.seatIndex
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemoveAvatar = { onRemoveSeatAvatar(seat.seatIndex) }
                    )
                }

                // Rules preset card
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
                        Text("Rules Preset", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RulesPreset.entries.forEach { preset ->
                                val selected = preset == rulesPreset
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectRulesPreset(preset) },
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            preset.label,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            rulesPreset.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Double Dice Mode ON/OFF card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (doubleDiceEnabled) 1.5.dp else 1.dp,
                        if (doubleDiceEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                "Double Dice Mode (2× 1–6)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (doubleDiceEnabled) {
                                    "Rolls two 1–6 dice together! Play each die individually or use the combined sum on one token."
                                } else {
                                    "Classic single 1–6 die mode. Toggle ON for faster dual-dice combos and double-six bonuses."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = doubleDiceEnabled,
                            onCheckedChange = { onToggleDoubleDice() },
                            modifier = Modifier.testTag("setup_double_dice_toggle")
                        )
                    }
                }

                // Initial board rotation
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
                        Text("Starting Board Rotation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0f, 90f, 180f, 270f).forEach { deg ->
                                val selected = defaultRotationDeg == deg
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectDefaultRotation(deg) },
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "${deg.toInt()}°",
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                PrimaryEmeraldButton(
                    text = "Start Match",
                    onClick = onStartMatch,
                    icon = Icons.Rounded.PlayArrow,
                    testTag = "start_configured_match_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SeatConfigCard(
    seat: SeatConfig,
    onNameChange: (String) -> Unit,
    onToggleAi: () -> Unit,
    onDifficultySelect: (Difficulty) -> Unit,
    onCycleColor: () -> Unit,
    onUploadAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, seat.color.primaryColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarView(
                    name = seat.name,
                    color = seat.color,
                    avatarPath = seat.avatarPath,
                    isAi = seat.isAi,
                    size = 48.dp
                )
                OutlinedTextField(
                    value = seat.name,
                    onValueChange = onNameChange,
                    label = { Text("${seat.color.displayName} Seat") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                // Color swap circle (48dp touch target)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onCycleColor() },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(seat.color.primaryColor)
                            .border(2.dp, seat.color.darkBorder, CircleShape)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.SmartToy,
                        contentDescription = null,
                        tint = if (seat.isAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (seat.isAi) "AI Bot" else "Human Player", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = seat.isAi, onCheckedChange = { onToggleAi() })
                }

                if (!seat.isAi) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onUploadAvatar,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Avatar", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                        if (!seat.avatarPath.isNullOrBlank()) {
                            IconButton(onClick = onRemoveAvatar) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove avatar")
                            }
                        }
                    }
                }
            }

            if (seat.isAi) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { diff ->
                        val selected = seat.difficulty == diff
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onDifficultySelect(diff) },
                            color = if (selected) seat.color.primaryColor else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    diff.label,
                                    color = if (selected) seat.color.onColor else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
