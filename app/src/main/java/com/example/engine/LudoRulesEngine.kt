package com.example.engine

import com.example.model.GameSnapshot
import com.example.model.GameState
import com.example.model.MoveOption
import com.example.model.PlayerColor
import com.example.model.PlayerState
import com.example.model.RulesPreset
import com.example.model.ScoreSnapshot
import com.example.model.SeatConfig
import com.example.model.TurnPhase

/**
 * Pure deterministic International Ludo rules & scoring engine.
 * Zero Android dependencies so it can be unit-tested directly on the JVM.
 */
object LudoRulesEngine {
    const val POINTS_EXIT_YARD = 10
    const val POINTS_PER_STEP = 1
    const val POINTS_SAFE_LANDING = 8
    const val POINTS_CAPTURE = 50
    const val POINTS_HOME_ENTRY = 100
    const val POINTS_WIN_FIRST = 200
    const val POINTS_WIN_SECOND = 100
    const val POINTS_WIN_THIRD = 50

    data class RollOutcome(
        val state: GameState,
        val cancelledByThreeSixes: Boolean = false,
        val autoSkipped: Boolean = false,
        val bonusSix: Boolean = false,
        val message: String? = null
    )

    data class MoveOutcome(
        val state: GameState,
        val move: MoveOption,
        val bonusRollGranted: Boolean,
        val capturedNames: List<String>,
        val playerJustFinished: Boolean,
        val matchFinished: Boolean
    )

    fun createInitialGame(
        seats: List<SeatConfig>,
        rulesPreset: RulesPreset,
        matchMode: com.example.model.MatchMode,
        roomCode: String? = null,
        isOnlineFallback: Boolean = false
    ): GameState {
        val players = seats.mapIndexed { idx, seat ->
            PlayerState(
                seatIndex = idx,
                color = seat.color,
                name = seat.name.ifBlank { seat.color.defaultName },
                isAi = seat.isAi,
                difficulty = seat.difficulty,
                avatarPath = seat.avatarPath,
                profileId = seat.profileId
            )
        }
        return GameState(
            players = players,
            currentTurnIndex = 0,
            diceValue = null,
            lastDiceRoll = null,
            consecutiveSixes = 0,
            phase = TurnPhase.WAIT_ROLL,
            legalMoves = emptyList(),
            turnNumber = 1,
            elapsedSeconds = 0L,
            turnTimeRemaining = 20,
            rulesPreset = rulesPreset,
            matchMode = matchMode,
            roomCode = roomCode,
            isOnlineFallback = isOnlineFallback,
            scoreBreakdowns = players.associate { it.seatIndex to ScoreSnapshot() },
            moveLog = listOf("Match started with ${players.size} players (${rulesPreset.label}).")
        )
    }

    fun snapshot(state: GameState): GameSnapshot = GameSnapshot(
        players = state.players.map { p -> p.copy(tokens = p.tokens.map { it.copy() }) },
        currentTurnIndex = state.currentTurnIndex,
        diceValue = state.diceValue,
        consecutiveSixes = state.consecutiveSixes,
        phase = state.phase,
        legalMoves = state.legalMoves,
        turnNumber = state.turnNumber,
        finishedOrder = state.finishedOrder
    )

    fun restoreSnapshot(state: GameState, snap: GameSnapshot): GameState {
        return state.copy(
            players = snap.players,
            currentTurnIndex = snap.currentTurnIndex,
            diceValue = snap.diceValue,
            consecutiveSixes = snap.consecutiveSixes,
            phase = snap.phase,
            legalMoves = snap.legalMoves,
            turnNumber = snap.turnNumber,
            finishedOrder = snap.finishedOrder,
            winnerSeatIndex = null,
            canUndo = false
        )
    }

