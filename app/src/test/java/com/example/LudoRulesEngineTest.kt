package com.example

import com.example.engine.LudoAiEngine
import com.example.engine.LudoBoardLayout
import com.example.engine.LudoRulesEngine
import com.example.model.Difficulty
import com.example.model.MatchMode
import com.example.model.PlayerColor
import com.example.model.RulesPreset
import com.example.model.SeatConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
