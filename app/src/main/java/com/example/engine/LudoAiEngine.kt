package com.example.engine

import com.example.model.Difficulty
import com.example.model.GameState
import com.example.model.MoveOption
import kotlin.random.Random

/**
 * Deterministic tactical AI evaluator supporting Easy, Medium, and Hard difficulty levels.
 */
object LudoAiEngine {

    fun chooseMove(
        state: GameState,
        difficulty: Difficulty,
        random: Random = Random.Default
    ): MoveOption? {
        val legal = state.legalMoves
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        return when (difficulty) {
            Difficulty.EASY -> chooseEasy(legal, random)
            Difficulty.MEDIUM -> chooseMedium(state, legal, random)
            Difficulty.HARD -> chooseHard(state, legal, random)
        }
    }

    private fun chooseEasy(legal: List<MoveOption>, random: Random): MoveOption {
        // Mostly random; 30% chance to spot a home entry or exit so it doesn't feel completely broken.
        if (random.nextFloat() < 0.30f) {
            legal.firstOrNull { it.isHomeEntry }?.let { return it }
            legal.firstOrNull { it.isExit }?.let { return it }
        }
        return legal[random.nextInt(legal.size)]
    }

    private fun chooseMedium(
        state: GameState,
        legal: List<MoveOption>,
        random: Random
    ): MoveOption {
        return legal.maxByOrNull { move ->
            var weight = 0.0
            if (move.isHomeEntry) weight += 120.0
            if (move.isCapture) weight += 95.0 + move.capturedCount * 20.0
            if (move.isExit) weight += 70.0
            if (move.isSafeLanding) weight += 40.0
            if (move.toSteps in 51..55) weight += 28.0
            weight += move.toSteps * 0.6
            weight += random.nextDouble(0.0, 12.0)
            weight
        } ?: legal.first()
    }

    private fun chooseHard(
        state: GameState,
        legal: List<MoveOption>,
        random: Random
    ): MoveOption {
        val me = state.players.getOrNull(state.currentTurnIndex) ?: return legal.first()
        val opponentLeaders = state.players
            .filter { it.seatIndex != me.seatIndex && !it.hasFinished }
            .associate { opp -> opp.seatIndex to (opp.tokens.maxOfOrNull { it.steps } ?: -1) }

        return legal.maxByOrNull { move ->
            var score = 0.0

            // 1. Finishing a token home is highest priority.
            if (move.isHomeEntry) score += 260.0

            // 2. Capturing an opponent (bonus roll + massive setback + points).
            if (move.isCapture) {
                score += 185.0 + move.capturedCount * 45.0
                // Extra bonus for sending back a high-progress opponent token.
                val targetGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, move.toSteps)
                if (targetGlobal != null) {
                    val capturedProgress = state.players
                        .filter { it.seatIndex != me.seatIndex }
                        .flatMap { opp ->
                            opp.tokens.filter {
                                it.onMainTrack &&
                                    LudoBoardLayout.toGlobalTrackIndex(opp.color, it.steps) == targetGlobal
                            }.map { it.steps }
                        }
                        .sum()
                    score += capturedProgress * 1.4
                }
            }

            // 3. Exiting yard keeps more active pawns in play.
            if (move.isExit) {
                val activeCount = me.tokens.count { !it.inYard && !it.isHome }
                score += if (activeCount == 0) 200.0 else if (activeCount == 1) 135.0 else 92.0
            }

            // 4. Escaping danger zones.
            val fromGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, move.fromSteps)
            if (fromGlobal != null) {
                val currentThreats = LudoRulesEngine.countThreatsAtGlobal(state, me.seatIndex, fromGlobal)
                if (currentThreats > 0) {
                    val progressValue = move.fromSteps.coerceAtLeast(0) * 1.5
                    score += 75.0 + currentThreats * 25.0 + progressValue
                }
            }

            // 5. Safe square bonus vs. exposure penalty.
            val toGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, move.toSteps)
            if (move.isSafeLanding) {
                score += 68.0
            } else if (toGlobal != null) {
                val futureThreats = LudoRulesEngine.countThreatsAtGlobal(state, me.seatIndex, toGlobal)
                if (futureThreats > 0) {
                    score -= (42.0 + futureThreats * 24.0 + move.toSteps * 0.9)
                }
                // Bonus for stalking an opponent within 1..6 tiles ahead.
                if (LudoRulesEngine.hasOpponentBlockingAhead(state, me.seatIndex, toGlobal)) {
                    score += 22.0
                }
            }

            // 6. Advancing into the protected home stretch.
            if (move.toSteps in 51..55 && move.fromSteps <= 50) {
                score += 98.0
            } else if (move.toSteps in 51..55) {
                score += 45.0 + (move.toSteps - 50) * 6.0
            }

            // 7. Prefer moving tokens that aren't already sitting safely on a star unless capturing/finishing.
            if (fromGlobal != null && LudoBoardLayout.isSafeGlobalIndex(fromGlobal) && !move.isCapture && !move.isHomeEntry) {
                val alreadyAhead = opponentLeaders.values.any { it > 40 }
                score -= if (alreadyAhead) 8.0 else 28.0
            }

            // 8. Slight preference for advancing furthest non-home token to win faster & maximize score.
            score += move.toSteps * 0.85 + move.scoreGain * 0.35
            score += random.nextDouble(0.0, 4.0)
            score
        } ?: legal.first()
    }
}
