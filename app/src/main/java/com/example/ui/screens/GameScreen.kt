package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.model.AppSettings
import com.example.model.BannerMessage
import com.example.model.GameState
import com.example.model.MoveOption
import com.example.model.PlayerColor
import com.example.model.ThemeMode
import com.example.model.TurnPhase
import com.example.ui.components.DieWidget
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.PlayerHudCard

@Composable
fun GameScreen(
    gameState: GameState,
    diceDisplayFace: Int,
    rotationDegrees: Float,
    settings: AppSettings,
    bannerMessage: BannerMessage?,
    pendingConfirmMove: MoveOption?,
    shouldNavigateToWinner: Boolean,
    onMatchFinishedConsumed: () -> Unit,
    onNavigateToWinner: () -> Unit,
    onPersistLifecycle: () -> Unit,
    onOpenRulesGuide: () -> Unit,
    onRollDice: () -> Unit,
    onTokenTap: (seatIndex: Int, tokenId: Int) -> Unit,
    onConfirmMove: () -> Unit,
    onCancelConfirmMove: () -> Unit,
    onUndo: () -> Unit,
    onRotate90: () -> Unit,
    onSetRotation: (Float) -> Unit,
    onToggleAutoRotate: () -> Unit,
    onToggleSound: () -> Unit,
    onRestartMatch: () -> Unit,
    onForfeitExit: () -> Unit
) {
    var showExitDialog by remember { mutableStateOf(false) }
    var showRotationRow by remember { mutableStateOf(false) }

    BackHandler { showExitDialog = true }

    // Keep Screen Awake cleanly when enabled
    val context = LocalContext.current
    DisposableEffect(settings.keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Background survival auto-save on ON_PAUSE / ON_STOP
    @Suppress("DEPRECATION")
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onPersistLifecycle()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(shouldNavigateToWinner) {
        if (shouldNavigateToWinner) {
            onMatchFinishedConsumed()
            onNavigateToWinner()
        }
    }

    val activePlayer = gameState.activePlayer
    val activeColor = activePlayer?.color ?: PlayerColor.RED
    val canHumanRoll = activePlayer != null && !activePlayer.isAi && gameState.phase == TurnPhase.WAIT_ROLL
    val isDark = settings.themeMode == ThemeMode.DARK_SLATE
    val pendingKey = pendingConfirmMove?.let { "${it.seatIndex}_${it.tokenId}" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        // Subtle screen-edge active turn cue border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(
                    if (!gameState.isMatchOver && activePlayer != null) {
                        Modifier.border(
                            width = 3.dp,
                            color = activeColor.primaryColor.copy(alpha = if (canHumanRoll) 0.65f else 0.25f)
                        )
                    } else Modifier
                )
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 700.dp

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1.25f), contentAlignment = Alignment.Center) {
                            LudoBoardCanvas(
                                gameState = gameState,
                                rotationDegrees = rotationDegrees,
                                darkTheme = isDark,
                                showMoveHints = settings.showMoveHints,
                                pendingConfirmTokenKey = pendingKey,
                                onTokenTap = onTokenTap,
                                modifier = Modifier.fillMaxWidth(0.95f)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GameTopActionBar(
                                gameState = gameState,
                                soundEnabled = settings.soundEnabled,
                                autoRotate = settings.autoRotateToCurrent,
                                showRotateButton = settings.autoRotateBoard,
                                rotationDegrees = rotationDegrees,
                                onBack = { showExitDialog = true },
                                onToggleSound = onToggleSound,
                                onOpenRules = onOpenRulesGuide,
                                onRestart = onRestartMatch,
                                onToggleRotationControls = { showRotationRow = !showRotationRow }
                            )
                            gameState.players.forEach { p ->
                                PlayerHudCard(
                                    player = p,
                                    isActive = p.seatIndex == gameState.currentTurnIndex && !gameState.isMatchOver,
                                    showTimer = settings.turnTimerEnabled && !p.isAi,
                                    timeRemaining = gameState.turnTimeRemaining,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            RotationQuickBar(
                                visible = showRotationRow,
                                currentDeg = rotationDegrees,
                                autoRotate = settings.autoRotateToCurrent,
                                onRotate90 = onRotate90,
                                onSetRotation = onSetRotation,
                                onToggleAutoRotate = onToggleAutoRotate
                            )
                            ConfirmMoveBar(
                                move = pendingConfirmMove,
                                accentColor = activeColor,
                                onConfirm = onConfirmMove,
                                onCancel = onCancelConfirmMove
                            )
                            BottomDiceDock(
                                gameState = gameState,
                                diceDisplayFace = diceDisplayFace,
                                activeColor = activeColor,
                                canHumanRoll = canHumanRoll,
                                showRotateButton = settings.autoRotateBoard,
                                onRollDice = onRollDice,
                                onUndo = onUndo,
                                onRotate90 = onRotate90
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        GameTopActionBar(
                            gameState = gameState,
                            soundEnabled = settings.soundEnabled,
                            autoRotate = settings.autoRotateToCurrent,
                            showRotateButton = settings.autoRotateBoard,
                            rotationDegrees = rotationDegrees,
                            onBack = { showExitDialog = true },
                            onToggleSound = onToggleSound,
                            onOpenRules = onOpenRulesGuide,
                            onRestart = onRestartMatch,
                            onToggleRotationControls = { showRotationRow = !showRotationRow }
                        )

                        if (gameState.players.size >= 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlayerHudCard(
                                    player = gameState.players[0],
                                    isActive = gameState.currentTurnIndex == 0 && !gameState.isMatchOver,
                                    showTimer = settings.turnTimerEnabled && !gameState.players[0].isAi,
                                    timeRemaining = gameState.turnTimeRemaining,
                                    modifier = Modifier.weight(1f)
                                )
                                PlayerHudCard(
                                    player = gameState.players[1],
                                    isActive = gameState.currentTurnIndex == 1 && !gameState.isMatchOver,
                                    showTimer = settings.turnTimerEnabled && !gameState.players[1].isAi,
                                    timeRemaining = gameState.turnTimeRemaining,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        RotationQuickBar(
                            visible = showRotationRow,
                            currentDeg = rotationDegrees,
                            autoRotate = settings.autoRotateToCurrent,
                            onRotate90 = onRotate90,
                            onSetRotation = onSetRotation,
                            onToggleAutoRotate = onToggleAutoRotate
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = true)
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LudoBoardCanvas(
                                gameState = gameState,
                                rotationDegrees = rotationDegrees,
                                darkTheme = isDark,
                                showMoveHints = settings.showMoveHints,
                                pendingConfirmTokenKey = pendingKey,
                                onTokenTap = onTokenTap,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ConfirmMoveBar(
                            move = pendingConfirmMove,
                            accentColor = activeColor,
                            onConfirm = onConfirmMove,
                            onCancel = onCancelConfirmMove
                        )

                        if (gameState.players.size >= 3) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (gameState.players.size >= 4) {
                                    PlayerHudCard(
                                        player = gameState.players[3],
                                        isActive = gameState.currentTurnIndex == 3 && !gameState.isMatchOver,
                                        showTimer = settings.turnTimerEnabled && !gameState.players[3].isAi,
                                        timeRemaining = gameState.turnTimeRemaining,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                PlayerHudCard(
                                    player = gameState.players[2],
                                    isActive = gameState.currentTurnIndex == 2 && !gameState.isMatchOver,
                                    showTimer = settings.turnTimerEnabled && !gameState.players[2].isAi,
                                    timeRemaining = gameState.turnTimeRemaining,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        BottomDiceDock(
                            gameState = gameState,
                            diceDisplayFace = diceDisplayFace,
                            activeColor = activeColor,
                            canHumanRoll = canHumanRoll,
                            showRotateButton = settings.autoRotateBoard,
                            onRollDice = onRollDice,
                            onUndo = onUndo,
                            onRotate90 = onRotate90
                        )
                    }
                }
            }

            // Floating Toast / Event Banner
            AnimatedVisibility(
                visible = bannerMessage != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
            ) {
                bannerMessage?.let { msg ->
                    val bg = when {
                        msg.isWarning -> Color(0xFF991B1B)
                        msg.accent != null -> msg.accent
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(color = bg, shape = RoundedCornerShape(16.dp), shadowElevation = 8.dp) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                msg.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (!msg.subtitle.isNullOrBlank()) {
                                Text(
                                    msg.subtitle,
                                    color = Color.White.copy(alpha = 0.92f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Leave active match?") },
            text = { Text("Your match progress is saved automatically in the background if you close the app. Choose Forfeit to end it now, or Restart fresh.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onForfeitExit()
                    }
                ) {
                    Text("Forfeit & Exit", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            onRestartMatch()
                        }
                    ) { Text("Restart") }
                    TextButton(onClick = { showExitDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun ConfirmMoveBar(
    move: MoveOption?,
    accentColor: PlayerColor,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AnimatedVisibility(visible = move != null) {
        move?.let { m ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = accentColor.primaryColor.copy(alpha = 0.14f),
                border = BorderStroke(1.5.dp, accentColor.primaryColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (m.isCapture) "Capture Move (+${m.scoreGain} pts)"
                            else if (m.isHomeEntry) "Home Entry! (+${m.scoreGain} pts)"
                            else if (m.isExit) "Exit Yard (+${m.scoreGain} pts)"
                            else "Confirm Move (+${m.scoreGain} pts)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor.primaryColor
                        )
                        Text(
                            "Tap Move Here or tap token again",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel move")
                    }
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("confirm_move_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Move", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameTopActionBar(
    gameState: GameState,
    soundEnabled: Boolean,
    autoRotate: Boolean,
    showRotateButton: Boolean,
    rotationDegrees: Float,
    onBack: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit,
    onRestart: () -> Unit,
    onToggleRotationControls: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("game_exit_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back / Forfeit")
            }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Turn ${gameState.turnNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatDuration(gameState.elapsedSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val modeTag = buildString {
                    append(gameState.rulesPreset.label)
                    if (!gameState.roomCode.isNullOrBlank()) append(" • ${gameState.roomCode}")
                    append(" • ${rotationDegrees.toInt()}°")
                    if (autoRotate) append(" Auto")
                }
                Text(modeTag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        Row {
            if (showRotateButton) {
                IconButton(onClick = onToggleRotationControls, modifier = Modifier.testTag("game_rotate_menu_button")) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Board rotation controls")
                }
            }
            IconButton(onClick = onToggleSound, modifier = Modifier.testTag("game_sound_toggle")) {
                Icon(
                    if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = if (soundEnabled) "Mute sound" else "Unmute sound"
                )
            }
            IconButton(onClick = onOpenRules, modifier = Modifier.testTag("game_rules_button")) {
                Icon(Icons.Rounded.MenuBook, contentDescription = "Rules Guide")
            }
            IconButton(onClick = onRestart, modifier = Modifier.testTag("game_restart_button")) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Restart match")
            }
        }
    }
}

@Composable
private fun RotationQuickBar(
    visible: Boolean,
    currentDeg: Float,
    autoRotate: Boolean,
    onRotate90: () -> Unit,
    onSetRotation: (Float) -> Unit,
    onToggleAutoRotate: () -> Unit
) {
    AnimatedVisibility(visible = visible) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0f, 90f, 180f, 270f).forEach { deg ->
                    val selected = (currentDeg % 360f) == deg
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSetRotation(deg) },
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${deg.toInt()}°",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onToggleAutoRotate,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (autoRotate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Icon(
                        Icons.Rounded.AutoMode,
                        contentDescription = "Auto-rotate to current player",
                        tint = if (autoRotate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRotate90) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate 90 degrees")
                }
            }
        }
    }
}

@Composable
private fun BottomDiceDock(
    gameState: GameState,
    diceDisplayFace: Int,
    activeColor: PlayerColor,
    canHumanRoll: Boolean,
    showRotateButton: Boolean,
    onRollDice: () -> Unit,
    onUndo: () -> Unit,
    onRotate90: () -> Unit
) {
    val active = gameState.activePlayer
    val statusHeadline = when {
        gameState.phase == TurnPhase.ROLLING -> "Rolling..."
        gameState.phase == TurnPhase.WAIT_MOVE && active?.isAi == false ->
            "Tap a glowing token (${gameState.legalMoves.size} move${if (gameState.legalMoves.size == 1) "" else "s"})"
        active?.isAi == true -> "${active.name} thinking..."
        canHumanRoll -> "${active?.name}: Tap die to roll"
        else -> "Preparing turn..."
    }
    val subLine = when {
        gameState.consecutiveSixes > 0 -> "Consecutive 6s: ${gameState.consecutiveSixes}/3"
        gameState.moveLog.isNotEmpty() -> gameState.moveLog.first()
        else -> "Roll 6 to launch a token"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        border = BorderStroke(
            width = if (canHumanRoll) 2.dp else 1.dp,
            color = if (canHumanRoll) activeColor.primaryColor else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onUndo,
                enabled = gameState.canUndo,
                modifier = Modifier.testTag("game_undo_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo last move")
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    statusHeadline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (canHumanRoll) activeColor.primaryColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            DieWidget(
                face = diceDisplayFace,
                accentColor = activeColor,
                enabled = canHumanRoll,
                rolling = gameState.phase == TurnPhase.ROLLING,
                onRoll = onRollDice,
                size = 64.dp
            )

            if (showRotateButton) {
                IconButton(
                    onClick = onRotate90,
                    modifier = Modifier.testTag("game_quick_rotate_button")
                ) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate board 90°")
                }
            }
        }
    }
}
