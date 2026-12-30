package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.LudoRepository
import com.example.data.SerializableGameSnapshot
import com.example.engine.AiConnectorAdapter
import com.example.engine.AiDrillEngine
import com.example.engine.LudoAiEngine
import com.example.engine.LudoRulesEngine
import com.example.model.AiArenaSummary
import com.example.model.AiCoachAdvice
import com.example.model.AiPersonality
import com.example.model.AiSpeed
import com.example.model.AppSettings
import com.example.model.AvatarImportResult
import com.example.model.BannerMessage
import com.example.model.BoardSizePreset
import com.example.model.DailyStreakInfo
import com.example.model.Difficulty
import com.example.model.DrillProgress
import com.example.model.GameSnapshot
import com.example.model.GameState
import com.example.model.GreetingLanguage
import com.example.model.GuestRoomInfo
import com.example.model.MatchHistoryUi
import com.example.model.MatchMode
import com.example.model.MoveOption
import com.example.model.PlayerColor
import com.example.model.PlayerProfileUi
import com.example.model.PlayerState
import com.example.model.PostMatchRecap
import com.example.model.ReleaseManifestInfo
import com.example.model.RulesPreset
import com.example.model.SavedMatchSummary
import com.example.model.ScoreSnapshot
import com.example.model.SeatConfig
import com.example.model.ThemeMode
import com.example.model.TokenSizePreset
import com.example.model.TokenState
import com.example.model.TurnPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class VersionBumpType { PATCH, MINOR, MAJOR }

class LudoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LudoRepository(application)
    val soundEngine = SoundEngine(application)

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val dailyStreak: StateFlow<DailyStreakInfo> = repository.dailyStreak
        .stateIn(viewModelScope, SharingStarted.Eagerly, DailyStreakInfo())

    val releaseManifest: StateFlow<ReleaseManifestInfo> = repository.releaseManifest
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReleaseManifestInfo())

    val drillProgress: StateFlow<DrillProgress> = repository.drillProgress
        .stateIn(viewModelScope, SharingStarted.Eagerly, DrillProgress())

    private val _arenaSummary = MutableStateFlow<AiArenaSummary?>(null)
    val arenaSummary: StateFlow<AiArenaSummary?> = _arenaSummary.asStateFlow()

    private val _arenaBusy = MutableStateFlow(false)
    val arenaBusy: StateFlow<Boolean> = _arenaBusy.asStateFlow()

    val profiles: StateFlow<List<PlayerProfileUi>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val matchHistory: StateFlow<List<MatchHistoryUi>> = repository.matchHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Lobby quick choices
    private val _selectedPlayerCount = MutableStateFlow(4)
    val selectedPlayerCount: StateFlow<Int> = _selectedPlayerCount.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow(Difficulty.HARD)
    val selectedDifficulty: StateFlow<Difficulty> = _selectedDifficulty.asStateFlow()

    private val _selectedMatchMode = MutableStateFlow(MatchMode.OFFLINE)
    val selectedMatchMode: StateFlow<MatchMode> = _selectedMatchMode.asStateFlow()

    private val _selectedRulesPreset = MutableStateFlow(RulesPreset.INTERNATIONAL)
    val selectedRulesPreset: StateFlow<RulesPreset> = _selectedRulesPreset.asStateFlow()

    private val _setupSeats = MutableStateFlow(defaultSeats(4, Difficulty.HARD, emptyList(), true))
    val setupSeats: StateFlow<List<SeatConfig>> = _setupSeats.asStateFlow()

    private val _guestRoomInfo = MutableStateFlow<GuestRoomInfo?>(null)
    val guestRoomInfo: StateFlow<GuestRoomInfo?> = _guestRoomInfo.asStateFlow()

    private val _guestRoomBusy = MutableStateFlow(false)
    val guestRoomBusy: StateFlow<Boolean> = _guestRoomBusy.asStateFlow()

    private val _boardRotationDeg = MutableStateFlow(0f)
    val boardRotationDeg: StateFlow<Float> = _boardRotationDeg.asStateFlow()

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _diceDisplayFace = MutableStateFlow(6)
    val diceDisplayFace: StateFlow<Int> = _diceDisplayFace.asStateFlow()

    private val _diceDisplayFace2 = MutableStateFlow(6)
    val diceDisplayFace2: StateFlow<Int> = _diceDisplayFace2.asStateFlow()

    private val _bannerMessage = MutableStateFlow<BannerMessage?>(null)
    val bannerMessage: StateFlow<BannerMessage?> = _bannerMessage.asStateFlow()

    private val _pendingConfirmMove = MutableStateFlow<MoveOption?>(null)
    val pendingConfirmMove: StateFlow<MoveOption?> = _pendingConfirmMove.asStateFlow()

    private val _pendingDiceChoices = MutableStateFlow<List<MoveOption>>(emptyList())
    val pendingDiceChoices: StateFlow<List<MoveOption>> = _pendingDiceChoices.asStateFlow()

    private val _aiCoachAdvice = MutableStateFlow<AiCoachAdvice?>(null)
    val aiCoachAdvice: StateFlow<AiCoachAdvice?> = _aiCoachAdvice.asStateFlow()

    private val _postMatchRecap = MutableStateFlow<PostMatchRecap?>(null)
    val postMatchRecap: StateFlow<PostMatchRecap?> = _postMatchRecap.asStateFlow()

    private val _savedMatchSummary = MutableStateFlow<SavedMatchSummary?>(null)
    val savedMatchSummary: StateFlow<SavedMatchSummary?> = _savedMatchSummary.asStateFlow()

    private val _onMatchFinishedNavigate = MutableStateFlow(false)
    val onMatchFinishedNavigate: StateFlow<Boolean> = _onMatchFinishedNavigate.asStateFlow()

    private var loadedSnapshot: SerializableGameSnapshot? = null
    private val undoStack = ArrayDeque<GameSnapshot>()
    private var aiJob: Job? = null
    private var timerJob: Job? = null
    private var bannerJob: Job? = null
    private var matchSavedForCurrentGame = false
    private var lastActionElapsedMs = 0L

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfiles()
            checkSavedMatch()
        }
        viewModelScope.launch {
            settings.collect { s ->
                soundEngine.soundEnabled = s.soundEnabled
                soundEngine.hapticsEnabled = s.hapticsEnabled
                soundEngine.voiceCalloutEnabled = s.voiceCalloutEnabled
                soundEngine.volume = s.audioVolume
                refreshCoachAdvice(_gameState.value, s)
            }
        }
        viewModelScope.launch {
            profiles.collect { list ->
                if (list.isNotEmpty()) {
                    _setupSeats.update { current ->
                        current.map { seat ->
                            if (!seat.isAi && seat.profileId == null) {
                                val matching = list.getOrNull(seat.seatIndex) ?: list.first()
                                seat.copy(
                                    name = matching.name,
                                    avatarPath = matching.avatarPath,
                                    profileId = matching.id
                                )
                            } else if (!seat.isAi && seat.profileId != null) {
                                val fresh = list.firstOrNull { it.id == seat.profileId }
                                if (fresh != null) {
                                    seat.copy(avatarPath = fresh.avatarPath, name = seat.name.ifBlank { fresh.name })
                                } else seat
                            } else seat
                        }
                    }
                }
            }
        }
    }

    private suspend fun checkSavedMatch() {
        val snap = repository.loadActiveGame()
        if (snap != null && snap.players.isNotEmpty() && snap.phaseName != TurnPhase.MATCH_FINISHED.name) {
            loadedSnapshot = snap
            val leader = snap.players.maxByOrNull { it.score }
            _savedMatchSummary.value = SavedMatchSummary(
                turnNumber = snap.turnNumber,
                playerCount = snap.players.size,
                elapsedSeconds = snap.elapsedSeconds,
                leaderName = leader?.name ?: "Player",
                leaderScore = leader?.score ?: 0,
                savedAtMillis = snap.savedAtMillis,
                matchMode = MatchMode.entries.firstOrNull { it.name == snap.matchModeName } ?: MatchMode.OFFLINE
            )
        } else {
            loadedSnapshot = null
            _savedMatchSummary.value = null
        }
    }

    fun persistActiveMatchNow() {
        if (!settings.value.backgroundStateSave) return
        val state = _gameState.value
        if (state.players.isEmpty() || state.isMatchOver) return
        viewModelScope.launch {
            repository.saveActiveGame(state, _boardRotationDeg.value, _diceDisplayFace.value)
            val leader = state.players.maxByOrNull { it.score }
            _savedMatchSummary.value = SavedMatchSummary(
                turnNumber = state.turnNumber,
                playerCount = state.players.size,
                elapsedSeconds = state.elapsedSeconds,
                leaderName = leader?.name ?: "Player",
                leaderScore = leader?.score ?: 0,
                savedAtMillis = System.currentTimeMillis(),
                matchMode = state.matchMode
            )
        }
    }

    fun resumeSavedMatch(): Boolean {
        val snap = loadedSnapshot ?: run {
            val current = _gameState.value
            return current.players.isNotEmpty() && !current.isMatchOver
        }
        aiJob?.cancel()
        timerJob?.cancel()
        _pendingConfirmMove.value = null
        matchSavedForCurrentGame = false

        val players = snap.players.map { sp ->
            val color = PlayerColor.entries.firstOrNull { it.name == sp.colorName } ?: PlayerColor.RED
            val diff = Difficulty.entries.firstOrNull { it.name == sp.difficultyName } ?: Difficulty.MEDIUM
            val tokens = sp.tokenSteps.mapIndexed { idx, steps -> TokenState(idx, color, steps) }
                .ifEmpty { List(4) { TokenState(it, color, -1) } }
            PlayerState(
                seatIndex = sp.seatIndex,
                color = color,
                name = sp.name,
                isAi = sp.isAi,
                difficulty = diff,
                avatarPath = sp.avatarPath,
                profileId = sp.profileId,
                tokens = tokens,
                score = sp.score,
                captures = sp.captures,
                timesCaptured = sp.timesCaptured,
                sixesRolled = sp.sixesRolled,
                finishRank = sp.finishRank
            )
        }
        val restoredPhase = TurnPhase.entries.firstOrNull { it.name == snap.phaseName }
            ?.let { if (it == TurnPhase.ROLLING || it == TurnPhase.ANIMATING) TurnPhase.WAIT_ROLL else it }
            ?: TurnPhase.WAIT_ROLL
        val rules = RulesPreset.entries.firstOrNull { it.name == snap.rulesPresetName } ?: RulesPreset.INTERNATIONAL
        val mode = MatchMode.entries.firstOrNull { it.name == snap.matchModeName } ?: MatchMode.OFFLINE

        val restoredDiceValues = when {
            snap.diceValues.isNotEmpty() -> snap.diceValues
            snap.diceValue != null -> listOf(snap.diceValue)
            else -> emptyList()
        }
        val restoredRemaining = when {
            snap.remainingDice.isNotEmpty() -> snap.remainingDice
            restoredPhase == TurnPhase.WAIT_MOVE && snap.diceValue != null -> listOf(snap.diceValue)
            else -> emptyList()
        }

        val baseState = GameState(
            players = players,
            currentTurnIndex = snap.currentTurnIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0)),
            diceValue = snap.diceValue,
            diceValues = restoredDiceValues,
            remainingDice = restoredRemaining,
            lastDiceRoll = snap.lastDiceRoll,
            consecutiveSixes = snap.consecutiveSixes,
            doubleDiceEnabled = snap.doubleDiceEnabled,
            phase = restoredPhase,
            turnNumber = snap.turnNumber,
            elapsedSeconds = snap.elapsedSeconds,
            turnTimeRemaining = snap.turnTimeRemaining,
            rulesPreset = rules,
            matchMode = mode,
            roomCode = snap.roomCode,
            isOnlineFallback = snap.isOnlineFallback,
            finishedOrder = snap.finishedOrder,
            continueForRankings = snap.continueForRankings,
            scoreBreakdowns = players.associate { it.seatIndex to ScoreSnapshot() },
            moveLog = snap.moveLog,
            winnerSeatIndex = snap.winnerSeatIndex,
            lastMoveTokenKey = snap.lastMoveTokenKey
        )
        val legal = if (restoredPhase == TurnPhase.WAIT_MOVE && restoredRemaining.isNotEmpty()) {
            LudoRulesEngine.computeLegalMovesForDice(baseState, baseState.currentTurnIndex, restoredRemaining)
        } else emptyList()
        val threats = LudoRulesEngine.computeDangerThreats(baseState, baseState.currentTurnIndex)
        val finalState = baseState.copy(legalMoves = legal, dangerThreats = threats)

        _gameState.value = finalState
        _boardRotationDeg.value = snap.rotationDeg
        _diceDisplayFace.value = restoredDiceValues.getOrNull(0) ?: snap.diceDisplayFace
        _diceDisplayFace2.value = restoredDiceValues.getOrNull(1) ?: 6
        _pendingDiceChoices.value = emptyList()
        _postMatchRecap.value = null
        refreshCoachAdvice(finalState, settings.value)
        _onMatchFinishedNavigate.value = false
        showBanner("Match Restored!", "Turn ${finalState.turnNumber} resumed seamlessly")
        startElapsedTimer()
        maybeScheduleAiTurn()
        return true
    }

    fun discardSavedMatch() {
        loadedSnapshot = null
        _savedMatchSummary.value = null
        viewModelScope.launch { repository.clearActiveGame() }
        soundEngine.playClick()
    }

    private fun passesDebounce(minIntervalMs: Long = 170L): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastActionElapsedMs < minIntervalMs) return false
        lastActionElapsedMs = now
        return true
    }

    fun selectPlayerCount(count: Int) {
        val clamped = count.coerceIn(1, 4)
        _selectedPlayerCount.value = clamped
        _setupSeats.value = defaultSeats(clamped, _selectedDifficulty.value, profiles.value, settings.value.aiAutoFillEnabled)
        soundEngine.playClick()
    }

    fun selectDifficulty(difficulty: Difficulty) {
        _selectedDifficulty.value = difficulty
        _setupSeats.update { list -> list.map { it.copy(difficulty = difficulty) } }
        soundEngine.playClick()
    }

    fun selectMatchMode(mode: MatchMode) {
        _selectedMatchMode.value = mode
        soundEngine.playClick()
    }

    fun selectRulesPreset(preset: RulesPreset) {
        _selectedRulesPreset.value = preset
        soundEngine.playClick()
    }

    fun updateSeatName(seatIndex: Int, name: String) {
        _setupSeats.update { list ->
            list.map { if (it.seatIndex == seatIndex) it.copy(name = name.take(18)) else it }
        }
    }

    fun toggleSeatAi(seatIndex: Int) {
        _setupSeats.update { list ->
            list.map {
                if (it.seatIndex == seatIndex) {
                    val nowAi = !it.isAi
                    it.copy(
                        isAi = nowAi,
                        name = if (nowAi) "${it.color.displayName} Bot" else (
                            profiles.value.getOrNull(seatIndex)?.name ?: "Player ${seatIndex + 1}"
                        ),
                        avatarPath = if (nowAi) null else profiles.value.getOrNull(seatIndex)?.avatarPath
                    )
                } else it
            }
        }
        soundEngine.playClick()
    }

    fun updateSeatDifficulty(seatIndex: Int, difficulty: Difficulty) {
        _setupSeats.update { list ->
            list.map { if (it.seatIndex == seatIndex) it.copy(difficulty = difficulty) else it }
        }
        soundEngine.playClick()
    }

    fun cycleSeatColor(seatIndex: Int) {
        _setupSeats.update { list ->
            val current = list.getOrNull(seatIndex) ?: return@update list
            val all = PlayerColor.entries
            val nextColor = all[(all.indexOf(current.color) + 1) % all.size]
            val swapIndex = list.indexOfFirst { it.seatIndex != seatIndex && it.color == nextColor }
            list.mapIndexed { idx, seat ->
                when (idx) {
                    seatIndex -> seat.copy(color = nextColor)
                    swapIndex -> seat.copy(color = current.color)
                    else -> seat
                }
            }
        }
        soundEngine.playClick()
    }

    fun pickSeatAvatar(seatIndex: Int, uri: Uri) {
        viewModelScope.launch {
            when (val result = repository.importAvatarValidated(uri, "seat_$seatIndex")) {
                is AvatarImportResult.Success -> {
                    val path = result.filePath
                    _setupSeats.update { list ->
                        list.map { seat ->
                            if (seat.seatIndex == seatIndex) seat.copy(avatarPath = path, isAi = false) else seat
                        }
                    }
                    val profileId = _setupSeats.value.getOrNull(seatIndex)?.profileId
                    if (profileId != null) {
                        profiles.value.firstOrNull { it.id == profileId }?.let { prof ->
                            repository.saveProfile(prof.copy(avatarPath = path))
                        }
                    }
                    showBanner("Avatar updated!", "Validated & saved locally on device")
                    soundEngine.playSafeChime()
                }
                is AvatarImportResult.Error -> {
                    showBanner("Invalid Avatar", result.message, isWarning = true)
                    soundEngine.playPenaltyBuzz()
                }
            }
        }
    }

    fun removeSeatAvatar(seatIndex: Int) {
        val seat = _setupSeats.value.getOrNull(seatIndex) ?: return
        _setupSeats.update { list ->
            list.map { if (it.seatIndex == seatIndex) it.copy(avatarPath = null) else it }
        }
        val profileId = seat.profileId
        if (profileId != null) {
            viewModelScope.launch {
                profiles.value.firstOrNull { it.id == profileId }?.let { prof ->
                    repository.saveProfile(prof.copy(avatarPath = null))
                }
            }
        }
        soundEngine.playClick()
    }

    fun createGuestRoom() {
        if (_guestRoomBusy.value) return
        viewModelScope.launch {
            _guestRoomBusy.value = true
            val info = repository.createGuestRoom()
            _guestRoomInfo.value = info
            _selectedMatchMode.value = if (settings.value.offlineOnlineFallback) {
                MatchMode.ONLINE_GUEST
            } else {
                MatchMode.OFFLINE
            }
            _guestRoomBusy.value = false
            showBanner("Room ${info.roomCode} ready", info.statusText)
        }
    }

    fun joinGuestRoom(code: String) {
        if (_guestRoomBusy.value) return
        viewModelScope.launch {
            _guestRoomBusy.value = true
            val info = repository.joinGuestRoom(code)
            _guestRoomInfo.value = info
            _selectedMatchMode.value = if (settings.value.offlineOnlineFallback) {
                MatchMode.ONLINE_GUEST
            } else {
                MatchMode.OFFLINE
            }
            _guestRoomBusy.value = false
            showBanner("Room ${info.roomCode}", info.statusText)
        }
    }

    fun startQuickPlay() {
        val seats = defaultSeats(
            _selectedPlayerCount.value,
            _selectedDifficulty.value,
            profiles.value,
            settings.value.aiAutoFillEnabled
        )
        _setupSeats.value = seats
        startMatchWithSeats(seats)
    }

    fun startConfiguredMatch() {
        startMatchWithSeats(_setupSeats.value)
    }

    fun rematch() {
        val currentPlayers = _gameState.value.players
        val seats = if (currentPlayers.isNotEmpty()) {
            currentPlayers.map {
                SeatConfig(
                    seatIndex = it.seatIndex,
                    color = it.color,
                    name = it.name,
                    isAi = it.isAi,
                    difficulty = it.difficulty,
                    avatarPath = it.avatarPath,
                    profileId = it.profileId
                )
            }
        } else _setupSeats.value
        startMatchWithSeats(seats)
    }

    private fun startMatchWithSeats(seats: List<SeatConfig>) {
        aiJob?.cancel()
        timerJob?.cancel()
        undoStack.clear()
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        _aiCoachAdvice.value = null
        _postMatchRecap.value = null
        matchSavedForCurrentGame = false
        _onMatchFinishedNavigate.value = false

        val normalizedSeats = if (seats.isEmpty()) {
            defaultSeats(4, Difficulty.MEDIUM, profiles.value, settings.value.aiAutoFillEnabled)
        } else seats
        val guestRoom = _guestRoomInfo.value
        val currentSettings = settings.value
        val newState = LudoRulesEngine.createInitialGame(
            seats = normalizedSeats,
            rulesPreset = _selectedRulesPreset.value,
            matchMode = _selectedMatchMode.value,
            doubleDiceEnabled = currentSettings.doubleDiceEnabled,
            roomCode = if (_selectedMatchMode.value == MatchMode.ONLINE_GUEST) guestRoom?.roomCode else null,
            isOnlineFallback = _selectedMatchMode.value == MatchMode.ONLINE_GUEST
        )
        _gameState.value = newState
        _diceDisplayFace.value = 6
        _diceDisplayFace2.value = 6

        _boardRotationDeg.value = if (currentSettings.autoRotateToCurrent &&
            !(currentSettings.keepAiFixedRotation && newState.activePlayer?.isAi == true)
        ) {
            newState.activePlayer?.color?.seatRotationDeg ?: currentSettings.defaultBoardRotationDeg
        } else {
            currentSettings.defaultBoardRotationDeg
        }

        soundEngine.playSafeChime()
        showBanner(
            "Match Started!",
            "${newState.activePlayer?.name} rolls first" + if (currentSettings.doubleDiceEnabled) " • Double Dice" else ""
        )
        persistActiveMatchNow()
        startElapsedTimer()
        maybeScheduleAiTurn()
    }

    fun consumeMatchFinishedNavigation() {
        _onMatchFinishedNavigate.value = false
    }

    fun continueForRemainingRankings() {
        _gameState.update { it.copy(continueForRankings = true, phase = TurnPhase.WAIT_ROLL) }
        _onMatchFinishedNavigate.value = false
        persistActiveMatchNow()
        startElapsedTimer()
        maybeScheduleAiTurn()
    }

    fun rotateBoardBy90() {
        if (!passesDebounce(120L)) return
        _boardRotationDeg.update { (it + 90f) % 360f }
        soundEngine.playClick()
        persistActiveMatchNow()
    }

    fun setBoardRotation(degrees: Float) {
        _boardRotationDeg.value = ((degrees % 360f) + 360f) % 360f
        soundEngine.playClick()
        persistActiveMatchNow()
    }

    fun onDiceClicked() {
        if (!passesDebounce(180L)) return
        val state = _gameState.value
        val active = state.activePlayer ?: return
        if (active.isAi || state.phase != TurnPhase.WAIT_ROLL) return
        performRoll(isHumanInitiated = true)
    }

    private fun performRoll(isHumanInitiated: Boolean) {
        val initialState = _gameState.value
        if (initialState.phase != TurnPhase.WAIT_ROLL) return

        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        _aiCoachAdvice.value = null
        if (isHumanInitiated) {
            undoStack.addLast(LudoRulesEngine.snapshot(initialState))
            if (undoStack.size > 12) undoStack.removeFirst()
        }

        _gameState.update { it.copy(phase = TurnPhase.ROLLING, canUndo = undoStack.isNotEmpty(), aiCoachAdvice = null) }
        soundEngine.playDiceRoll()

        val useDouble = initialState.doubleDiceEnabled
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            val frames = if (settings.value.aiSpeed == AiSpeed.FAST && !isHumanInitiated) 4 else 8
            val frameDelay = if (settings.value.aiSpeed == AiSpeed.FAST && !isHumanInitiated) 36L else 48L
            repeat(frames) {
                _diceDisplayFace.value = Random.nextInt(1, 7)
                if (useDouble) {
                    _diceDisplayFace2.value = Random.nextInt(1, 7)
                }
                delay(frameDelay)
            }
            val finalRoll1 = Random.nextInt(1, 7)
            val finalRoll2 = if (useDouble) Random.nextInt(1, 7) else null
            _diceDisplayFace.value = finalRoll1
            if (finalRoll2 != null) _diceDisplayFace2.value = finalRoll2

            val rolledDice = if (finalRoll2 != null) listOf(finalRoll1, finalRoll2) else listOf(finalRoll1)
            soundEngine.playDiceLandPop()
            soundEngine.speakDiceRoll(
                diceValues = rolledDice,
                isUrdu = settings.value.greetingLanguage == GreetingLanguage.URDU
            )

            val outcome = LudoRulesEngine.applyMultipleDiceRoll(_gameState.value, rolledDice)
            val nextState = outcome.state.copy(canUndo = undoStack.isNotEmpty())
            _gameState.value = nextState
            refreshCoachAdvice(nextState, settings.value)
            persistActiveMatchNow()

            when {
                outcome.cancelledByThreeSixes -> {
                    soundEngine.playPenaltyBuzz()
                    showBanner(
                        if (useDouble) "3 Double-6s!" else "3 Consecutive 6s!",
                        "Third roll cancelled — turn passed",
                        isWarning = true
                    )
                    applyAutoRotateIfEnabled()
                    delay(if (settings.value.aiSpeed == AiSpeed.FAST) 350L else 850L)
                    maybeScheduleAiTurn()
                }
                outcome.autoSkipped -> {
                    showBanner(
                        if (outcome.bonusSix) "No Move — Bonus Roll!" else "Auto-Skipped",
                        outcome.message,
                        accent = _gameState.value.activePlayer?.color?.primaryColor
                    )
                    applyAutoRotateIfEnabled()
                    delay(if (settings.value.aiSpeed == AiSpeed.FAST) 320L else 700L)
                    maybeScheduleAiTurn()
                }
                outcome.state.activePlayer?.isAi == true -> {
                    val aiPlayer = outcome.state.activePlayer!!
                    delay(settings.value.aiSpeed.delayMs)
                    val choice = LudoAiEngine.chooseMove(
                        state = outcome.state,
                        difficulty = aiPlayer.difficulty,
                        personality = settings.value.aiPersonality
                    )
                    if (choice != null) {
                        executeMove(choice)
                    }
                }
            }
        }
    }

    fun onTokenClicked(seatIndex: Int, tokenId: Int) {
        if (!passesDebounce(150L)) return
        val state = _gameState.value
        if (state.phase != TurnPhase.WAIT_MOVE) return
        val active = state.activePlayer ?: return
        if (active.isAi || active.seatIndex != seatIndex) return

        val matchingMoves = state.legalMoves.filter { it.seatIndex == seatIndex && it.tokenId == tokenId }
        if (matchingMoves.isEmpty()) return

        // In Double Dice mode, if one token has multiple legal die options (e.g., 2, 4, or 2+4=6),
        // show the crisp choice chips inside ConfirmMoveBar so players never get confused.
        if (matchingMoves.size > 1) {
            val coach = _aiCoachAdvice.value
            val preferred = matchingMoves.firstOrNull {
                coach != null && it.seatIndex == coach.seatIndex && it.tokenId == coach.tokenId && it.diceLabel == coach.diceLabel
            } ?: matchingMoves.maxByOrNull { it.scoreGain } ?: matchingMoves.first()
            _pendingDiceChoices.value = matchingMoves
            _pendingConfirmMove.value = preferred
            soundEngine.playClick()
            return
        }

        val move = matchingMoves.first()
        _pendingDiceChoices.value = emptyList()

        // Two-step Confirm Before Move flow when enabled
        if (settings.value.confirmBeforeMove) {
            val currentPending = _pendingConfirmMove.value
            if (currentPending == null || currentPending.seatIndex != seatIndex || currentPending.tokenId != tokenId) {
                _pendingConfirmMove.value = move
                soundEngine.playClick()
                return
            }
        }

        _pendingConfirmMove.value = null
        undoStack.addLast(LudoRulesEngine.snapshot(state))
        if (undoStack.size > 12) undoStack.removeFirst()

        executeMove(move)
    }

    fun selectMoveOption(move: MoveOption) {
        if (!passesDebounce(120L)) return
        val state = _gameState.value
        if (state.phase != TurnPhase.WAIT_MOVE) return
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        undoStack.addLast(LudoRulesEngine.snapshot(state))
        if (undoStack.size > 12) undoStack.removeFirst()
        executeMove(move)
    }

    fun confirmPendingMove() {
        val pending = _pendingConfirmMove.value ?: return
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        val state = _gameState.value
        undoStack.addLast(LudoRulesEngine.snapshot(state))
        if (undoStack.size > 12) undoStack.removeFirst()
        executeMove(pending)
    }

    fun cancelPendingMove() {
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        soundEngine.playClick()
    }

    private fun executeMove(move: MoveOption) {
        val current = _gameState.value
        if (current.phase == TurnPhase.MATCH_FINISHED) return
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        val outcome = LudoRulesEngine.applyMove(current, move)
        val nextState = outcome.state.copy(canUndo = undoStack.isNotEmpty())
        _gameState.value = nextState

        when {
            outcome.matchFinished -> {
                _aiCoachAdvice.value = null
                _postMatchRecap.value = LudoAiEngine.generatePostMatchRecap(outcome.state)
                soundEngine.playWinFanfare()
                timerJob?.cancel()
                loadedSnapshot = null
                _savedMatchSummary.value = null
                viewModelScope.launch { repository.clearActiveGame() }
                val winner = LudoRulesEngine.sortedRankings(outcome.state).firstOrNull()
                showBanner(
                    "${winner?.name ?: "Winner"} Wins!",
                    "4 tokens reached HOME!",
                    accent = winner?.color?.primaryColor
                )
                persistMatchIfNeeded(outcome.state)
                viewModelScope.launch {
                    delay(650L)
                    _onMatchFinishedNavigate.value = true
                }
            }
            outcome.move.isCapture -> {
                soundEngine.playCapture()
                showBanner(
                    "CAPTURED! +${LudoRulesEngine.POINTS_CAPTURE * outcome.move.capturedCount}",
                    "Sent ${outcome.capturedNames.joinToString()} back to yard" +
                        if (outcome.remainingDiceFollowUp) " • Play remaining die!" else " • Bonus roll!",
                    accent = outcome.state.players[move.seatIndex].color.primaryColor
                )
            }
            outcome.move.isHomeEntry -> {
                soundEngine.playHomeEntry()
                val bonusNote = when {
                    outcome.remainingDiceFollowUp -> " • Play remaining die!"
                    outcome.bonusRollGranted -> " • Bonus roll!"
                    else -> ""
                }
                showBanner(
                    "HOME! +${LudoRulesEngine.POINTS_HOME_ENTRY}",
                    "${outcome.state.players[move.seatIndex].name} scored a token$bonusNote",
                    accent = outcome.state.players[move.seatIndex].color.primaryColor
                )
            }
            outcome.move.isSafeLanding && !outcome.move.isExit -> {
                soundEngine.playSafeChime()
                if (outcome.remainingDiceFollowUp) {
                    showBanner("Safe Star!", "Play your remaining die (${nextState.remainingDice.joinToString()})")
                } else if (outcome.bonusRollGranted) {
                    showBanner("Safe Star & Bonus!", "Roll again")
                }
            }
            else -> {
                soundEngine.playTokenMove()
                if (outcome.remainingDiceFollowUp) {
                    showBanner("Next Die Ready", "Use remaining ${nextState.remainingDice.joinToString()}")
                } else if (outcome.bonusRollGranted) {
                    showBanner("Bonus Roll!", "Extra roll earned — roll again")
                }
            }
        }

        if (!outcome.matchFinished) {
            refreshCoachAdvice(nextState, settings.value)
            persistActiveMatchNow()
            applyAutoRotateIfEnabled()

            if (outcome.remainingDiceFollowUp && nextState.activePlayer?.isAi == true) {
                val aiPlayer = nextState.activePlayer!!
                aiJob?.cancel()
                aiJob = viewModelScope.launch {
                    delay(settings.value.aiSpeed.delayMs)
                    val latest = _gameState.value
                    if (latest.phase == TurnPhase.WAIT_MOVE && latest.activePlayer?.seatIndex == aiPlayer.seatIndex) {
                        val choice = LudoAiEngine.chooseMove(
                            state = latest,
                            difficulty = aiPlayer.difficulty,
                            personality = settings.value.aiPersonality
                        )
                        if (choice != null) executeMove(choice)
                    }
                }
            } else {
                maybeScheduleAiTurn()
            }
        }
    }

    fun undoLastMove() {
        val snap = undoStack.removeLastOrNull() ?: return
        aiJob?.cancel()
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        val restored = LudoRulesEngine.restoreSnapshot(_gameState.value, snap)
        _gameState.value = restored.copy(canUndo = undoStack.isNotEmpty())
        if (restored.diceValues.isNotEmpty()) {
            _diceDisplayFace.value = restored.diceValues[0]
            restored.diceValues.getOrNull(1)?.let { _diceDisplayFace2.value = it }
        } else {
            restored.diceValue?.let { _diceDisplayFace.value = it }
        }
        refreshCoachAdvice(restored, settings.value)
        persistActiveMatchNow()
        showBanner("Move Undone", "Reverted to previous state")
        soundEngine.playClick()
    }

    fun forfeitAndExitMatch() {
        aiJob?.cancel()
        timerJob?.cancel()
        undoStack.clear()
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        _aiCoachAdvice.value = null
        loadedSnapshot = null
        _savedMatchSummary.value = null
        viewModelScope.launch { repository.clearActiveGame() }
        soundEngine.playClick()
    }

    private fun refreshCoachAdvice(state: GameState, currentSettings: AppSettings) {
        val active = state.activePlayer
        if (!currentSettings.aiMoveCoachEnabled ||
            state.phase != TurnPhase.WAIT_MOVE ||
            active == null ||
            active.isAi ||
            state.legalMoves.isEmpty()
        ) {
            _aiCoachAdvice.value = null
            return
        }
        val advice = AiConnectorAdapter.getCoachRecommendation(
            state = state,
            externalAdapterEnabled = currentSettings.externalAiAdapterEnabled,
            personality = currentSettings.aiPersonality
        )
        _aiCoachAdvice.value = advice
    }

    private fun applyAutoRotateIfEnabled() {
        val currentSettings = settings.value
        if (!currentSettings.autoRotateToCurrent) return
        val active = _gameState.value.activePlayer ?: return
        if (currentSettings.keepAiFixedRotation && active.isAi) return
        _boardRotationDeg.value = active.color.seatRotationDeg
    }

    private fun maybeScheduleAiTurn() {
        val state = _gameState.value
        if (state.phase != TurnPhase.WAIT_ROLL) return
        val active = state.activePlayer ?: return
        if (!active.isAi) return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            delay((settings.value.aiSpeed.delayMs * 0.72f).toLong().coerceAtLeast(220L))
            if (_gameState.value.phase == TurnPhase.WAIT_ROLL &&
                _gameState.value.activePlayer?.isAi == true
            ) {
                performRoll(isHumanInitiated = false)
            }
        }
    }

    private fun startElapsedTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _gameState.value
                if (current.phase == TurnPhase.MATCH_FINISHED) break

                val nextElapsed = current.elapsedSeconds + 1
                var nextTurnTimer = current.turnTimeRemaining
                if (settings.value.turnTimerEnabled &&
                    current.activePlayer?.isAi == false &&
                    (current.phase == TurnPhase.WAIT_ROLL || current.phase == TurnPhase.WAIT_MOVE)
                ) {
                    nextTurnTimer = (current.turnTimeRemaining - 1).coerceAtLeast(0)
                    if (nextTurnTimer == 0) {
                        if (current.phase == TurnPhase.WAIT_ROLL) {
                            performRoll(isHumanInitiated = false)
                        } else if (current.legalMoves.isNotEmpty()) {
                            executeMove(current.legalMoves.first())
                        }
                        continue
                    }
                }
                _gameState.update {
                    it.copy(elapsedSeconds = nextElapsed, turnTimeRemaining = nextTurnTimer)
                }
            }
        }
    }

    private fun persistMatchIfNeeded(finalState: GameState) {
        if (matchSavedForCurrentGame) return
        matchSavedForCurrentGame = true
        val rankings = LudoRulesEngine.sortedRankings(finalState)
        val winner = rankings.firstOrNull() ?: return
        val humanOutcomes = finalState.players
            .filter { !it.isAi }
            .map {
                LudoRepository.HumanOutcome(
                    profileId = it.profileId,
                    won = it.seatIndex == winner.seatIndex,
                    captures = it.captures,
                    score = it.score
                )
            }
        viewModelScope.launch {
            repository.recordMatchResult(
                winnerName = winner.name,
                winnerColor = winner.color,
                playerCount = finalState.players.size,
                topScore = winner.score,
                durationSeconds = finalState.elapsedSeconds,
                mode = finalState.matchMode,
                difficulty = winner.difficulty,
                humanOutcomes = humanOutcomes
            )
        }
    }

    // Profile CRUD with strict validation
    fun updateProfileName(profile: PlayerProfileUi, newName: String) {
        viewModelScope.launch {
            repository.saveProfile(profile.copy(name = newName.trim().ifBlank { profile.name }))
            showBanner("Profile saved", newName.trim())
        }
    }

    fun updateProfileColor(profile: PlayerProfileUi, color: PlayerColor) {
        viewModelScope.launch {
            repository.saveProfile(profile.copy(preferredColor = color))
        }
        soundEngine.playClick()
    }

    fun uploadProfileAvatar(profile: PlayerProfileUi, uri: Uri) {
        viewModelScope.launch {
            when (val result = repository.importAvatarValidated(uri, "profile_${profile.id}")) {
                is AvatarImportResult.Success -> {
                    repository.saveProfile(profile.copy(avatarPath = result.filePath))
                    showBanner("Avatar uploaded!", "Validated & stored privately on device")
                    soundEngine.playSafeChime()
                }
                is AvatarImportResult.Error -> {
                    showBanner("Upload Rejected", result.message, isWarning = true)
                    soundEngine.playPenaltyBuzz()
                }
            }
        }
    }

    fun removeProfileAvatar(profile: PlayerProfileUi) {
        repository.removeAvatarFile(profile.avatarPath)
        viewModelScope.launch {
            repository.saveProfile(profile.copy(avatarPath = null))
        }
        soundEngine.playClick()
    }

    fun createNewProfile(name: String, color: PlayerColor) {
        viewModelScope.launch {
            repository.createProfile(name, color)
            showBanner("Profile created", name)
        }
    }

    // Release manifest / auto version bump
    fun bumpReleaseVersion(type: VersionBumpType, changelog: String) {
        val current = releaseManifest.value
        val parts = current.versionName.split(".").mapNotNull { it.toIntOrNull() }
        val major = parts.getOrElse(0) { 1 }
        val minor = parts.getOrElse(1) { 0 }
        val patch = parts.getOrElse(2) { 0 }
        val nextName = when (type) {
            VersionBumpType.PATCH -> "$major.$minor.${patch + 1}"
            VersionBumpType.MINOR -> "$major.${minor + 1}.0"
            VersionBumpType.MAJOR -> "${major + 1}.0.0"
        }
        val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val updated = current.copy(
            versionName = nextName,
            versionCode = current.versionCode + 1,
            changelog = changelog.trim().ifBlank { current.changelog },
            builtAtIso = ts
        )
        viewModelScope.launch {
            repository.saveReleaseManifest(updated)
            soundEngine.playSafeChime()
        }
    }

    // All ON/OFF Settings toggles + scale/preference setters
    fun toggleSound() = updateSettings { it.copy(soundEnabled = !it.soundEnabled) }
    fun toggleHaptics() = updateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    fun toggleVoiceCallout() = updateSettings { it.copy(voiceCalloutEnabled = !it.voiceCalloutEnabled) }
    fun setAudioVolume(volume: Float) = updateSettingsSilent { it.copy(audioVolume = volume.coerceIn(0f, 1f)) }
    fun toggleDoubleDice() = updateSettings { it.copy(doubleDiceEnabled = !it.doubleDiceEnabled) }
    fun toggleAiMoveCoach() = updateSettings { it.copy(aiMoveCoachEnabled = !it.aiMoveCoachEnabled) }
    fun toggleRiskRadar() = updateSettings { it.copy(riskRadarEnabled = !it.riskRadarEnabled) }
    fun toggleExternalAiAdapter() = updateSettings { it.copy(externalAiAdapterEnabled = !it.externalAiAdapterEnabled) }
    fun setAiPersonality(personality: AiPersonality) = updateSettings { it.copy(aiPersonality = personality) }

    fun recordDrillAttempt(drillId: String, correct: Boolean) {
        viewModelScope.launch {
            repository.recordDrillAttempt(drillId, correct)
            if (correct) soundEngine.playSafeChime() else soundEngine.playPenaltyBuzz()
        }
    }

    fun runArenaSimulation(games: Int, doubleDice: Boolean) {
        if (_arenaBusy.value) return
        viewModelScope.launch {
            _arenaBusy.value = true
            val personality = settings.value.aiPersonality
            val result = withContext(Dispatchers.Default) {
                AiDrillEngine.runArenaSimulation(
                    games = games,
                    doubleDice = doubleDice,
                    customHardPersonality = personality,
                    seed = (System.currentTimeMillis() and 0x7FFF_FFFFL).toInt()
                )
            }
            _arenaSummary.value = result
            _arenaBusy.value = false
            soundEngine.playSafeChime()
        }
    }

    fun startAllAiExhibitionMatch() {
        val personality = settings.value.aiPersonality
        val seats = listOf(
            SeatConfig(0, PlayerColor.RED, "Easy Bot", isAi = true, difficulty = Difficulty.EASY),
            SeatConfig(1, PlayerColor.GREEN, "Medium Bot", isAi = true, difficulty = Difficulty.MEDIUM),
            SeatConfig(2, PlayerColor.YELLOW, "Hard Bot", isAi = true, difficulty = Difficulty.HARD),
            SeatConfig(3, PlayerColor.BLUE, "${personality.label} AI", isAi = true, difficulty = Difficulty.HARD)
        )
        _setupSeats.value = seats
        startMatchWithSeats(seats)
    }
    fun toggleAutoRotateBoard() = updateSettings { it.copy(autoRotateBoard = !it.autoRotateBoard) }
    fun toggleAutoRotateToCurrent() = updateSettings { s ->
        val next = !s.autoRotateToCurrent
        if (next) {
            val active = _gameState.value.activePlayer
            if (active != null && !(s.keepAiFixedRotation && active.isAi)) {
                _boardRotationDeg.value = active.color.seatRotationDeg
            }
        }
        s.copy(autoRotateToCurrent = next)
    }
    fun toggleKeepAiFixedRotation() = updateSettings { it.copy(keepAiFixedRotation = !it.keepAiFixedRotation) }
    fun toggleShowMoveHints() = updateSettings { it.copy(showMoveHints = !it.showMoveHints) }
    fun toggleConfirmBeforeMove() = updateSettings {
        _pendingConfirmMove.value = null
        _pendingDiceChoices.value = emptyList()
        it.copy(confirmBeforeMove = !it.confirmBeforeMove)
    }
    fun toggleTurnTimer() = updateSettings { it.copy(turnTimerEnabled = !it.turnTimerEnabled) }
    fun toggleAiAutoFill() = updateSettings { s ->
        val next = !s.aiAutoFillEnabled
        _setupSeats.value = defaultSeats(_selectedPlayerCount.value, _selectedDifficulty.value, profiles.value, next)
        s.copy(aiAutoFillEnabled = next)
    }
    fun toggleOfflineOnlineFallback() = updateSettings { it.copy(offlineOnlineFallback = !it.offlineOnlineFallback) }
    fun toggleKeepScreenAwake() = updateSettings { it.copy(keepScreenAwake = !it.keepScreenAwake) }
    fun toggleBackgroundStateSave() = updateSettings { it.copy(backgroundStateSave = !it.backgroundStateSave) }

    fun setBoardSizePreset(preset: BoardSizePreset) = updateSettings {
        it.copy(boardSizePreset = preset, boardScale = preset.scaleFactor)
    }
    fun setBoardScale(scale: Float) = updateSettingsSilent {
        val clamped = scale.coerceIn(0.80f, 1.0f)
        val matched = BoardSizePreset.entries.minByOrNull { p -> kotlin.math.abs(p.scaleFactor - clamped) }
            ?: BoardSizePreset.AUTO_FIT
        it.copy(boardScale = clamped, boardSizePreset = matched)
    }
    fun setTokenSizePreset(preset: TokenSizePreset) = updateSettings {
        it.copy(tokenSizePreset = preset, tokenScale = preset.scaleMultiplier)
    }
    fun setTokenScale(scale: Float) = updateSettingsSilent {
        val clamped = scale.coerceIn(0.95f, 1.38f)
        val matched = TokenSizePreset.entries.minByOrNull { p -> kotlin.math.abs(p.scaleMultiplier - clamped) }
            ?: TokenSizePreset.EXTRA_LARGE
        it.copy(tokenScale = clamped, tokenSizePreset = matched)
    }

    fun setAiSpeed(speed: AiSpeed) = updateSettings { it.copy(aiSpeed = speed) }
    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setDefaultRotation(deg: Float) = updateSettings {
        _boardRotationDeg.value = deg
        it.copy(defaultBoardRotationDeg = deg)
    }
    fun setGreetingLanguage(lang: GreetingLanguage) = updateSettings { it.copy(greetingLanguage = lang) }
    fun toggleGreetingLanguage() = updateSettings {
        val next = if (it.greetingLanguage == GreetingLanguage.ENGLISH) {
            GreetingLanguage.URDU
        } else GreetingLanguage.ENGLISH
        it.copy(greetingLanguage = next)
    }

    private fun updateSettingsSilent(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
            soundEngine.playClick()
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            aiJob?.cancel()
            timerJob?.cancel()
            undoStack.clear()
            loadedSnapshot = null
            _savedMatchSummary.value = null
            _guestRoomInfo.value = null
            repository.clearAllLocalData()
            showBanner("Local data cleared", "Profiles, saved match & settings reset")
        }
    }

    private fun showBanner(
        title: String,
        subtitle: String? = null,
        accent: androidx.compose.ui.graphics.Color? = null,
        isWarning: Boolean = false
    ) {
        bannerJob?.cancel()
        val msg = BannerMessage(title = title, subtitle = subtitle, accent = accent, isWarning = isWarning)
        _bannerMessage.value = msg
        bannerJob = viewModelScope.launch {
            delay(2800L)
            if (_bannerMessage.value?.id == msg.id) {
                _bannerMessage.value = null
            }
        }
    }

    override fun onCleared() {
        aiJob?.cancel()
        timerJob?.cancel()
        bannerJob?.cancel()
        soundEngine.release()
        super.onCleared()
    }

    companion object {
        fun defaultSeats(
            playerCount: Int,
            difficulty: Difficulty,
            profiles: List<PlayerProfileUi>,
            aiAutoFill: Boolean = true
        ): List<SeatConfig> {
            val colors = PlayerColor.entries
            val activeSeats = if (aiAutoFill) 4 else playerCount.coerceIn(1, 4)
            return colors.take(activeSeats).mapIndexed { idx, color ->
                val isHuman = idx < playerCount
                val prof = profiles.getOrNull(idx)
                SeatConfig(
                    seatIndex = idx,
                    color = color,
                    name = if (isHuman) {
                        prof?.name ?: "Player ${idx + 1}"
                    } else {
                        "${color.displayName} Bot"
                    },
                    isAi = !isHuman,
                    difficulty = difficulty,
                    avatarPath = if (isHuman) prof?.avatarPath else null,
                    profileId = if (isHuman) prof?.id else null
                )
            }
        }
    }
}
