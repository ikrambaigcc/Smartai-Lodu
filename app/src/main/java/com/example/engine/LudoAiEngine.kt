package com.example.engine

import com.example.model.AiCoachAdvice
import com.example.model.AiPersonality
import com.example.model.Difficulty
import com.example.model.DifficultyComparison
import com.example.model.EvalFactor
import com.example.model.EvaluatedMove
import com.example.model.GameState
import com.example.model.MoveOption
import com.example.model.PostMatchRecap
import com.example.model.ThreatDetail
import kotlin.random.Random

/**
 * 0ms offline tactical AI engine powering:
 * - Easy / Medium / Hard bots with tunable AiPersonality weights
 * - Full X-Ray factor-by-factor move evaluation (`evaluateAllMoves`)
 * - Easy vs Medium vs Hard decision comparison (`compareDifficulties`)
 * - Live Risk & Capture Radar threat breakdown (`detailedThreats`)
 * - AI Move Coach recommendations with concise 1-line reasons
 * - Bilingual Post-Match AI Recap generation
 */
object LudoAiEngine {

    fun chooseMove(
        state: GameState,
        difficulty: Difficulty,
        random: Random = Random.Default,
        personality: AiPersonality = AiPersonality.BALANCED
    ): MoveOption? {
        val legal = state.legalMoves
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        return when (difficulty) {
            Difficulty.EASY -> chooseEasy(legal, random)
            Difficulty.MEDIUM -> chooseMedium(legal, random)
            Difficulty.HARD -> evaluateAllMoves(
                state = state,
                personality = personality,
                jitterSeed = random.nextInt()
            ).firstOrNull()?.move ?: legal.first()
        }
    }

    /**
     * Full deterministic X-Ray evaluation of every legal move for the current player.
     * Ranked descending by total weighted tactical score.
     */
    fun evaluateAllMoves(
        state: GameState,
        personality: AiPersonality = AiPersonality.BALANCED,
        jitterSeed: Int? = null
    ): List<EvaluatedMove> {
        val legal = state.legalMoves
        if (legal.isEmpty()) return emptyList()
        val me = state.players.getOrNull(state.currentTurnIndex) ?: return emptyList()
        val rng = jitterSeed?.let { Random(it) }
        val opponentLeaders = state.players
            .filter { it.seatIndex != me.seatIndex && !it.hasFinished }
            .associate { opp -> opp.seatIndex to (opp.tokens.maxOfOrNull { it.steps } ?: -1) }
        val maxReach = if (state.doubleDiceEnabled) 12 else 6

        return legal.map { move ->
            val factors = mutableListOf<EvalFactor>()
            var score = 0.0

            if (move.isHomeEntry) {
                val delta = 260.0 * personality.homeLaneWeight
                score += delta
                factors += EvalFactor("Home Entry", delta)
            }

            if (move.isCapture) {
                val baseCapture = (185.0 + move.capturedCount * 45.0) * personality.captureWeight
                val targetGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, move.toSteps)
                val capturedProgress = if (targetGlobal != null) {
                    state.players
                        .filter { it.seatIndex != me.seatIndex }
                        .flatMap { opp ->
                            opp.tokens.filter {
                                it.onMainTrack &&
                                    LudoBoardLayout.toGlobalTrackIndex(opp.color, it.steps) == targetGlobal
                            }.map { it.steps }
                        }.sum()
                } else 0
                val progressBonus = capturedProgress * 1.4 * personality.captureWeight
                score += baseCapture + progressBonus
                factors += EvalFactor(
                    label = if (move.capturedCount > 1) "Multi Capture" else "Capture Bonus",
                    delta = baseCapture + progressBonus
                )
            }

            if (move.isExit) {
                val activeCount = me.tokens.count { !it.inYard && !it.isHome }
                val raw = when (activeCount) {
                    0 -> 200.0
                    1 -> 135.0
                    else -> 92.0
                } * personality.exitWeight
                score += raw
                factors += EvalFactor("Exit Yard", raw)
            }

            val fromGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, move.fromSteps)
            if (fromGlobal != null) {
                val currentThreats = LudoRulesEngine.countThreatsAtGlobal(state, me.seatIndex, fromGlobal, maxReach)
                if (currentThreats > 0) {
                    val escapeDelta = (75.0 + currentThreats * 25.0 + move.fromSteps.coerceAtLeast(0) * 1.5) *
                        personality.dangerPenaltyWeight
                    score += escapeDelta
                    factors += EvalFactor("Escape Danger", escapeDelta)
                }
            }

