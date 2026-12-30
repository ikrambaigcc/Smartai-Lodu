package com.example.data

import android.content.Context
import com.example.model.GameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Pure JSON snapshot persistence for zero-loss background survival.
 * Saves active match state on every move/roll and on ON_PAUSE/ON_STOP lifecycle events.
 */
data class SavedGameEnvelope(
    val gameStateJson: String,
    val rotationDeg: Float,
    val diceDisplayFace: Int,
    val savedAtMillis: Long
)

data class SerializableGameSnapshot(
    val players: List<SerializablePlayer>,
    val currentTurnIndex: Int,
    val diceValue: Int?,
    val lastDiceRoll: Int?,
    val consecutiveSixes: Int,
    val phaseName: String,
    val turnNumber: Int,
    val elapsedSeconds: Long,
    val turnTimeRemaining: Int,
    val rulesPresetName: String,
    val matchModeName: String,
    val roomCode: String?,
    val isOnlineFallback: Boolean,
    val finishedOrder: List<Int>,
    val continueForRankings: Boolean,
    val moveLog: List<String>,
    val winnerSeatIndex: Int?,
    val lastMoveTokenKey: String?,
    val rotationDeg: Float,
    val diceDisplayFace: Int,
    val savedAtMillis: Long
)

data class SerializablePlayer(
    val seatIndex: Int,
    val colorName: String,
    val name: String,
    val isAi: Boolean,
    val difficultyName: String,
    val avatarPath: String?,
    val profileId: Long?,
    val tokenSteps: List<Int>,
    val score: Int,
    val captures: Int,
    val timesCaptured: Int,
    val sixesRolled: Int,
    val finishRank: Int?
)

class GameSnapshotStore(context: Context) {
    private val snapshotFile = File(context.applicationContext.filesDir, "active_game_snapshot.json")
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(SerializableGameSnapshot::class.java)

    suspend fun save(
        state: GameState,
        rotationDeg: Float,
        diceDisplayFace: Int
    ) = withContext(Dispatchers.IO) {
        runCatching {
            if (state.players.isEmpty() || state.isMatchOver) {
                clearSync()
                return@runCatching
            }
            val payload = SerializableGameSnapshot(
                players = state.players.map { p ->
                    SerializablePlayer(
                        seatIndex = p.seatIndex,
                        colorName = p.color.name,
                        name = p.name,
                        isAi = p.isAi,
                        difficultyName = p.difficulty.name,
                        avatarPath = p.avatarPath,
                        profileId = p.profileId,
                        tokenSteps = p.tokens.map { it.steps },
                        score = p.score,
                        captures = p.captures,
                        timesCaptured = p.timesCaptured,
                        sixesRolled = p.sixesRolled,
                        finishRank = p.finishRank
                    )
                },
                currentTurnIndex = state.currentTurnIndex,
                diceValue = state.diceValue,
                lastDiceRoll = state.lastDiceRoll,
                consecutiveSixes = state.consecutiveSixes,
                phaseName = state.phase.name,
                turnNumber = state.turnNumber,
                elapsedSeconds = state.elapsedSeconds,
                turnTimeRemaining = state.turnTimeRemaining,
                rulesPresetName = state.rulesPreset.name,
                matchModeName = state.matchMode.name,
                roomCode = state.roomCode,
                isOnlineFallback = state.isOnlineFallback,
                finishedOrder = state.finishedOrder,
                continueForRankings = state.continueForRankings,
                moveLog = state.moveLog.take(25),
                winnerSeatIndex = state.winnerSeatIndex,
                lastMoveTokenKey = state.lastMoveTokenKey,
                rotationDeg = rotationDeg,
                diceDisplayFace = diceDisplayFace,
                savedAtMillis = System.currentTimeMillis()
            )
            val tmp = File(snapshotFile.parentFile, "active_game_snapshot.tmp")
            tmp.writeText(adapter.toJson(payload))
            if (!tmp.renameTo(snapshotFile)) {
                snapshotFile.writeText(adapter.toJson(payload))
                tmp.delete()
            }
        }
    }

    suspend fun load(): SerializableGameSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            if (!snapshotFile.exists()) return@runCatching null
            val raw = snapshotFile.readText()
            if (raw.isBlank()) return@runCatching null
            adapter.fromJson(raw)
        }.getOrNull()
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        clearSync()
    }

    private fun clearSync() {
        runCatching {
            if (snapshotFile.exists()) snapshotFile.delete()
        }
    }
}
