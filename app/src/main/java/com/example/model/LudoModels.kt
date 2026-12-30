package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.LudoYellowOn

enum class PlayerColor(
    val displayName: String,
    val primaryColor: Color,
    val darkBorder: Color,
    val lightTint: Color,
    val onColor: Color,
    val startIndex: Int,
    val seatRotationDeg: Float,
    val defaultName: String
) {
    RED(
        displayName = "Red",
        primaryColor = LudoRed,
        darkBorder = LudoRedDark,
        lightTint = LudoRedLight,
        onColor = Color.White,
        startIndex = 0,
        seatRotationDeg = 180f,
        defaultName = "Red Ace"
    ),
    GREEN(
        displayName = "Green",
        primaryColor = LudoGreen,
        darkBorder = LudoGreenDark,
        lightTint = LudoGreenLight,
        onColor = Color.White,
        startIndex = 13,
        seatRotationDeg = 270f,
        defaultName = "Emerald Bot"
    ),
    YELLOW(
        displayName = "Yellow",
        primaryColor = LudoYellow,
        darkBorder = LudoYellowDark,
        lightTint = LudoYellowLight,
        onColor = LudoYellowOn,
        startIndex = 26,
        seatRotationDeg = 0f,
        defaultName = "Gold Bot"
    ),
    BLUE(
        displayName = "Blue",
        primaryColor = LudoBlue,
        darkBorder = LudoBlueDark,
        lightTint = LudoBlueLight,
        onColor = Color.White,
        startIndex = 39,
        seatRotationDeg = 90f,
        defaultName = "Cobalt Bot"
    )
}

enum class Difficulty(val label: String, val subtitle: String) {
    EASY("Easy", "Casual random play"),
    MEDIUM("Medium", "Smart exits & captures"),
    HARD("Hard", "Tactical evaluator")
}

enum class AiSpeed(val label: String, val delayMs: Long) {
    SLOW("Slow", 1150L),
    NORMAL("Normal", 680L),
    FAST("Fast", 310L)
}

enum class ThemeMode(val label: String) {
    CLASSIC_LIGHT("Classic Light"),
    DARK_SLATE("Dark Slate")
}

enum class MatchMode(val label: String) {
    OFFLINE("Offline"),
    ONLINE_GUEST("Online Guest")
}

enum class BoardSizePreset(val label: String, val scaleFactor: Float) {
    COMPACT("Compact", 0.84f),
    STANDARD("Standard", 0.92f),
    LARGE("Large", 0.98f),
    XL("XL", 1.0f),
    AUTO_FIT("Auto-Fit", 1.0f)
}

enum class TokenSizePreset(val label: String, val scaleMultiplier: Float) {
    LARGE("Large", 1.06f),
    EXTRA_LARGE("XL", 1.20f),
    JUMBO("Jumbo", 1.34f)
}

enum class RulesPreset(
    val label: String,
    val description: String,
    val cancelThreeSixes: Boolean,
    val bonusOnCapture: Boolean,
    val bonusOnHome: Boolean,
    val exactHomeEntry: Boolean
) {
    INTERNATIONAL(
        label = "International",
        description = "Exit on 6 • 3-sixes cancel • Bonus on 6/capture/home • Exact home",
        cancelThreeSixes = true,
        bonusOnCapture = true,
        bonusOnHome = true,
        exactHomeEntry = true
    ),
    QUICK_PLAY(
        label = "Quick Friendly",
        description = "Bonus on 6/capture/home • 3-sixes forgiven • Faster matches",
        cancelThreeSixes = false,
        bonusOnCapture = true,
        bonusOnHome = true,
        exactHomeEntry = true
    )
}

enum class GreetingLanguage(val label: String) {
    ENGLISH("English"),
    URDU("اردو")
}

enum class TurnPhase {
    WAIT_ROLL,
    ROLLING,
    WAIT_MOVE,
    ANIMATING,
    MATCH_FINISHED
}