    fun computeLegalMoves(
        state: GameState,
        seatIndex: Int,
        dice: Int
    ): List<MoveOption> {
        val player = state.players.getOrNull(seatIndex) ?: return emptyList()
        if (player.hasFinished || dice !in 1..6) return emptyList()

        val options = mutableListOf<MoveOption>()
        for (token in player.tokens) {
            if (token.isHome) continue
            val targetSteps: Int? = when {
                token.inYard -> if (dice == 6) 0 else null
                else -> {
                    val candidate = token.steps + dice
                    when {
                        candidate < LudoBoardLayout.MAX_STEPS -> candidate
                        candidate == LudoBoardLayout.MAX_STEPS -> candidate
                        !state.rulesPreset.exactHomeEntry && token.steps in 50..55 -> LudoBoardLayout.MAX_STEPS
                        else -> null
                    }
                }
            }
            if (targetSteps == null) continue

            val isExit = token.inYard && targetSteps == 0
            val isHomeEntry = targetSteps == LudoBoardLayout.MAX_STEPS
            val targetGlobal = LudoBoardLayout.toGlobalTrackIndex(player.color, targetSteps)
            val isSafeLanding = targetGlobal != null && LudoBoardLayout.isSafeGlobalIndex(targetGlobal)

            var capturedCount = 0
            if (targetGlobal != null && !isSafeLanding) {
                capturedCount = state.players
                    .filter { it.seatIndex != seatIndex }
                    .sumOf { opp ->
                        opp.tokens.count { oppToken ->
                            oppToken.onMainTrack &&
                                LudoBoardLayout.toGlobalTrackIndex(opp.color, oppToken.steps) == targetGlobal
                        }
                    }
            }

            val distanceGain = if (isExit) 1 else (targetSteps - token.steps)
            val scoreGain = (if (isExit) POINTS_EXIT_YARD else distanceGain * POINTS_PER_STEP) +
                (if (isSafeLanding && !isExit) POINTS_SAFE_LANDING else 0) +
                (capturedCount * POINTS_CAPTURE) +
                (if (isHomeEntry) POINTS_HOME_ENTRY else 0)

            options += MoveOption(
                seatIndex = seatIndex,
                tokenId = token.id,
                fromSteps = token.steps,
                toSteps = targetSteps,
                isExit = isExit,
                isCapture = capturedCount > 0,
                capturedCount = capturedCount,
                isSafeLanding = isSafeLanding,
                isHomeEntry = isHomeEntry,
                scoreGain = scoreGain
            )
        }
        return options
    }

    fun applyDiceRoll(state: GameState, dice: Int): RollOutcome {
        val player = state.activePlayer ?: return RollOutcome(state)
        val newConsecutiveSixes = if (dice == 6) state.consecutiveSixes + 1 else 0
        val updatedPlayers = state.players.map {
            if (it.seatIndex == player.seatIndex && dice == 6) {
                it.copy(sixesRolled = it.sixesRolled + 1)
            } else it
        }

        // Three consecutive 6s rule cancels the third roll cleanly.
        if (dice == 6 && newConsecutiveSixes >= 3 && state.rulesPreset.cancelThreeSixes) {
            val nextIdx = nextActiveSeatIndex(updatedPlayers, player.seatIndex)
            val logLine = "${player.name} rolled 3 consecutive 6s — turn forfeited!"
            return RollOutcome(
                state = state.copy(
                    players = updatedPlayers,
                    diceValue = 6,
                    lastDiceRoll = 6,
                    consecutiveSixes = 0,
                    currentTurnIndex = nextIdx,
                    phase = TurnPhase.WAIT_ROLL,
                    legalMoves = emptyList(),
                    turnNumber = state.turnNumber + 1,
                    turnTimeRemaining = 20,
                    moveLog = (listOf(logLine) + state.moveLog).take(30)
                ),
                cancelledByThreeSixes = true,
                message = logLine
            )
        }

        val stateWithDice = state.copy(
            players = updatedPlayers,
            diceValue = dice,
            lastDiceRoll = dice,
            consecutiveSixes = newConsecutiveSixes
        )
        val legal = computeLegalMoves(stateWithDice, player.seatIndex, dice)

        if (legal.isEmpty()) {
            val nextIdx = if (dice == 6) player.seatIndex else nextActiveSeatIndex(updatedPlayers, player.seatIndex)
            val logLine = if (dice == 6) {
                "${player.name} rolled 6 but no legal move — bonus roll!"
            } else {
                "${player.name} rolled $dice — no legal moves, skipped."
            }
            return RollOutcome(
                state = stateWithDice.copy(
                    currentTurnIndex = nextIdx,
                    phase = TurnPhase.WAIT_ROLL,
                    legalMoves = emptyList(),
                    consecutiveSixes = if (dice == 6) newConsecutiveSixes else 0,
                    turnNumber = state.turnNumber + 1,
                    turnTimeRemaining = 20,
                    moveLog = (listOf(logLine) + state.moveLog).take(30)
                ),
                autoSkipped = true,
                bonusSix = dice == 6,
                message = logLine
            )
        }

        return RollOutcome(
            state = stateWithDice.copy(
                phase = TurnPhase.WAIT_MOVE,
                legalMoves = legal,
                turnTimeRemaining = 20
            ),
            bonusSix = dice == 6
        )
    }

