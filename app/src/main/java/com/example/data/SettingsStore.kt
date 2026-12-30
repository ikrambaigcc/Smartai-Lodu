package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AiPersonality
import com.example.model.AiSpeed
import com.example.model.AppSettings
import com.example.model.BoardSizePreset
import com.example.model.DailyStreakInfo
import com.example.model.DrillProgress
import com.example.model.GreetingLanguage
import com.example.model.ReleaseManifestInfo
import com.example.model.ThemeMode
import com.example.model.TokenSizePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.ludoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "smartai_ludo_settings"
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val VOICE_CALLOUT = booleanPreferencesKey("voice_callout")
        val AUDIO_VOLUME = floatPreferencesKey("audio_volume")
        val AI_SPEED = stringPreferencesKey("ai_speed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BOARD_SIZE_PRESET = stringPreferencesKey("board_size_preset")
        val BOARD_SCALE = floatPreferencesKey("board_scale")
        val TOKEN_SIZE_PRESET = stringPreferencesKey("token_size_preset")
        val TOKEN_SCALE = floatPreferencesKey("token_scale")
        val DOUBLE_DICE = booleanPreferencesKey("double_dice")
        val AI_MOVE_COACH = booleanPreferencesKey("ai_move_coach")
        val RISK_RADAR = booleanPreferencesKey("risk_radar")
        val EXTERNAL_AI_ADAPTER = booleanPreferencesKey("external_ai_adapter")
        val AI_PERSONALITY = stringPreferencesKey("ai_personality")
        val AUTO_ROTATE_BOARD = booleanPreferencesKey("auto_rotate_board")
        val AUTO_ROTATE_TO_CURRENT = booleanPreferencesKey("auto_rotate")
        val KEEP_AI_FIXED_ROTATION = booleanPreferencesKey("keep_ai_fixed_rotation")
        val SHOW_MOVE_HINTS = booleanPreferencesKey("show_move_hints")
        val CONFIRM_BEFORE_MOVE = booleanPreferencesKey("confirm_before_move")
        val TURN_TIMER = booleanPreferencesKey("turn_timer")
        val AI_AUTO_FILL = booleanPreferencesKey("ai_auto_fill")
        val OFFLINE_ONLINE_FALLBACK = booleanPreferencesKey("offline_online_fallback")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val BACKGROUND_STATE_SAVE = booleanPreferencesKey("background_state_save")
        val DEFAULT_ROTATION = floatPreferencesKey("default_rotation")
        val GREETING_LANGUAGE = stringPreferencesKey("greeting_language")
        val GUEST_SESSION_ID = stringPreferencesKey("guest_session_id")

        // Daily streak & aggregate local stats
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_PLAYED_DAY = longPreferencesKey("last_played_day")
        val TOTAL_MATCHES = intPreferencesKey("total_matches")
        val TOTAL_WINS = intPreferencesKey("total_wins")
        val TOTAL_CAPTURES = intPreferencesKey("total_captures")
        val BEST_SCORE = intPreferencesKey("best_score")

        // Release version manifest
        val VERSION_NAME = stringPreferencesKey("release_version_name")
        val VERSION_CODE = intPreferencesKey("release_version_code")
        val CHANGELOG = stringPreferencesKey("release_changelog")

        // AI Tactical Drill mastery progress
        val SOLVED_DRILLS = stringSetPreferencesKey("solved_drills")
        val DRILL_ATTEMPTS = intPreferencesKey("drill_attempts")
        val DRILL_CORRECT = intPreferencesKey("drill_correct")
    }

    private fun readSettings(prefs: Preferences): AppSettings = AppSettings(
        soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        voiceCalloutEnabled = prefs[Keys.VOICE_CALLOUT] ?: false,
        audioVolume = (prefs[Keys.AUDIO_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
        aiSpeed = prefs[Keys.AI_SPEED]?.let { n -> AiSpeed.entries.firstOrNull { it.name == n } } ?: AiSpeed.NORMAL,
        themeMode = prefs[Keys.THEME_MODE]?.let { n -> ThemeMode.entries.firstOrNull { it.name == n } } ?: ThemeMode.CLASSIC_LIGHT,
        boardSizePreset = prefs[Keys.BOARD_SIZE_PRESET]?.let { n -> BoardSizePreset.entries.firstOrNull { it.name == n } } ?: BoardSizePreset.AUTO_FIT,
        boardScale = (prefs[Keys.BOARD_SCALE] ?: 1.0f).coerceIn(0.80f, 1.05f),
        tokenSizePreset = prefs[Keys.TOKEN_SIZE_PRESET]?.let { n -> TokenSizePreset.entries.firstOrNull { it.name == n } } ?: TokenSizePreset.EXTRA_LARGE,
        tokenScale = (prefs[Keys.TOKEN_SCALE] ?: 1.20f).coerceIn(0.95f, 1.40f),
        doubleDiceEnabled = prefs[Keys.DOUBLE_DICE] ?: false,
        aiMoveCoachEnabled = prefs[Keys.AI_MOVE_COACH] ?: true,
        riskRadarEnabled = prefs[Keys.RISK_RADAR] ?: true,
        externalAiAdapterEnabled = prefs[Keys.EXTERNAL_AI_ADAPTER] ?: false,
        aiPersonality = prefs[Keys.AI_PERSONALITY]?.let { n ->
            AiPersonality.entries.firstOrNull { it.name == n }
        } ?: AiPersonality.BALANCED,
        autoRotateBoard = prefs[Keys.AUTO_ROTATE_BOARD] ?: true,
        autoRotateToCurrent = prefs[Keys.AUTO_ROTATE_TO_CURRENT] ?: false,
        keepAiFixedRotation = prefs[Keys.KEEP_AI_FIXED_ROTATION] ?: true,
        showMoveHints = prefs[Keys.SHOW_MOVE_HINTS] ?: true,
        confirmBeforeMove = prefs[Keys.CONFIRM_BEFORE_MOVE] ?: false,
        turnTimerEnabled = prefs[Keys.TURN_TIMER] ?: false,
        aiAutoFillEnabled = prefs[Keys.AI_AUTO_FILL] ?: true,
        offlineOnlineFallback = prefs[Keys.OFFLINE_ONLINE_FALLBACK] ?: true,
        keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
        backgroundStateSave = prefs[Keys.BACKGROUND_STATE_SAVE] ?: true,
        defaultBoardRotationDeg = prefs[Keys.DEFAULT_ROTATION] ?: 0f,
        greetingLanguage = prefs[Keys.GREETING_LANGUAGE]?.let { n ->
            GreetingLanguage.entries.firstOrNull { it.name == n }
        } ?: GreetingLanguage.ENGLISH
    )

    val settingsFlow: Flow<AppSettings> = context.ludoDataStore.data.map(::readSettings)

    val streakFlow: Flow<DailyStreakInfo> = context.ludoDataStore.data.map { prefs ->
        DailyStreakInfo(
            currentStreakDays = prefs[Keys.STREAK_DAYS] ?: 0,
            lastPlayedEpochDay = prefs[Keys.LAST_PLAYED_DAY] ?: 0L,
            totalMatchesFinished = prefs[Keys.TOTAL_MATCHES] ?: 0,
            totalWins = prefs[Keys.TOTAL_WINS] ?: 0,
            totalCaptures = prefs[Keys.TOTAL_CAPTURES] ?: 0,
            bestScore = prefs[Keys.BEST_SCORE] ?: 0
        )
    }

    val releaseManifestFlow: Flow<ReleaseManifestInfo> = context.ludoDataStore.data.map { prefs ->
        ReleaseManifestInfo(
            packageId = "com.smartai.ludo",
            versionName = prefs[Keys.VERSION_NAME] ?: "1.0.0",
            versionCode = prefs[Keys.VERSION_CODE] ?: 1,
            changelog = prefs[Keys.CHANGELOG]
                ?: "International rules, Easy/Medium/Hard AI, rotatable board, local avatars, store readiness kit."
        )
    }

    val drillProgressFlow: Flow<DrillProgress> = context.ludoDataStore.data.map { prefs ->
        DrillProgress(
            solvedDrillIds = prefs[Keys.SOLVED_DRILLS] ?: emptySet(),
            totalAttempts = prefs[Keys.DRILL_ATTEMPTS] ?: 0,
            correctAttempts = prefs[Keys.DRILL_CORRECT] ?: 0
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.ludoDataStore.edit { prefs ->
            val updated = transform(readSettings(prefs))
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.VOICE_CALLOUT] = updated.voiceCalloutEnabled
            prefs[Keys.AUDIO_VOLUME] = updated.audioVolume.coerceIn(0f, 1f)
            prefs[Keys.AI_SPEED] = updated.aiSpeed.name
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.BOARD_SIZE_PRESET] = updated.boardSizePreset.name
            prefs[Keys.BOARD_SCALE] = updated.boardScale.coerceIn(0.80f, 1.05f)
            prefs[Keys.TOKEN_SIZE_PRESET] = updated.tokenSizePreset.name
            prefs[Keys.TOKEN_SCALE] = updated.tokenScale.coerceIn(0.95f, 1.40f)
            prefs[Keys.DOUBLE_DICE] = updated.doubleDiceEnabled
            prefs[Keys.AI_MOVE_COACH] = updated.aiMoveCoachEnabled
            prefs[Keys.RISK_RADAR] = updated.riskRadarEnabled
            prefs[Keys.EXTERNAL_AI_ADAPTER] = updated.externalAiAdapterEnabled
            prefs[Keys.AI_PERSONALITY] = updated.aiPersonality.name
            prefs[Keys.AUTO_ROTATE_BOARD] = updated.autoRotateBoard
            prefs[Keys.AUTO_ROTATE_TO_CURRENT] = updated.autoRotateToCurrent
            prefs[Keys.KEEP_AI_FIXED_ROTATION] = updated.keepAiFixedRotation
            prefs[Keys.SHOW_MOVE_HINTS] = updated.showMoveHints
            prefs[Keys.CONFIRM_BEFORE_MOVE] = updated.confirmBeforeMove
            prefs[Keys.TURN_TIMER] = updated.turnTimerEnabled
            prefs[Keys.AI_AUTO_FILL] = updated.aiAutoFillEnabled
            prefs[Keys.OFFLINE_ONLINE_FALLBACK] = updated.offlineOnlineFallback
            prefs[Keys.KEEP_SCREEN_AWAKE] = updated.keepScreenAwake
            prefs[Keys.BACKGROUND_STATE_SAVE] = updated.backgroundStateSave
            prefs[Keys.DEFAULT_ROTATION] = updated.defaultBoardRotationDeg
            prefs[Keys.GREETING_LANGUAGE] = updated.greetingLanguage.name
        }
    }

    suspend fun recordMatchStreak(won: Boolean, captures: Int, score: Int) {
        val today = System.currentTimeMillis() / 86_400_000L
        context.ludoDataStore.edit { prefs ->
            val lastDay = prefs[Keys.LAST_PLAYED_DAY] ?: 0L
            val currentStreak = prefs[Keys.STREAK_DAYS] ?: 0
            val newStreak = when {
                lastDay == today -> currentStreak.coerceAtLeast(1)
                lastDay == today - 1L -> currentStreak + 1
                else -> 1
            }
            prefs[Keys.LAST_PLAYED_DAY] = today
            prefs[Keys.STREAK_DAYS] = newStreak
            prefs[Keys.TOTAL_MATCHES] = (prefs[Keys.TOTAL_MATCHES] ?: 0) + 1
            if (won) prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + 1
            prefs[Keys.TOTAL_CAPTURES] = (prefs[Keys.TOTAL_CAPTURES] ?: 0) + captures
            prefs[Keys.BEST_SCORE] = maxOf(prefs[Keys.BEST_SCORE] ?: 0, score)
        }
    }

    suspend fun saveReleaseManifest(info: ReleaseManifestInfo) {
        context.ludoDataStore.edit { prefs ->
            prefs[Keys.VERSION_NAME] = info.versionName
            prefs[Keys.VERSION_CODE] = info.versionCode
            prefs[Keys.CHANGELOG] = info.changelog
        }
    }

    suspend fun recordDrillAttempt(drillId: String, correct: Boolean) {
        context.ludoDataStore.edit { prefs ->
            prefs[Keys.DRILL_ATTEMPTS] = (prefs[Keys.DRILL_ATTEMPTS] ?: 0) + 1
            if (correct) {
                prefs[Keys.DRILL_CORRECT] = (prefs[Keys.DRILL_CORRECT] ?: 0) + 1
                val existing = prefs[Keys.SOLVED_DRILLS] ?: emptySet()
                prefs[Keys.SOLVED_DRILLS] = existing + drillId
            }
        }
    }

    suspend fun getOrCreateGuestSessionId(): String {
        var id = ""
        context.ludoDataStore.edit { prefs ->
            val existing = prefs[Keys.GUEST_SESSION_ID]
            if (existing.isNullOrBlank()) {
                id = "G-${UUID.randomUUID().toString().take(8).uppercase()}"
                prefs[Keys.GUEST_SESSION_ID] = id
            } else {
                id = existing
            }
        }
        return id
    }

    suspend fun clearAll() {
        context.ludoDataStore.edit { it.clear() }
    }
}