data class TokenState(
    val id: Int,
    val color: PlayerColor,
    val steps: Int = -1
) {
    val inYard: Boolean get() = steps < 0
    val isHome: Boolean get() = steps == 56
    val onHomeStretch: Boolean get() = steps in 51..55
    val onMainTrack: Boolean get() = steps in 0..50
}

data class SeatConfig(
    val seatIndex: Int,
    val color: PlayerColor,
    val name: String,
    val isAi: Boolean,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val avatarPath: String? = null,
    val profileId: Long? = null
)

data class PlayerState(
    val seatIndex: Int,
    val color: PlayerColor,
    val name: String,
    val isAi: Boolean,
    val difficulty: Difficulty,
    val avatarPath: String? = null,
    val profileId: Long? = null,
    val tokens: List<TokenState> = List(4) { TokenState(it, color, -1) },
    val score: Int = 0,
    val captures: Int = 0,
    val timesCaptured: Int = 0,
    val sixesRolled: Int = 0,
    val finishRank: Int? = null
) {
    val tokensInYard: Int get() = tokens.count { it.inYard }
    val tokensHome: Int get() = tokens.count { it.isHome }
    val hasFinished: Boolean get() = tokensHome == 4
}

data class MoveOption(
    val seatIndex: Int,
    val tokenId: Int,
    val fromSteps: Int,
    val toSteps: Int,
    val isExit: Boolean,
    val isCapture: Boolean,
    val capturedCount: Int,
    val isSafeLanding: Boolean,
    val isHomeEntry: Boolean,
    val scoreGain: Int,
    val consumedDice: List<Int> = emptyList(),
    val diceLabel: String = ""
)

data class AiCoachAdvice(
    val seatIndex: Int,
    val tokenId: Int,
    val headline: String,
    val reason: String,
    val scoreDelta: Int,
    val diceLabel: String = "",
    val sourceLabel: String = "Local AI"
)

data class PostMatchRecap(
    val headline: String,
    val headlineUrdu: String,
    val mvpName: String,
    val turningPoint: String,
    val turningPointUrdu: String,
    val luckVsStrategy: String,
    val luckVsStrategyUrdu: String,
    val totalCaptures: Int,
    val totalSixes: Int
)

data class ScoreSnapshot(
    val exitBonus: Int = 0,
    val distancePoints: Int = 0,
    val safeBonus: Int = 0,
    val capturePoints: Int = 0,
    val homeBonus: Int = 0,
    val winBonus: Int = 0
)

data class GameSnapshot(
    val players: List<PlayerState>,
    val currentTurnIndex: Int,
    val diceValue: Int?,
    val diceValues: List<Int>,
    val remainingDice: List<Int>,
    val consecutiveSixes: Int,
    val phase: TurnPhase,
    val legalMoves: List<MoveOption>,
    val turnNumber: Int,
    val finishedOrder: List<Int>
)

data class GameState(
    val players: List<PlayerState> = emptyList(),
    val currentTurnIndex: Int = 0,
    val diceValue: Int? = null,
    val diceValues: List<Int> = emptyList(),
    val remainingDice: List<Int> = emptyList(),
    val lastDiceRoll: Int? = null,
    val consecutiveSixes: Int = 0,
    val doubleDiceEnabled: Boolean = false,
    val phase: TurnPhase = TurnPhase.WAIT_ROLL,
    val legalMoves: List<MoveOption> = emptyList(),
    val aiCoachAdvice: AiCoachAdvice? = null,
    val dangerThreats: Map<Int, Int> = emptyMap(), // globalTrackIndex -> count of opponent threats
    val turnNumber: Int = 1,
    val elapsedSeconds: Long = 0L,
    val turnTimeRemaining: Int = 20,
    val rulesPreset: RulesPreset = RulesPreset.INTERNATIONAL,
    val matchMode: MatchMode = MatchMode.OFFLINE,
    val roomCode: String? = null,
    val isOnlineFallback: Boolean = false,
    val finishedOrder: List<Int> = emptyList(),
    val continueForRankings: Boolean = false,
    val canUndo: Boolean = false,
    val scoreBreakdowns: Map<Int, ScoreSnapshot> = emptyMap(),
    val moveLog: List<String> = emptyList(),
    val winnerSeatIndex: Int? = null,
    val lastMoveTokenKey: String? = null
) {
    val activePlayer: PlayerState? get() = players.getOrNull(currentTurnIndex)
    val isMatchOver: Boolean get() = phase == TurnPhase.MATCH_FINISHED
}

