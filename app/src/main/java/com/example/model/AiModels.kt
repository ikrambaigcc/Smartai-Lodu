package com.example.model

/**
 * Full transparent SmartAI Tactical Mechanism models:
 * - Configurable personality weight profiles
 * - Factor-by-factor X-Ray move evaluation breakdown
 * - Interactive tactical drill scenarios & mastery progress
 * - Real deterministic AI-vs-AI simulation telemetry
 */
enum class AiPersonality(
    val label: String,
    val labelUrdu: String,
    val subtitle: String,
    val captureWeight: Float,
    val safetyWeight: Float,
    val dangerPenaltyWeight: Float,
    val exitWeight: Float,
    val homeLaneWeight: Float
) {
    BALANCED(
        label = "Balanced",
        labelUrdu = "متوازن",
        subtitle = "Optimal all-round tactical play",
        captureWeight = 1.0f,
        safetyWeight = 1.0f,
        dangerPenaltyWeight = 1.0f,
        exitWeight = 1.0f,
        homeLaneWeight = 1.0f
    ),
    AGGRESSIVE(
        label = "Hunter",
        labelUrdu = "شکاری",
        subtitle = "Chases captures & bonus rolls",
        captureWeight = 1.55f,
        safetyWeight = 0.72f,
        dangerPenaltyWeight = 0.65f,
        exitWeight = 1.15f,
        homeLaneWeight = 0.85f
    ),
    DEFENDER(
        label = "Safe Guard",
        labelUrdu = "محفوظ کھیل",
        subtitle = "Stars, escapes & zero-risk lanes",
        captureWeight = 0.85f,
        safetyWeight = 1.55f,
        dangerPenaltyWeight = 1.60f,
        exitWeight = 0.90f,
        homeLaneWeight = 1.25f
    ),
    RACER(
        label = "Home Racer",
        labelUrdu = "تیز دوڑ",
        subtitle = "Rushes leaders straight to Home",
        captureWeight = 0.75f,
        safetyWeight = 0.85f,
        dangerPenaltyWeight = 0.80f,
        exitWeight = 0.75f,
        homeLaneWeight = 1.65f
    )
}

data class EvalFactor(
    val label: String,
    val delta: Double,
    val isPositive: Boolean = delta >= 0.0
)

data class EvaluatedMove(
    val move: MoveOption,
    val totalScore: Double,
    val summaryTag: String,
    val factors: List<EvalFactor>
)

data class DifficultyComparison(
    val difficulty: Difficulty,
    val chosenMove: MoveOption?,
    val rationale: String
)

data class ThreatDetail(
    val myTokenId: Int,
    val globalTrackIndex: Int,
    val attackerColor: PlayerColor,
    val attackerName: String,
    val distanceSteps: Int
)

data class AiDrillScenario(
    val id: String,
    val title: String,
    val titleUrdu: String,
    val prompt: String,
    val promptUrdu: String,
    val lesson: String,
    val lessonUrdu: String,
    val difficultyLabel: String,
    val doubleDice: Boolean,
    val initialState: GameState,
    val optimalTokenId: Int,
    val optimalDiceLabel: String? = null
)

data class DrillProgress(
    val solvedDrillIds: Set<String> = emptySet(),
    val totalAttempts: Int = 0,
    val correctAttempts: Int = 0
) {
    val accuracyPercent: Int
        get() = if (totalAttempts == 0) 0 else ((correctAttempts * 100f) / totalAttempts).toInt()
}

data class AiArenaSummary(
    val gamesSimulated: Int,
    val doubleDice: Boolean,
    val winsByDifficulty: Map<String, Int>,
    val avgCapturesByDifficulty: Map<String, Float>,
    val avgTurnsPerGame: Float,
    val durationMs: Long
)