            val toGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, move.toSteps)
            if (move.isSafeLanding) {
                val safeDelta = 68.0 * personality.safetyWeight
                score += safeDelta
                factors += EvalFactor("Safe Star", safeDelta)
            } else if (toGlobal != null) {
                val futureThreats = LudoRulesEngine.countThreatsAtGlobal(state, me.seatIndex, toGlobal, maxReach)
                if (futureThreats > 0) {
                    val penalty = -(42.0 + futureThreats * 24.0 + move.toSteps * 0.9) *
                        personality.dangerPenaltyWeight
                    score += penalty
                    factors += EvalFactor("Risk Exposure", penalty)
                }
                if (LudoRulesEngine.hasOpponentBlockingAhead(state, me.seatIndex, toGlobal)) {
                    val chaseDelta = 22.0 * personality.captureWeight
                    score += chaseDelta
                    factors += EvalFactor("Chase Position", chaseDelta)
                }
            }

            if (move.toSteps in 51..55 && move.fromSteps <= 50) {
                val laneDelta = 98.0 * personality.homeLaneWeight
                score += laneDelta
                factors += EvalFactor("Home Lane", laneDelta)
            } else if (move.toSteps in 51..55) {
                val stretchDelta = (45.0 + (move.toSteps - 50) * 6.0) * personality.homeLaneWeight
                score += stretchDelta
                factors += EvalFactor("Home Push", stretchDelta)
            }

            if (fromGlobal != null && LudoBoardLayout.isSafeGlobalIndex(fromGlobal) && !move.isCapture && !move.isHomeEntry) {
                val alreadyAhead = opponentLeaders.values.any { it > 40 }
                val leavePenalty = -(if (alreadyAhead) 8.0 else 28.0) * personality.safetyWeight
                score += leavePenalty
                factors += EvalFactor("Leave Star", leavePenalty)
            }

            val advanceDelta = move.toSteps.coerceAtLeast(0) * 0.85 + move.scoreGain * 0.35
            score += advanceDelta
            factors += EvalFactor("Advance & Score", advanceDelta)

            if (rng != null) {
                score += rng.nextDouble(0.0, 2.5)
            }

            val summaryTag = when {
                move.isHomeEntry -> "Home!"
                move.isCapture -> "Capture"
                move.isExit -> "Exit"
                factors.any { it.label == "Escape Danger" } -> "Escape"
                move.isSafeLanding -> "Safe Star"
                move.toSteps in 51..55 -> "Home Lane"
                move.consumedDice.size >= 2 -> "Combo"
                else -> "Advance"
            }

            EvaluatedMove(
                move = move,
                totalScore = score,
                summaryTag = summaryTag,
                factors = factors.sortedByDescending { kotlin.math.abs(it.delta) }
            )
        }.sortedByDescending { it.totalScore }
    }

    /**
     * Compares how Easy, Medium, and Hard AI evaluate the exact same turn state.
     */
    fun compareDifficulties(
        state: GameState,
        personality: AiPersonality = AiPersonality.BALANCED
    ): List<DifficultyComparison> {
        val legal = state.legalMoves
        if (legal.isEmpty()) return emptyList()

        val easyChoice = chooseEasy(legal, Random(42))
        val medChoice = chooseMedium(legal, Random(42))
        val hardEvaluated = evaluateAllMoves(state, personality)
        val hardBest = hardEvaluated.firstOrNull()

        return listOf(
            DifficultyComparison(
                difficulty = Difficulty.EASY,
                chosenMove = easyChoice,
                rationale = "Mostly random pick; only occasionally spots exits or Home."
            ),
            DifficultyComparison(
                difficulty = Difficulty.MEDIUM,
                chosenMove = medChoice,
                rationale = "Simple fixed priority: Home > Capture > Exit > Safe Star."
            ),
            DifficultyComparison(
                difficulty = Difficulty.HARD,
                chosenMove = hardBest?.move,
                rationale = if (hardBest != null) {
                    "${hardBest.summaryTag} (${hardBest.totalScore.toInt()} pts) via ${personality.label} evaluator."
                } else "No legal move."
            )
        )
    }

    /**
     * Detailed Risk & Capture Radar report listing exact attacker tokens & distances.
     */
    fun detailedThreats(state: GameState, seatIndex: Int): List<ThreatDetail> {
        val me = state.players.getOrNull(seatIndex) ?: return emptyList()
        if (me.hasFinished) return emptyList()
        val maxReach = if (state.doubleDiceEnabled) 12 else 6
        val list = mutableListOf<ThreatDetail>()

        for (myTok in me.tokens) {
            if (!myTok.onMainTrack) continue
            val myGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, myTok.steps) ?: continue
            if (LudoBoardLayout.isSafeGlobalIndex(myGlobal)) continue

            for (opp in state.players) {
                if (opp.seatIndex == seatIndex || opp.hasFinished) continue
                for (oppTok in opp.tokens) {
                    if (!oppTok.onMainTrack) continue
                    val oppGlobal = LudoBoardLayout.toGlobalTrackIndex(opp.color, oppTok.steps) ?: continue
                    val dist = (myGlobal - oppGlobal + LudoBoardLayout.TRACK_LENGTH) % LudoBoardLayout.TRACK_LENGTH
                    if (dist in 1..maxReach) {
                        list += ThreatDetail(
                            myTokenId = myTok.id,
                            globalTrackIndex = myGlobal,
                            attackerColor = opp.color,
                            attackerName = opp.name,
                            distanceSteps = dist
                        )
                    }
                }
            }
        }
        return list.sortedBy { it.distanceSteps }
    }

    fun recommendWithReason(
        state: GameState,
        sourceLabel: String = "Local AI • 0ms",
        personality: AiPersonality = AiPersonality.BALANCED
    ): AiCoachAdvice? {
        val ranked = evaluateAllMoves(state, personality)
        val top = ranked.firstOrNull() ?: return null
        val best = top.move
        val me = state.players.getOrNull(state.currentTurnIndex) ?: return null

        val escapingDanger = top.factors.any { it.label == "Escape Danger" }
        val capturedColorName = if (best.isCapture) {
            val targetGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, best.toSteps)
            state.players
                .firstOrNull { opp ->
                    opp.seatIndex != me.seatIndex && opp.tokens.any { tok ->
                        tok.onMainTrack &&
                            LudoBoardLayout.toGlobalTrackIndex(opp.color, tok.steps) == targetGlobal
                    }
                }?.color?.displayName ?: "Opponent"
        } else null

        val (headline, reason) = when {
            best.isHomeEntry -> "Enter Home! (+100)" to "Exact roll scores a pawn safely"
            best.isCapture -> "Capture $capturedColorName" to "Send rival back & earn bonus roll"
            best.isExit -> "Exit Yard on 6" to "Put another pawn into active play"
            escapingDanger -> "Escape Danger Zone" to "Move away from rival capture range"
            best.isSafeLanding -> "Reach Safe Star" to "Protected from opponent captures"
            best.toSteps in 51..55 && best.fromSteps <= 50 -> "Enter Home Lane" to "Lock pawn inside private stretch"
            best.consumedDice.size == 2 -> "Combo ${best.diceLabel}" to "Strong combined advance (+${best.scoreGain} pts)"
            else -> "Advance Leader" to "Push progress toward Home (+${best.scoreGain} pts)"
        }

        return AiCoachAdvice(
            seatIndex = best.seatIndex,
            tokenId = best.tokenId,
            headline = headline,
            reason = reason,
            scoreDelta = best.scoreGain,
            diceLabel = best.diceLabel,
            sourceLabel = sourceLabel
        )
    }

    fun generatePostMatchRecap(state: GameState): PostMatchRecap {
        val rankings = LudoRulesEngine.sortedRankings(state)
        val winner = rankings.firstOrNull()
        val totalCaptures = state.players.sumOf { it.captures }
        val totalSixes = state.players.sumOf { it.sixesRolled }
        val topCapturer = state.players.maxByOrNull { it.captures }
        val winnerSixes = winner?.sixesRolled ?: 0
        val avgSixes = if (state.players.isNotEmpty()) totalSixes.toFloat() / state.players.size else 0f

        val luckHigh = winnerSixes > avgSixes + 2
        val strategyHigh = (winner?.captures ?: 0) >= 2 || (winner?.timesCaptured ?: 0) <= 1

        val (luckLabelEn, luckLabelUr) = when {
            strategyHigh && !luckHigh -> "Strategy-driven victory" to "حکمتِ عملی سے شاندار جیت"
            luckHigh && !strategyHigh -> "Lucky dice streak" to "خوش قسمت ڈائس کا سلسلہ"
            else -> "Balanced luck & smart moves" to "قسمت اور ذہانت کا بہترین امتزاج"
        }

        val turningEn = when {
            topCapturer != null && topCapturer.captures > 0 ->
                "${topCapturer.name} dominated the board with ${topCapturer.captures} capture${if (topCapturer.captures == 1) "" else "s"}."
            else -> "Clean racing match with zero captures — pure positional timing!"
        }
        val turningUr = when {
            topCapturer != null && topCapturer.captures > 0 ->
                "${topCapturer.name} نے ${topCapturer.captures} گوٹیاں کاٹ کر میچ کا رخ بدل دیا۔"
            else -> "بغیر کسی کٹاؤ کے تیز رفتار اور دلچسپ دوڑ!"
        }

        return PostMatchRecap(
            headline = "${winner?.name ?: "Champion"} took 1st with ${winner?.score ?: 0} pts",
            headlineUrdu = "${winner?.name ?: "فاتح"} نے ${winner?.score ?: 0} پوائنٹس کے ساتھ پہلی پوزیشن حاصل کی",
            mvpName = winner?.name ?: "Champion",
            turningPoint = turningEn,
            turningPointUrdu = turningUr,
            luckVsStrategy = luckLabelEn,
            luckVsStrategyUrdu = luckLabelUr,
            totalCaptures = totalCaptures,
            totalSixes = totalSixes
        )
    }

    private fun chooseEasy(legal: List<MoveOption>, random: Random): MoveOption {
        if (random.nextFloat() < 0.30f) {
            legal.firstOrNull { it.isHomeEntry }?.let { return it }
            legal.firstOrNull { it.isExit }?.let { return it }
        }
        return legal[random.nextInt(legal.size)]
    }

    private fun chooseMedium(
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
}