    fun applyMove(state: GameState, move: MoveOption): MoveOutcome {
        val dice = state.diceValue ?: 1
        val targetGlobal = LudoBoardLayout.toGlobalTrackIndex(
            state.players[move.seatIndex].color,
            move.toSteps
        )

        val capturedNames = mutableListOf<String>()
        val updatedPlayers = state.players.map { p ->
            when {
                p.seatIndex == move.seatIndex -> {
                    val newTokens = p.tokens.map { tok ->
                        if (tok.id == move.tokenId) tok.copy(steps = move.toSteps) else tok
                    }
                    p.copy(
                        tokens = newTokens,
                        score = p.score + move.scoreGain,
                        captures = p.captures + move.capturedCount
                    )
                }
                targetGlobal != null && !move.isSafeLanding -> {
                    var hitCount = 0
                    val newTokens = p.tokens.map { tok ->
                        val tokGlobal = LudoBoardLayout.toGlobalTrackIndex(p.color, tok.steps)
                        if (tok.onMainTrack && tokGlobal == targetGlobal) {
                            hitCount++
                            capturedNames += p.name
                            tok.copy(steps = -1)
                        } else tok
                    }
                    if (hitCount > 0) {
                        p.copy(tokens = newTokens, timesCaptured = p.timesCaptured + hitCount)
                    } else p
                }
                else -> p
            }
        }.toMutableList()

        // Update score breakdown for moving player
        val prevBreakdown = state.scoreBreakdowns[move.seatIndex] ?: ScoreSnapshot()
        var newBreakdown = prevBreakdown.copy(
            exitBonus = prevBreakdown.exitBonus + if (move.isExit) POINTS_EXIT_YARD else 0,
            distancePoints = prevBreakdown.distancePoints + if (move.isExit) 1 else (move.toSteps - move.fromSteps) * POINTS_PER_STEP,
            safeBonus = prevBreakdown.safeBonus + if (move.isSafeLanding && !move.isExit) POINTS_SAFE_LANDING else 0,
            capturePoints = prevBreakdown.capturePoints + move.capturedCount * POINTS_CAPTURE,
            homeBonus = prevBreakdown.homeBonus + if (move.isHomeEntry) POINTS_HOME_ENTRY else 0
        )

        // Check finish & rank bonus
        val finishedOrder = state.finishedOrder.toMutableList()
        val moverAfter = updatedPlayers[move.seatIndex]
        var playerJustFinished = false
        if (moverAfter.hasFinished && move.seatIndex !in finishedOrder) {
            playerJustFinished = true
            finishedOrder += move.seatIndex
            val rank = finishedOrder.size
            val rankBonus = when (rank) {
                1 -> POINTS_WIN_FIRST
                2 -> POINTS_WIN_SECOND
                3 -> POINTS_WIN_THIRD
                else -> 0
            }
            newBreakdown = newBreakdown.copy(winBonus = newBreakdown.winBonus + rankBonus)
            updatedPlayers[move.seatIndex] = moverAfter.copy(
                finishRank = rank,
                score = moverAfter.score + rankBonus
            )
        }

        val updatedBreakdowns = state.scoreBreakdowns.toMutableMap().apply {
            put(move.seatIndex, newBreakdown)
        }

        // Determine if match is complete (either first winner when not continuing for rankings, or <=1 unfinished player remains)
        val unfinishedSeats = updatedPlayers.filter { !it.hasFinished }
        val matchFinished = if (state.continueForRankings) {
            unfinishedSeats.size <= 1
        } else {
            finishedOrder.isNotEmpty() || unfinishedSeats.size <= 1
        }

        // Assign final rank to the last remaining player if match fully finished
        if (matchFinished && unfinishedSeats.size == 1) {
            val lastSeat = unfinishedSeats.first()
            if (lastSeat.seatIndex !in finishedOrder) {
                finishedOrder += lastSeat.seatIndex
                updatedPlayers[lastSeat.seatIndex] = lastSeat.copy(finishRank = finishedOrder.size)
            }
        }

        // Bonus roll rules: rolling 6, capturing an opponent, or entering Home
        val bonusFromSix = dice == 6
        val bonusFromCapture = move.isCapture && state.rulesPreset.bonusOnCapture
        val bonusFromHome = move.isHomeEntry && state.rulesPreset.bonusOnHome && !moverAfter.hasFinished
        val bonusRollGranted = !matchFinished && !playerJustFinished &&
            (bonusFromSix || bonusFromCapture || bonusFromHome)

        val nextTurnIndex = when {
            matchFinished -> finishedOrder.firstOrNull() ?: move.seatIndex
            bonusRollGranted -> move.seatIndex
            else -> nextActiveSeatIndex(updatedPlayers, move.seatIndex)
        }

        val logLine = buildString {
            append(moverAfter.name)
            when {
                move.isExit -> append(" launched a token onto the board (+$POINTS_EXIT_YARD)")
                move.isHomeEntry -> append(" reached HOME! (+$POINTS_HOME_ENTRY)")
                else -> append(" moved ${move.toSteps - move.fromSteps} steps")
            }
            if (move.isCapture) append(" • CAPTURED ${capturedNames.distinct().joinToString()}! (+${move.capturedCount * POINTS_CAPTURE})")
            else if (move.isSafeLanding && !move.isExit) append(" • Safe star (+$POINTS_SAFE_LANDING)")
            if (playerJustFinished) append(" • FINISHED #${finishedOrder.indexOf(move.seatIndex) + 1}!")
            else if (bonusRollGranted) append(" • Bonus roll!")
        }

        val nextState = state.copy(
            players = updatedPlayers,
            currentTurnIndex = nextTurnIndex,
            diceValue = if (matchFinished) state.diceValue else null,
            consecutiveSixes = if (bonusFromSix && bonusRollGranted) state.consecutiveSixes else 0,
            phase = if (matchFinished) TurnPhase.MATCH_FINISHED else TurnPhase.WAIT_ROLL,
            legalMoves = emptyList(),
            turnNumber = state.turnNumber + 1,
            turnTimeRemaining = 20,
            finishedOrder = finishedOrder,
            scoreBreakdowns = updatedBreakdowns,
            moveLog = (listOf(logLine) + state.moveLog).take(30),
            winnerSeatIndex = finishedOrder.firstOrNull(),
            lastMoveTokenKey = "${move.seatIndex}_${move.tokenId}"
        )

        return MoveOutcome(
            state = nextState,
            move = move,
            bonusRollGranted = bonusRollGranted,
            capturedNames = capturedNames.distinct(),
            playerJustFinished = playerJustFinished,
            matchFinished = matchFinished
        )
    }

