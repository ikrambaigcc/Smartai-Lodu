package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.Room
import com.example.model.AppSettings
import com.example.model.AvatarImportResult
import com.example.model.DailyStreakInfo
import com.example.model.Difficulty
import com.example.model.DrillProgress
import com.example.model.GameState
import com.example.model.GuestRoomInfo
import com.example.model.MatchHistoryUi
import com.example.model.MatchMode
import com.example.model.PlayerColor
import com.example.model.PlayerProfileUi
import com.example.model.ReleaseManifestInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LudoRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "smartai_ludo.db"
    ).fallbackToDestructiveMigration(true).build()

    private val dao = database.ludoDao()
    private val settingsStore = SettingsStore(appContext)
    private val avatarStorage = AvatarStorage(appContext)
    private val snapshotStore = GameSnapshotStore(appContext)
    private val onlineAdapter = OnlineRoomAdapter(appContext, settingsStore)

    val settings: Flow<AppSettings> = settingsStore.settingsFlow
    val dailyStreak: Flow<DailyStreakInfo> = settingsStore.streakFlow
    val releaseManifest: Flow<ReleaseManifestInfo> = settingsStore.releaseManifestFlow
    val drillProgress: Flow<DrillProgress> = settingsStore.drillProgressFlow

    val profiles: Flow<List<PlayerProfileUi>> = dao.observeProfiles().map { list ->
        list.map { it.toUi() }
    }

    val matchHistory: Flow<List<MatchHistoryUi>> = dao.observeMatchHistory().map { list ->
        list.map { it.toUi() }
    }

    suspend fun ensureDefaultProfiles() {
        val existing = dao.getProfilesOnce()
        if (existing.isEmpty()) {
            dao.insertProfile(PlayerProfileEntity(name = "Player 1", preferredColor = PlayerColor.RED.name))
            dao.insertProfile(PlayerProfileEntity(name = "Player 2", preferredColor = PlayerColor.GREEN.name))
            dao.insertProfile(PlayerProfileEntity(name = "Player 3", preferredColor = PlayerColor.YELLOW.name))
            dao.insertProfile(PlayerProfileEntity(name = "Player 4", preferredColor = PlayerColor.BLUE.name))
        }
    }

    suspend fun saveProfile(profile: PlayerProfileUi) {
        val entity = PlayerProfileEntity(
            id = profile.id,
            name = profile.name.trim().ifBlank { "Player" },
            avatarPath = profile.avatarPath,
            preferredColor = profile.preferredColor.name,
            wins = profile.wins,
            losses = profile.losses,
            captures = profile.captures,
            highScore = profile.highScore,
            matchesPlayed = profile.matchesPlayed,
            updatedAt = System.currentTimeMillis()
        )
        if (profile.id == 0L) {
            dao.insertProfile(entity)
        } else {
            dao.updateProfile(entity)
        }
    }

    suspend fun createProfile(name: String, color: PlayerColor): Long {
        return dao.insertProfile(
            PlayerProfileEntity(
                name = name.trim().ifBlank { "Player" },
                preferredColor = color.name
            )
        )
    }

    suspend fun deleteProfile(id: Long, avatarPath: String?) {
        avatarStorage.deleteAvatar(avatarPath)
        dao.deleteProfile(id)
    }

    suspend fun importAvatarValidated(uri: Uri, keyPrefix: String): AvatarImportResult =
        avatarStorage.importAvatarValidated(uri, keyPrefix)

    fun removeAvatarFile(path: String?) = avatarStorage.deleteAvatar(path)

    suspend fun saveActiveGame(state: GameState, rotationDeg: Float, diceDisplayFace: Int) {
        snapshotStore.save(state, rotationDeg, diceDisplayFace)
    }

    suspend fun loadActiveGame(): SerializableGameSnapshot? = snapshotStore.load()

    suspend fun clearActiveGame() = snapshotStore.clear()

    suspend fun recordMatchResult(
        winnerName: String,
        winnerColor: PlayerColor,
        playerCount: Int,
        topScore: Int,
        durationSeconds: Long,
        mode: MatchMode,
        difficulty: Difficulty,
        humanOutcomes: List<HumanOutcome>
    ) {
        dao.insertMatchRecord(
            MatchRecordEntity(
                winnerName = winnerName,
                winnerColor = winnerColor.name,
                playerCount = playerCount,
                topScore = topScore,
                durationSeconds = durationSeconds,
                mode = mode.name,
                difficulty = difficulty.name
            )
        )

        val anyHumanWon = humanOutcomes.any { it.won }
        val totalHumanCaptures = humanOutcomes.sumOf { it.captures }
        val bestHumanScore = humanOutcomes.maxOfOrNull { it.score } ?: topScore
        settingsStore.recordMatchStreak(anyHumanWon, totalHumanCaptures, bestHumanScore)

        val currentProfiles = dao.getProfilesOnce().associateBy { it.id }
        for (outcome in humanOutcomes) {
            val profileId = outcome.profileId ?: continue
            val existing = currentProfiles[profileId] ?: continue
            dao.updateProfile(
                existing.copy(
                    wins = existing.wins + if (outcome.won) 1 else 0,
                    losses = existing.losses + if (!outcome.won) 1 else 0,
                    captures = existing.captures + outcome.captures,
                    highScore = maxOf(existing.highScore, outcome.score),
                    matchesPlayed = existing.matchesPlayed + 1,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsStore.update(transform)
    }

    suspend fun saveReleaseManifest(info: ReleaseManifestInfo) {
        settingsStore.saveReleaseManifest(info)
    }

    suspend fun recordDrillAttempt(drillId: String, correct: Boolean) {
        settingsStore.recordDrillAttempt(drillId, correct)
    }

    suspend fun createGuestRoom(): GuestRoomInfo = onlineAdapter.createGuestRoom()

    suspend fun joinGuestRoom(code: String): GuestRoomInfo = onlineAdapter.joinGuestRoom(code)

    suspend fun clearAllLocalData() {
        snapshotStore.clear()
        avatarStorage.clearAll()
        dao.clearMatchRecords()
        dao.clearProfiles()
        settingsStore.clearAll()
        ensureDefaultProfiles()
    }

    data class HumanOutcome(
        val profileId: Long?,
        val won: Boolean,
        val captures: Int,
        val score: Int
    )

    private fun PlayerProfileEntity.toUi(): PlayerProfileUi = PlayerProfileUi(
        id = id,
        name = name,
        avatarPath = avatarPath,
        preferredColor = PlayerColor.entries.firstOrNull { it.name == preferredColor } ?: PlayerColor.RED,
        wins = wins,
        losses = losses,
        captures = captures,
        highScore = highScore,
        matchesPlayed = matchesPlayed
    )

    private fun MatchRecordEntity.toUi(): MatchHistoryUi = MatchHistoryUi(
        id = id,
        winnerName = winnerName,
        winnerColor = PlayerColor.entries.firstOrNull { it.name == winnerColor } ?: PlayerColor.RED,
        playerCount = playerCount,
        topScore = topScore,
        durationSeconds = durationSeconds,
        mode = MatchMode.entries.firstOrNull { it.name == mode } ?: MatchMode.OFFLINE,
        difficulty = Difficulty.entries.firstOrNull { it.name == difficulty } ?: Difficulty.MEDIUM,
        timestampMillis = timestampMillis
    )
}