data class BannerMessage(
    val id: Long = System.nanoTime(),
    val title: String,
    val subtitle: String? = null,
    val accent: Color? = null,
    val isWarning: Boolean = false
)

data class GuestRoomInfo(
    val roomCode: String,
    val sessionId: String,
    val statusText: String,
    val isOfflineFallback: Boolean
)

data class AppSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val voiceCalloutEnabled: Boolean = false,
    val audioVolume: Float = 0.85f,
    val aiSpeed: AiSpeed = AiSpeed.NORMAL,
    val themeMode: ThemeMode = ThemeMode.CLASSIC_LIGHT,
    val boardSizePreset: BoardSizePreset = BoardSizePreset.AUTO_FIT,
    val boardScale: Float = 1.0f,
    val tokenSizePreset: TokenSizePreset = TokenSizePreset.EXTRA_LARGE,
    val tokenScale: Float = 1.20f,
    val doubleDiceEnabled: Boolean = false,
    val aiMoveCoachEnabled: Boolean = true,
    val riskRadarEnabled: Boolean = true,
    val externalAiAdapterEnabled: Boolean = false,
    val aiPersonality: AiPersonality = AiPersonality.BALANCED,
    val autoRotateBoard: Boolean = true,
    val autoRotateToCurrent: Boolean = false,
    val keepAiFixedRotation: Boolean = true,
    val showMoveHints: Boolean = true,
    val confirmBeforeMove: Boolean = false,
    val turnTimerEnabled: Boolean = false,
    val aiAutoFillEnabled: Boolean = true,
    val offlineOnlineFallback: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val backgroundStateSave: Boolean = true,
    val defaultBoardRotationDeg: Float = 0f,
    val greetingLanguage: GreetingLanguage = GreetingLanguage.ENGLISH
)

data class DailyStreakInfo(
    val currentStreakDays: Int = 0,
    val lastPlayedEpochDay: Long = 0L,
    val totalMatchesFinished: Int = 0,
    val totalWins: Int = 0,
    val totalCaptures: Int = 0,
    val bestScore: Int = 0
)

sealed class AvatarImportResult {
    data class Success(val filePath: String) : AvatarImportResult()
    data class Error(val message: String) : AvatarImportResult()
}

data class ReleaseManifestInfo(
    val packageId: String = "com.smartai.ludo",
    val versionName: String = "1.0.0",
    val versionCode: Int = 1,
    val changelog: String = "Initial release: International rules, Easy/Medium/Hard AI, rotatable board, local avatars, store readiness kit.",
    val builtAtIso: String = ""
)

data class SavedMatchSummary(
    val turnNumber: Int,
    val playerCount: Int,
    val elapsedSeconds: Long,
    val leaderName: String,
    val leaderScore: Int,
    val savedAtMillis: Long,
    val matchMode: MatchMode
)

data class PlayerProfileUi(
    val id: Long,
    val name: String,
    val avatarPath: String?,
    val preferredColor: PlayerColor,
    val wins: Int,
    val losses: Int,
    val captures: Int,
    val highScore: Int,
    val matchesPlayed: Int
)

data class MatchHistoryUi(
    val id: Long,
    val winnerName: String,
    val winnerColor: PlayerColor,
    val playerCount: Int,
    val topScore: Int,
    val durationSeconds: Long,
    val mode: MatchMode,
    val difficulty: Difficulty,
    val timestampMillis: Long
)
