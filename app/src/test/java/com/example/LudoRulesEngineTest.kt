package com.example

import com.example.engine.AiConnectorAdapter
import com.example.engine.AiDrillEngine
import com.example.engine.LudoAiEngine
import com.example.engine.LudoBoardLayout
import com.example.engine.LudoRulesEngine
import com.example.model.AiPersonality
import com.example.model.Difficulty
import com.example.model.MatchMode
import com.example.model.PlayerColor
import com.example.model.RulesPreset
import com.example.model.SeatConfig
import com.example.model.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LudoRulesEngineTest {
    private fun baseSeats(): List<SeatConfig> = listOf(
        SeatConfig(0, PlayerColor.RED, "Red", isAi = false),
        SeatConfig(1, PlayerColor.GREEN, "Green", isAi = true),
        SeatConfig(2, PlayerColor.YELLOW, "Yellow", isAi = true),
        SeatConfig(3, PlayerColor.BLUE, "Blue", isAi = true)
    )

    @Test
    fun trackGeometryHas52UniqueSquaresAndValidSafeIndices() {
        assertEquals(52, LudoBoardLayout.MAIN_TRACK.size)
        assertEquals(52, LudoBoardLayout.MAIN_TRACK.toSet().size)
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(0))
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(8))
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(13))
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(21))
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(26))
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(34))
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(39))
        assertTrue(LudoBoardLayout.isSafeGlobalIndex(47))
    }

    @Test
    fun exitYardRequiresRollingSix() {
        val state = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val roll5 = LudoRulesEngine.computeLegalMoves(state, 0, 5)
        assertTrue(roll5.isEmpty())

        val roll6 = LudoRulesEngine.computeLegalMoves(state, 0, 6)
        assertEquals(4, roll6.size)
        assertTrue(roll6.all { it.isExit && it.toSteps == 0 })
    }

    @Test
    fun threeConsecutiveSixesCancelTurnCleanly() {
        var state = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        state = state.copy(consecutiveSixes = 2, currentTurnIndex = 0)
        val outcome = LudoRulesEngine.applyDiceRoll(state, 6)
        assertTrue(outcome.cancelledByThreeSixes)
        assertEquals(1, outcome.state.currentTurnIndex)
        assertEquals(0, outcome.state.consecutiveSixes)
    }

    @Test
    fun safeStarSquarePreventsCapture() {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 4) else t })
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t ->
                    // Green global 8 == Red steps 8 -> Green steps = (8 - 13 + 52) % 52 = 47
                    if (i == 0) t.copy(steps = 47) else t
                })
                else -> p
            }
        }
        val state = base.copy(players = players, diceValue = 4)
        val moves = LudoRulesEngine.computeLegalMoves(state, 0, 4)
        val starMove = moves.first { it.tokenId == 0 }
        assertTrue(starMove.isSafeLanding)
        assertFalse(starMove.isCapture)
    }

    @Test
    fun captureAwardsPointsAndBonusRoll() {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 1) else t })
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t ->
                    // Red steps 5 -> global 5; Green steps = (5 - 13 + 52) % 52 = 44
                    if (i == 0) t.copy(steps = 44) else t
                })
                else -> p
            }
        }
        val state = base.copy(players = players, diceValue = 4)
        val move = LudoRulesEngine.computeLegalMoves(state, 0, 4).first { it.tokenId == 0 }
        assertTrue(move.isCapture)

        val result = LudoRulesEngine.applyMove(state, move)
        assertTrue(result.bonusRollGranted)
        assertEquals(0, result.state.currentTurnIndex)
        assertEquals(-1, result.state.players[1].tokens[0].steps)
        assertEquals(1, result.state.players[0].captures)
        assertTrue(result.state.players[0].score >= LudoRulesEngine.POINTS_CAPTURE)
    }

    @Test
    fun exactDiceRollRequiredForHomeEntryAndWinDetection() {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val players = base.players.map { p ->
            if (p.seatIndex == 0) {
                p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 56),
                        p.tokens[1].copy(steps = 56),
                        p.tokens[2].copy(steps = 56),
                        p.tokens[3].copy(steps = 54)
                    )
                )
            } else p
        }
        val state = base.copy(players = players, diceValue = 3)
        assertTrue(LudoRulesEngine.computeLegalMoves(state, 0, 3).isEmpty())

        val winMove = LudoRulesEngine.computeLegalMoves(state.copy(diceValue = 2), 0, 2).first()
        assertTrue(winMove.isHomeEntry)
        val outcome = LudoRulesEngine.applyMove(state.copy(diceValue = 2), winMove)
        assertTrue(outcome.playerJustFinished)
        assertTrue(outcome.matchFinished)
        assertEquals(0, outcome.state.winnerSeatIndex)
    }

    @Test
    fun hardAiPrioritizesCaptureOverPlainAdvance() {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 1),  // Can capture Green at global 5 on roll 4
                        p.tokens[1].copy(steps = 20), // Plain move
                        p.tokens[2].copy(steps = -1),
                        p.tokens[3].copy(steps = -1)
                    )
                )
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 44) else t })
                else -> p
            }
        }
        val rolled = LudoRulesEngine.applyDiceRoll(base.copy(players = players), 4).state
        val chosen = LudoAiEngine.chooseMove(rolled, Difficulty.HARD, Random(1))
        assertEquals(0, chosen?.tokenId)
        assertTrue(chosen?.isCapture == true)
    }

    @Test
    fun doubleDiceOffersIndividualAndCombinedMovesAndRetainsRemainingDie() {
        val base = LudoRulesEngine.createInitialGame(
            seats = baseSeats(),
            rulesPreset = RulesPreset.INTERNATIONAL,
            matchMode = MatchMode.OFFLINE,
            doubleDiceEnabled = true
        )
        val players = base.players.map { p ->
            if (p.seatIndex == 0) {
                p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 2) else t })
            } else p
        }
        val rollOutcome = LudoRulesEngine.applyMultipleDiceRoll(base.copy(players = players), listOf(2, 4))
        val legal = rollOutcome.state.legalMoves
        assertEquals(TurnPhase.WAIT_MOVE, rollOutcome.state.phase)
        assertTrue(legal.any { it.toSteps == 4 && it.consumedDice == listOf(2) })
        assertTrue(legal.any { it.toSteps == 6 && it.consumedDice == listOf(4) })
        assertTrue(legal.any { it.toSteps == 8 && it.consumedDice == listOf(2, 4) && it.diceLabel == "2+4=6" })

        // Spend only the 2 -> player keeps turn with remaining die 4
        val firstMove = legal.first { it.consumedDice == listOf(2) }
        val afterFirst = LudoRulesEngine.applyMove(rollOutcome.state, firstMove)
        assertTrue(afterFirst.remainingDiceFollowUp)
        assertEquals(0, afterFirst.state.currentTurnIndex)
        assertEquals(listOf(4), afterFirst.state.remainingDice)
        assertEquals(TurnPhase.WAIT_MOVE, afterFirst.state.phase)
    }

    @Test
    fun riskRadarDetectsSingleAndDoubleDiceCaptureRanges() {
        val baseSingle = LudoRulesEngine.createInitialGame(
            baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE, doubleDiceEnabled = false
        )
        // Red at steps 10 (global 10, unprotected); Green at steps 40 -> global (13+40)%52 = 1 (distance 9!)
        val players = baseSingle.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 10) else t })
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 40) else t })
                else -> p
            }
        }
        val singleThreats = LudoRulesEngine.computeDangerThreats(baseSingle.copy(players = players), 0)
        assertTrue(singleThreats.isEmpty()) // 9 steps away is outside 1..6 single die range

        val doubleState = baseSingle.copy(players = players, doubleDiceEnabled = true)
        val doubleThreats = LudoRulesEngine.computeDangerThreats(doubleState, 0)
        assertEquals(1, doubleThreats[10]) // 9 steps away IS inside 1..12 double dice range
    }

    @Test
    fun aiCoachAndFallbackAdapterReturnConciseCaptureAdvice() {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 1) else t })
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 44) else t })
                else -> p
            }
        }
        val rolled = LudoRulesEngine.applyDiceRoll(base.copy(players = players), 4).state
        val localAdvice = AiConnectorAdapter.getCoachRecommendation(rolled, externalAdapterEnabled = false)
        assertNotNull(localAdvice)
        assertEquals(0, localAdvice?.tokenId)
        assertTrue(localAdvice?.headline?.contains("Capture") == true)
        assertEquals("Local Balanced • 0ms", localAdvice?.sourceLabel)

        val fallbackAdvice = AiConnectorAdapter.getCoachRecommendation(rolled, externalAdapterEnabled = true)
        assertEquals("Safe Local Fallback", fallbackAdvice?.sourceLabel)
    }

    @Test
    fun postMatchRecapIncludesBilingualHeadlinesAndStats() {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val players = base.players.map { p ->
            if (p.seatIndex == 0) {
                p.copy(score = 420, captures = 3, sixesRolled = 5, finishRank = 1)
            } else {
                p.copy(score = 180, captures = 1, sixesRolled = 3)
            }
        }
        val recap = LudoAiEngine.generatePostMatchRecap(base.copy(players = players))
        assertEquals("Red", recap.mvpName)
        assertEquals(6, recap.totalCaptures)
        assertEquals(14, recap.totalSixes)
        assertTrue(recap.headline.contains("420"))
        assertTrue(recap.headlineUrdu.isNotBlank())
        assertTrue(recap.turningPointUrdu.isNotBlank())
    }

    @Test
    fun allSixDrillsMatchHardAiOptimalChoice() {
        val drills = AiDrillEngine.buildDrills()
        assertEquals(6, drills.size)
        drills.forEach { drill ->
            val evaluated = LudoAiEngine.evaluateAllMoves(drill.initialState, AiPersonality.BALANCED)
            assertTrue("Drill ${drill.id} must have legal moves", evaluated.isNotEmpty())
            val best = evaluated.first()
            assertEquals(
                "Drill ${drill.id} optimal token should match Hard Balanced AI best (${best.move.tokenId}, ${best.move.diceLabel}, reason=${best.summaryTag})",
                drill.optimalTokenId,
                best.move.tokenId
            )
            if (drill.optimalDiceLabel != null) {
                assertEquals(
                    "Drill ${drill.id} optimal die label should match Hard Balanced AI best",
                    drill.optimalDiceLabel,
                    best.move.diceLabel
                )
            }
        }
    }

    @Test
    fun compareDifficultiesAndDetailedThreatsWorkDeterministically() {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 18), // global 18, threatened by Green at global 16 (dist 2)
                        p.tokens[1].copy(steps = 10),
                        p.tokens[2].copy(steps = -1),
                        p.tokens[3].copy(steps = -1)
                    )
                )
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 3) else t })
                else -> p
            }
        }
        val state = LudoRulesEngine.applyDiceRoll(base.copy(players = players), 3).state
        val comparisons = LudoAiEngine.compareDifficulties(state, AiPersonality.BALANCED)
        assertEquals(3, comparisons.size)
        assertEquals(listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD), comparisons.map { it.difficulty })

        val threats = LudoAiEngine.detailedThreats(state, seatIndex = 0)
        assertEquals(1, threats.size)
        assertEquals(0, threats.first().myTokenId)
        assertEquals(PlayerColor.GREEN, threats.first().attackerColor)
        assertEquals(2, threats.first().distanceSteps)
    }

    @Test
    fun personalityWeightsChangeCaptureEvaluationScore() {
        val captureDrill = AiDrillEngine.buildDrills().first { it.id == "drill_capture_bonus" }
        val aggressiveTop = LudoAiEngine.evaluateAllMoves(captureDrill.initialState, AiPersonality.AGGRESSIVE).first()
        val defenderTop = LudoAiEngine.evaluateAllMoves(captureDrill.initialState, AiPersonality.DEFENDER).first()
        assertTrue(aggressiveTop.totalScore > defenderTop.totalScore)
    }

    @Test
    fun arenaSimulationCompletesWithValidTotals() {
        val summary = AiDrillEngine.runArenaSimulation(
            games = 6,
            doubleDice = false,
            customHardPersonality = AiPersonality.AGGRESSIVE,
            seed = 42
        )
        assertEquals(6, summary.gamesSimulated)
        assertEquals(6, summary.winsByDifficulty.values.sum())
        assertTrue(summary.avgTurnsPerGame > 0f)
        assertTrue(summary.avgCapturesByDifficulty.values.all { it >= 0f })
        assertTrue(summary.durationMs >= 1L)
    }
}
