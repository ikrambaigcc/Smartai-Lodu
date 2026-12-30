package com.example.engine

import com.example.model.GameSnapshot
import com.example.model.GameState
import com.example.model.MatchMode
import com.example.model.MoveOption
import com.example.model.PlayerColor
import com.example.model.PlayerState
import com.example.model.RulesPreset
import com.example.model.ScoreSnapshot
import com.example.model.SeatConfig
import com.example.model.TurnPhase

/**
 * Pure deterministic International Ludo rules & scoring engine supporting
 * both Single Die (1..6) and Double Dice (two 1..6 dice, individual or combined).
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
        val remainingDiceFollowUp: Boolean,
        val capturedNames: List<String>,
        val playerJustFinished: Boolean,
        val matchFinished: Boolean
    )

    fun createInitialGame(
        seats: List<SeatConfig>,
        rulesPreset: RulesPreset,
        matchMode: MatchMode,
        doubleDiceEnabled: Boolean = false,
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
        val modeSuffix = if (doubleDiceEnabled) " • Double Dice ON" else " • Single 1–6 Die"
        return GameState(
            players = players,
            currentTurnIndex = 0,
            diceValue = null,
            diceValues = emptyList(),
            remainingDice = emptyList(),
            lastDiceRoll = null,
            consecutiveSixes = 0,
            doubleDiceEnabled = doubleDiceEnabled,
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
            moveLog = listOf("Match started with ${players.size} players (${rulesPreset.label}$modeSuffix).")
        )
    }

    fun snapshot(state: GameState): GameSnapshot = GameSnapshot(
        players = state.players.map { p -> p.copy(tokens = p.tokens.map { it.copy() }) },
        currentTurnIndex = state.currentTurnIndex,
        diceValue = state.diceValue,
        diceValues = state.diceValues,
        remainingDice = state.remainingDice,
        consecutiveSixes = state.consecutiveSixes,
        phase = state.phase,
        legalMoves = state.legalMoves,
        turnNumber = state.turnNumber,
        finishedOrder = state.finishedOrder
    )

    fun restoreSnapshot(state: GameState, snap: GameSnapshot): GameState {
        val base = state.copy(
            players = snap.players,
            currentTurnIndex = snap.currentTurnIndex,
            diceValue = snap.diceValue,
            diceValues = snap.diceValues,
            remainingDice = snap.remainingDice,
            consecutiveSixes = snap.consecutiveSixes,
            phase = snap.phase,
            legalMoves = snap.legalMoves,
            turnNumber = snap.turnNumber,
            finishedOrder = snap.finishedOrder,
            winnerSeatIndex = null,
            canUndo = false
        )
        return base.copy(dangerThreats = computeDangerThreats(base, base.currentTurnIndex))
    }

    fun computeLegalMoves(
        state: GameState,
        seatIndex: Int,
        dice: Int
    ): List<MoveOption> = computeMovesForSingleDie(state, seatIndex, dice, listOf(dice), dice.toString())

    fun computeLegalMovesForDice(
        state: GameState,
        seatIndex: Int,
        remainingDice: List<Int>
    ): List<MoveOption> {
        if (remainingDice.isEmpty()) return emptyList()
        if (remainingDice.size == 1) {
            val d = remainingDice.first()
            return computeMovesForSingleDie(state, seatIndex, d, listOf(d), d.toString())
        }

        val options = mutableListOf<MoveOption>()
        // Individual distinct die values
        val distinct = remainingDice.distinct()
        for (d in distinct) {
            options += computeMovesForSingleDie(state, seatIndex, d, listOf(d), d.toString())
        }
        // Combined sum option for active tokens on the board
        val d1 = remainingDice[0]
        val d2 = remainingDice[1]
        val sum = d1 + d2
        options += computeMovesForSingleDie(
            state = state,
            seatIndex = seatIndex,
            diceAmount = sum,
            consumedDice = listOf(d1, d2),
            diceLabel = "$d1+$d2=$sum",
            allowYardExit = false
        )

        // Deduplicate identical (tokenId, toSteps) keeping the simplest die label (single before combined)
        return options.distinctBy { Triple(it.seatIndex, it.tokenId, it.toSteps) }
    }

    private fun computeMovesForSingleDie(
        state: GameState,
        seatIndex: Int,
        diceAmount: Int,
        consumedDice: List<Int>,
        diceLabel: String,
        allowYardExit: Boolean = true
    ): List<MoveOption> {
        val player = state.players.getOrNull(seatIndex) ?: return emptyList()
        if (player.hasFinished || diceAmount !in 1..12) return emptyList()

        val options = mutableListOf<MoveOption>()
        for (token in player.tokens) {
            if (token.isHome) continue
            val targetSteps: Int? = when {
                token.inYard -> if (allowYardExit && diceAmount == 6) 0 else null
                else -> {
                    val candidate = token.steps + diceAmount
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
                scoreGain = scoreGain,
                consumedDice = consumedDice,
                diceLabel = diceLabel
            )
        }
        return options
    }

    fun applyDiceRoll(state: GameState, dice: Int): RollOutcome {
        return applyMultipleDiceRoll(state, listOf(dice))
    }

    fun applyMultipleDiceRoll(state: GameState, rolledDice: List<Int>): RollOutcome {
        val player = state.activePlayer ?: return RollOutcome(state)
        val diceList = rolledDice.filter { it in 1..6 }.ifEmpty { listOf(1) }
        val isSingle = diceList.size == 1
        val primaryDie = diceList.first()
        val isDoubles = !isSingle && diceList[0] == diceList[1]
        val hasSix = diceList.any { it == 6 }
        val isDoubleSix = !isSingle && diceList[0] == 6 && diceList[1] == 6
        val countsAsBonusRoll = if (isSingle) primaryDie == 6 else (isDoubles || hasSix)
        val countsAsSixStreak = if (isSingle) primaryDie == 6 else isDoubleSix
        val newConsecutiveSixes = if (countsAsSixStreak) state.consecutiveSixes + 1 else 0

        val sixesGained = diceList.count { it == 6 }
        val updatedPlayers = state.players.map {
            if (it.seatIndex == player.seatIndex && sixesGained > 0) {
                it.copy(sixesRolled = it.sixesRolled + sixesGained)
            } else it
        }

        // Three consecutive 6s (or double-6s) cancels cleanly
        if (countsAsSixStreak && newConsecutiveSixes >= 3 && state.rulesPreset.cancelThreeSixes) {
            val nextIdx = nextActiveSeatIndex(updatedPlayers, player.seatIndex)
            val label = if (isSingle) "3 consecutive 6s" else "3 consecutive double-6s"
            val logLine = "${player.name} rolled $label — turn forfeited!"
            val nextState = state.copy(
                players = updatedPlayers,
                diceValue = primaryDie,
                diceValues = diceList,
                remainingDice = emptyList(),
                lastDiceRoll = diceList.sum(),
                consecutiveSixes = 0,
                currentTurnIndex = nextIdx,
                phase = TurnPhase.WAIT_ROLL,
                legalMoves = emptyList(),
                aiCoachAdvice = null,
                turnNumber = state.turnNumber + 1,
                turnTimeRemaining = 20,
                moveLog = (listOf(logLine) + state.moveLog).take(30)
            )
            return RollOutcome(
                state = nextState.copy(dangerThreats = computeDangerThreats(nextState, nextIdx)),
                cancelledByThreeSixes = true,
                message = logLine
            )
        }

        val stateWithDice = state.copy(
            players = updatedPlayers,
            diceValue = primaryDie,
            diceValues = diceList,
            remainingDice = diceList,
            lastDiceRoll = diceList.sum(),
            consecutiveSixes = newConsecutiveSixes
        )
        val legal = computeLegalMovesForDice(stateWithDice, player.seatIndex, diceList)

        if (legal.isEmpty()) {
            val nextIdx = if (countsAsBonusRoll) player.seatIndex else nextActiveSeatIndex(updatedPlayers, player.seatIndex)
            val diceText = if (isSingle) "$primaryDie" else "${diceList[0]} & ${diceList[1]}"
            val logLine = if (countsAsBonusRoll) {
                "${player.name} rolled $diceText but no legal move — bonus roll!"
            } else {
                "${player.name} rolled $diceText — no legal moves, skipped."
            }
            val nextState = stateWithDice.copy(
                currentTurnIndex = nextIdx,
                remainingDice = emptyList(),
                phase = TurnPhase.WAIT_ROLL,
                legalMoves = emptyList(),
                aiCoachAdvice = null,
                consecutiveSixes = if (countsAsBonusRoll) newConsecutiveSixes else 0,
                turnNumber = state.turnNumber + 1,
                turnTimeRemaining = 20,
                moveLog = (listOf(logLine) + state.moveLog).take(30)
            )
            return RollOutcome(
                state = nextState.copy(dangerThreats = computeDangerThreats(nextState, nextIdx)),
                autoSkipped = true,
                bonusSix = countsAsBonusRoll,
                message = logLine
            )
        }

        val threats = computeDangerThreats(stateWithDice, player.seatIndex)
        return RollOutcome(
            state = stateWithDice.copy(
                phase = TurnPhase.WAIT_MOVE,
                legalMoves = legal,
                dangerThreats = threats,
                turnTimeRemaining = 20
            ),
            bonusSix = countsAsBonusRoll
        )
    }

    fun applyMove(state: GameState, move: MoveOption): MoveOutcome {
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

        // Update score breakdown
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

        val unfinishedSeats = updatedPlayers.filter { !it.hasFinished }
        val matchFinished = if (state.continueForRankings) {
            unfinishedSeats.size <= 1
        } else {
            finishedOrder.isNotEmpty() || unfinishedSeats.size <= 1
        }

        if (matchFinished && unfinishedSeats.size == 1) {
            val lastSeat = unfinishedSeats.first()
            if (lastSeat.seatIndex !in finishedOrder) {
                finishedOrder += lastSeat.seatIndex
                updatedPlayers[lastSeat.seatIndex] = lastSeat.copy(finishRank = finishedOrder.size)
            }
        }

        // Remove consumed dice cleanly for Double Dice turns
        val newRemainingDice = state.remainingDice.toMutableList().apply {
            val toConsume = if (move.consumedDice.isNotEmpty()) move.consumedDice else listOf(state.diceValue ?: 0)
            for (d in toConsume) {
                val idx = indexOf(d)
                if (idx >= 0) removeAt(idx)
            }
        }

        val intermediateState = state.copy(
            players = updatedPlayers,
            remainingDice = newRemainingDice,
            finishedOrder = finishedOrder,
            scoreBreakdowns = updatedBreakdowns
        )

        val followUpMoves = if (!matchFinished && !playerJustFinished && newRemainingDice.isNotEmpty()) {
            computeLegalMovesForDice(intermediateState, move.seatIndex, newRemainingDice)
        } else emptyList()

        val hasFollowUp = followUpMoves.isNotEmpty()

        // Bonus roll evaluation
        val rolledSix = if (state.diceValues.isNotEmpty()) {
            state.diceValues.any { it == 6 } || (state.diceValues.size == 2 && state.diceValues[0] == state.diceValues[1])
        } else state.diceValue == 6
        val bonusFromCapture = move.isCapture && state.rulesPreset.bonusOnCapture
        val bonusFromHome = move.isHomeEntry && state.rulesPreset.bonusOnHome && !moverAfter.hasFinished
        val bonusRollGranted = !matchFinished && !playerJustFinished && !hasFollowUp &&
            (rolledSix || bonusFromCapture || bonusFromHome)

        val nextTurnIndex = when {
            matchFinished -> finishedOrder.firstOrNull() ?: move.seatIndex
            hasFollowUp -> move.seatIndex
            bonusRollGranted -> move.seatIndex
            else -> nextActiveSeatIndex(updatedPlayers, move.seatIndex)
        }

        val logLine = buildString {
            append(moverAfter.name)
            if (move.diceLabel.isNotBlank()) append(" [${move.diceLabel}]")
            when {
                move.isExit -> append(" launched a token (+$POINTS_EXIT_YARD)")
                move.isHomeEntry -> append(" reached HOME! (+$POINTS_HOME_ENTRY)")
                else -> append(" moved ${move.toSteps - move.fromSteps} steps")
            }
            if (move.isCapture) append(" • CAPTURED ${capturedNames.distinct().joinToString()}! (+${move.capturedCount * POINTS_CAPTURE})")
            else if (move.isSafeLanding && !move.isExit) append(" • Safe star (+$POINTS_SAFE_LANDING)")
            if (playerJustFinished) append(" • FINISHED #${finishedOrder.indexOf(move.seatIndex) + 1}!")
            else if (hasFollowUp) append(" • Next die ready (${newRemainingDice.joinToString()})")
            else if (bonusRollGranted) append(" • Bonus roll!")
        }

        val nextStateBase = intermediateState.copy(
            currentTurnIndex = nextTurnIndex,
            diceValue = when {
                matchFinished -> state.diceValue
                hasFollowUp -> newRemainingDice.firstOrNull()
                else -> null
            },
            remainingDice = if (hasFollowUp) newRemainingDice else emptyList(),
            consecutiveSixes = if (rolledSix && (bonusRollGranted || hasFollowUp)) state.consecutiveSixes else 0,
            phase = when {
                matchFinished -> TurnPhase.MATCH_FINISHED
                hasFollowUp -> TurnPhase.WAIT_MOVE
                else -> TurnPhase.WAIT_ROLL
            },
            legalMoves = if (hasFollowUp) followUpMoves else emptyList(),
            aiCoachAdvice = null,
            turnNumber = if (hasFollowUp) state.turnNumber else state.turnNumber + 1,
            turnTimeRemaining = 20,
            moveLog = (listOf(logLine) + state.moveLog).take(30),
            winnerSeatIndex = finishedOrder.firstOrNull(),
            lastMoveTokenKey = "${move.seatIndex}_${move.tokenId}"
        )

        val finalState = nextStateBase.copy(
            dangerThreats = if (matchFinished) emptyMap() else computeDangerThreats(nextStateBase, nextTurnIndex)
        )

        return MoveOutcome(
            state = finalState,
            move = move,
            bonusRollGranted = bonusRollGranted,
            remainingDiceFollowUp = hasFollowUp,
            capturedNames = capturedNames.distinct(),
            playerJustFinished = playerJustFinished,
            matchFinished = matchFinished
        )
    }

    /**
     * Risk & Capture Radar: returns map of global track square -> number of opponent tokens
     * that can capture our unprotected token at that square within 1..6 (or 2..12 in Double Dice).
     */
    fun computeDangerThreats(state: GameState, seatIndex: Int): Map<Int, Int> {
        val me = state.players.getOrNull(seatIndex) ?: return emptyMap()
        if (me.hasFinished) return emptyMap()
        val maxReach = if (state.doubleDiceEnabled) 12 else 6
        val threats = mutableMapOf<Int, Int>()

        for (tok in me.tokens) {
            if (!tok.onMainTrack) continue
            val myGlobal = LudoBoardLayout.toGlobalTrackIndex(me.color, tok.steps) ?: continue
            if (LudoBoardLayout.isSafeGlobalIndex(myGlobal)) continue
            val count = countThreatsAtGlobal(state, seatIndex, myGlobal, maxReach)
            if (count > 0) {
                threats[myGlobal] = count
            }
        }
        return threats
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

    fun countThreatsAtGlobal(
        state: GameState,
        mySeatIndex: Int,
        globalIndex: Int,
        maxReach: Int = if (state.doubleDiceEnabled) 12 else 6
    ): Int {
        if (LudoBoardLayout.isSafeGlobalIndex(globalIndex)) return 0
        return state.players
            .filter { it.seatIndex != mySeatIndex && !it.hasFinished }
            .sumOf { opp ->
                opp.tokens.count { tok ->
                    if (!tok.onMainTrack) return@count false
                    val oppGlobal = LudoBoardLayout.toGlobalTrackIndex(opp.color, tok.steps) ?: return@count false
                    val dist = (globalIndex - oppGlobal + LudoBoardLayout.TRACK_LENGTH) % LudoBoardLayout.TRACK_LENGTH
                    dist in 1..maxReach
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