    fun nextActiveSeatIndex(players: List<PlayerState>, current: Int): Int {
        if (players.isEmpty()) return 0
        for (offset in 1..players.size) {
            val candidate = (current + offset) % players.size
            if (!players[candidate].hasFinished) return candidate
        }
        return current
    }

    fun sortedRankings(state: GameState): List<PlayerState> {
        return state.players.sortedWith(
            compareBy<PlayerState>(
                { it.finishRank ?: Int.MAX_VALUE },
                { -it.tokensHome },
                { -it.score },
                { -it.tokens.sumOf { t -> t.steps.coerceAtLeast(0) } }
            )
        )
    }

    fun countThreatsAtGlobal(state: GameState, mySeatIndex: Int, globalIndex: Int): Int {
        if (LudoBoardLayout.isSafeGlobalIndex(globalIndex)) return 0
        return state.players
            .filter { it.seatIndex != mySeatIndex && !it.hasFinished }
            .sumOf { opp ->
                opp.tokens.count { tok ->
                    if (!tok.onMainTrack) return@count false
                    val oppGlobal = LudoBoardLayout.toGlobalTrackIndex(opp.color, tok.steps) ?: return@count false
                    val dist = (globalIndex - oppGlobal + LudoBoardLayout.TRACK_LENGTH) % LudoBoardLayout.TRACK_LENGTH
                    dist in 1..6
                }
            }
    }

    fun hasOpponentBlockingAhead(state: GameState, mySeatIndex: Int, targetGlobal: Int): Boolean {
        return state.players
            .filter { it.seatIndex != mySeatIndex && !it.hasFinished }
            .any { opp ->
                opp.tokens.any { tok ->
                    if (!tok.onMainTrack) return@any false
                    val oppGlobal = LudoBoardLayout.toGlobalTrackIndex(opp.color, tok.steps) ?: return@any false
                    val dist = (oppGlobal - targetGlobal + LudoBoardLayout.TRACK_LENGTH) % LudoBoardLayout.TRACK_LENGTH
                    dist in 1..6
                }
            }
    }

    fun isHomeColor(color: PlayerColor, globalIndex: Int): Boolean =
        globalIndex == color.startIndex
}
