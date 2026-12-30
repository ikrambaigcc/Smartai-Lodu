package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.LudoRepository
import com.example.data.SerializableGameSnapshot
import com.example.engine.LudoAiEngine
import com.example.engine.LudoRulesEngine
import com.example.model.AiSpeed
import com.example.model.AppSettings
import com.example.model.AvatarImportResult
import com.example.model.BannerMessage
import com.example.model.DailyStreakInfo
import com.example.model.Difficulty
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
import com.example.model.ReleaseManifestInfo
import com.example.model.RulesPreset
import com.example.model.SavedMatchSummary
import com.example.model.ScoreSnapshot
import com.example.model.SeatConfig
import com.example.model.ThemeMode
import com.example.model.TokenState
import com.example.model.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

    private val _bannerMessage = MutableStateFlow<BannerMessage?>(null)
    val bannerMessage: StateFlow<BannerMessage?> = _bannerMessage.asStateFlow()

    private val _pendingConfirmMove = MutableStateFlow<MoveOption?>(null)
    val pendingConfirmMove: StateFlow<MoveOption?> = _pendingConfirmMove.asStateFlow()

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

        val baseState = GameState(
            players = players,
            currentTurnIndex = snap.currentTurnIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0)),
            diceValue = snap.diceValue,
            lastDiceRoll = snap.lastDiceRoll,
            consecutiveSixes = snap.consecutiveSixes,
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
        val finalState = if (restoredPhase == TurnPhase.WAIT_MOVE && snap.diceValue != null) {
            baseState.copy(legalMoves = LudoRulesEngine.computeLegalMoves(baseState, baseState.currentTurnIndex, snap.diceValue))
        } else baseState

        _gameState.value = finalState
        _boardRotationDeg.value = snap.rotationDeg
        _diceDisplayFace.value = snap.diceDisplayFace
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
        matchSavedForCurrentGame = false
        _onMatchFinishedNavigate.value = false

        val normalizedSeats = if (seats.isEmpty()) {
            defaultSeats(4, Difficulty.MEDIUM, profiles.value, settings.value.aiAutoFillEnabled)
        } else seats
        val guestRoom = _guestRoomInfo.value
        val newState = LudoRulesEngine.createInitialGame(
            seats = normalizedSeats,
            rulesPreset = _selectedRulesPreset.value,
            matchMode = _selectedMatchMode.value,
            roomCode = if (_selectedMatchMode.value == MatchMode.ONLINE_GUEST) guestRoom?.roomCode else null,
            isOnlineFallback = _selectedMatchMode.value == MatchMode.ONLINE_GUEST
        )
        _gameState.value = newState
        _diceDisplayFace.value = 6

        val currentSettings = settings.value
        _boardRotationDeg.value = if (currentSettings.autoRotateToCurrent) {
            newState.activePlayer?.color?.seatRotationDeg ?: currentSettings.defaultBoardRotationDeg
        } else {
            currentSettings.defaultBoardRotationDeg
        }

        soundEngine.playSafeChime()
        showBanner("Match Started!", "${newState.activePlayer?.name} rolls first")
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
        if (isHumanInitiated) {
            undoStack.addLast(LudoRulesEngine.snapshot(initialState))
            if (undoStack.size > 12) undoStack.removeFirst()
        }

        _gameState.update { it.copy(phase = TurnPhase.ROLLING, canUndo = undoStack.isNotEmpty()) }
        soundEngine.playDiceRoll()

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            val frames = if (settings.value.aiSpeed == AiSpeed.FAST && !isHumanInitiated) 4 else 8
            val frameDelay = if (settings.value.aiSpeed == AiSpeed.FAST && !isHumanInitiated) 36L else 48L
            repeat(frames) {
                _diceDisplayFace.value = Random.nextInt(1, 7)
                delay(frameDelay)
            }
            val finalRoll = Random.nextInt(1, 7)
            _diceDisplayFace.value = finalRoll

            val outcome = LudoRulesEngine.applyDiceRoll(_gameState.value, finalRoll)
            _gameState.value = outcome.state.copy(canUndo = undoStack.isNotEmpty())
            persistActiveMatchNow()

            when {
                outcome.cancelledByThreeSixes -> {
                    soundEngine.playPenaltyBuzz()
                    showBanner(
                        "3 Consecutive 6s!",
                        "Third roll cancelled — turn passed",
                        isWarning = true
                    )
                    applyAutoRotateIfEnabled()
                    delay(if (settings.value.aiSpeed == AiSpeed.FAST) 350L else 850L)
                    maybeScheduleAiTurn()
                }
                outcome.autoSkipped -> {
                    showBanner(
                        if (outcome.bonusSix) "No Move on 6" else "Auto-Skipped",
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
                    val choice = LudoAiEngine.chooseMove(outcome.state, aiPlayer.difficulty)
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

        val move = state.legalMoves.firstOrNull { it.seatIndex == seatIndex && it.tokenId == tokenId }
            ?: return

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

    fun confirmPendingMove() {
        val pending = _pendingConfirmMove.value ?: return
        _pendingConfirmMove.value = null
        val state = _gameState.value
        undoStack.addLast(LudoRulesEngine.snapshot(state))
        if (undoStack.size > 12) undoStack.removeFirst()
        executeMove(pending)
    }

    fun cancelPendingMove() {
        _pendingConfirmMove.value = null
        soundEngine.playClick()
    }

    private fun executeMove(move: MoveOption) {
        val current = _gameState.value
        if (current.phase == TurnPhase.MATCH_FINISHED) return
        _pendingConfirmMove.value = null
        val outcome = LudoRulesEngine.applyMove(current, move)
        _gameState.value = outcome.state.copy(canUndo = undoStack.isNotEmpty())

        when {
            outcome.matchFinished -> {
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
                    "Sent ${outcome.capturedNames.joinToString()} back to yard • Bonus roll!",
                    accent = outcome.state.players[move.seatIndex].color.primaryColor
                )
            }
            outcome.move.isHomeEntry -> {
                soundEngine.playHomeEntry()
                val bonusNote = if (outcome.bonusRollGranted) " • Bonus roll!" else ""
                showBanner(
                    "HOME! +${LudoRulesEngine.POINTS_HOME_ENTRY}",
                    "${outcome.state.players[move.seatIndex].name} scored a token$bonusNote",
                    accent = outcome.state.players[move.seatIndex].color.primaryColor
                )
            }
            outcome.move.isSafeLanding && !outcome.move.isExit -> {
                soundEngine.playSafeChime()
                if (outcome.bonusRollGranted) {
                    showBanner("Safe Star & Bonus!", "Roll again")
                }
            }
            else -> {
                soundEngine.playTokenMove()
                if (outcome.bonusRollGranted && current.diceValue == 6) {
                    showBanner("Bonus Roll!", "You rolled a 6 — roll again")
                }
            }
        }

        if (!outcome.matchFinished) {
            persistActiveMatchNow()
            applyAutoRotateIfEnabled()
            maybeScheduleAiTurn()
        }
    }

    fun undoLastMove() {
        val snap = undoStack.removeLastOrNull() ?: return
        aiJob?.cancel()
        _pendingConfirmMove.value = null
        val restored = LudoRulesEngine.restoreSnapshot(_gameState.value, snap)
        _gameState.value = restored.copy(canUndo = undoStack.isNotEmpty())
        restored.diceValue?.let { _diceDisplayFace.value = it }
        persistActiveMatchNow()
        showBanner("Move Undone", "Reverted to previous state")
        soundEngine.playClick()
    }

    fun forfeitAndExitMatch() {
        aiJob?.cancel()
        timerJob?.cancel()
        undoStack.clear()
        _pendingConfirmMove.value = null
        loadedSnapshot = null
        _savedMatchSummary.value = null
        viewModelScope.launch { repository.clearActiveGame() }
        soundEngine.playClick()
    }

    private fun applyAutoRotateIfEnabled() {
        if (settings.value.autoRotateToCurrent) {
            _gameState.value.activePlayer?.color?.seatRotationDeg?.let { target ->
                _boardRotationDeg.value = target
            }
        }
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

    // All 11 ON/OFF Settings toggles + preference setters
    fun toggleSound() = updateSettings { it.copy(soundEnabled = !it.soundEnabled) }
    fun toggleHaptics() = updateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    fun toggleAutoRotateBoard() = updateSettings { it.copy(autoRotateBoard = !it.autoRotateBoard) }
    fun toggleAutoRotateToCurrent() = updateSettings { s ->
        val next = !s.autoRotateToCurrent
        if (next) {
            _gameState.value.activePlayer?.color?.seatRotationDeg?.let { _boardRotationDeg.value = it }
        }
        s.copy(autoRotateToCurrent = next)
    }
    fun toggleShowMoveHints() = updateSettings { it.copy(showMoveHints = !it.showMoveHints) }
    fun toggleConfirmBeforeMove() = updateSettings {
        _pendingConfirmMove.value = null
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
