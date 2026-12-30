package com.example.engine

import com.example.model.AiArenaSummary
import com.example.model.AiDrillScenario
import com.example.model.AiPersonality
import com.example.model.Difficulty
import com.example.model.GameState
import com.example.model.MatchMode
import com.example.model.PlayerColor
import com.example.model.RulesPreset
import com.example.model.SeatConfig
import com.example.model.TurnPhase
import kotlin.random.Random

/**
 * Deterministic Tactical Drill Library & AI-vs-AI Arena Simulator.
 * Every drill builds a genuine GameState evaluated by the exact same
 * LudoRulesEngine + LudoAiEngine used in live matches.
 */
object AiDrillEngine {

    fun buildDrills(): List<AiDrillScenario> = listOf(
        captureVsAdvanceDrill(),
        escapeDangerDrill(),
        exactHomeEntryDrill(),
        exitYardVsAdvanceDrill(),
        doubleDiceComboCaptureDrill(),
        doubleDiceSafeDodgeDrill()
    )

    private fun baseSeats(): List<SeatConfig> = listOf(
        SeatConfig(0, PlayerColor.RED, "You (Red)", isAi = false, difficulty = Difficulty.HARD),
        SeatConfig(1, PlayerColor.GREEN, "Green Bot", isAi = true, difficulty = Difficulty.HARD),
        SeatConfig(2, PlayerColor.YELLOW, "Yellow Bot", isAi = true, difficulty = Difficulty.MEDIUM),
        SeatConfig(3, PlayerColor.BLUE, "Blue Bot", isAi = true, difficulty = Difficulty.EASY)
    )

    private fun captureVsAdvanceDrill(): AiDrillScenario {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        // Red tok 0 at steps 1 -> roll 4 hits global 5 capturing Green (steps 44 -> global (13+44)%52=5)
        // Red tok 1 at steps 20 -> plain advance to 24
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 1),
                        p.tokens[1].copy(steps = 20),
                        p.tokens[2].copy(steps = -1),
                        p.tokens[3].copy(steps = -1)
                    )
                )
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 44) else t })
                else -> p
            }
        }
        val state = LudoRulesEngine.applyDiceRoll(base.copy(players = players), 4).state
        return AiDrillScenario(
            id = "drill_capture_bonus",
            title = "Capture vs Plain Advance",
            titleUrdu = "گوٹی کاٹنا بمقابلہ آگے بڑھنا",
            prompt = "You rolled 4. Tap the highest-value Red token!",
            promptUrdu = "آپ کا 4 آیا ہے۔ سب سے بہترین سرخ گوٹی پر ٹیپ کریں!",
            lesson = "Capturing Green awards +50 points, resets a rival 44 steps back to yard, AND grants a bonus roll.",
            lessonUrdu = "سبز گوٹی کاٹنے سے +50 پوائنٹس، مخالف کو واپس گھر، اور ایک اضافی باری ملتی ہے۔",
            difficultyLabel = "Starter",
            doubleDice = false,
            initialState = state,
            optimalTokenId = 0
        )
    }

    private fun escapeDangerDrill(): AiDrillScenario {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        // Red tok 0 at steps 18 (global 18, unprotected!). Green tok 0 at steps 3 (global 16 -> 2 behind Red!)
        // Red tok 1 at steps 10 (safe-ish far ahead of no one). On roll 3, moving tok 0 escapes Green's range (lands 21 -> SAFE STAR!).
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 18),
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
        return AiDrillScenario(
            id = "drill_escape_danger",
            title = "Escape Risk Radar",
            titleUrdu = "خطرے کے دائرے سے نکلنا",
            prompt = "Green lurks 2 tiles behind! Roll is 3 — save your threatened pawn.",
            promptUrdu = "سبز گوٹی صرف 2 خانے پیچھے ہے! 3 کے ساتھ خطرے میں موجود گوٹی بچائیں۔",
            lesson = "Moving Token #1 escapes capture range AND locks onto the Safe Star (square 21) for +8 bonus pts.",
            lessonUrdu = "یہ گوٹی چلانے سے خطرہ بھی ٹل جاتا ہے اور محفوظ ستارے (21) پر +8 پوائنٹس ملتے ہیں۔",
            difficultyLabel = "Tactical",
            doubleDice = false,
            initialState = state,
            optimalTokenId = 0
        )
    }

    private fun exactHomeEntryDrill(): AiDrillScenario {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        // Red tok 0 at steps 54 (exact 2 enters HOME!), tok 1 at steps 25 (plain advance).
        val players = base.players.map { p ->
            if (p.seatIndex == 0) {
                p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 54),
                        p.tokens[1].copy(steps = 25),
                        p.tokens[2].copy(steps = 56),
                        p.tokens[3].copy(steps = 56)
                    )
                )
            } else p
        }
        val state = LudoRulesEngine.applyDiceRoll(base.copy(players = players), 2).state
        return AiDrillScenario(
            id = "drill_exact_home",
            title = "Exact Home Entry",
            titleUrdu = "درست نمبر سے گھر پہنچیں",
            prompt = "Roll is 2. Lock in the +100 Home bonus and bonus roll!",
            promptUrdu = "2 آیا ہے! +100 ہوم بونس اور اضافی باری حاصل کریں۔",
            lesson = "Exact Home entries grant +100 pts, eliminate capture risk permanently, and trigger a bonus roll.",
            lessonUrdu = "درست نمبر سے گھر پہنچنے پر +100 پوائنٹس، مستقل تحفظ اور اضافی باری ملتی ہے۔",
            difficultyLabel = "Starter",
            doubleDice = false,
            initialState = state,
            optimalTokenId = 0
        )
    }

    private fun exitYardVsAdvanceDrill(): AiDrillScenario {
        val base = LudoRulesEngine.createInitialGame(baseSeats(), RulesPreset.INTERNATIONAL, MatchMode.OFFLINE)
        // Red has 1 pawn on board (steps 12) and 3 in yard. Roll is 6 -> exiting yard doubles board presence safely.
        val players = base.players.map { p ->
            if (p.seatIndex == 0) {
                p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 12),
                        p.tokens[1].copy(steps = -1),
                        p.tokens[2].copy(steps = -1),
                        p.tokens[3].copy(steps = -1)
                    )
                )
            } else p
        }
        val state = LudoRulesEngine.applyDiceRoll(base.copy(players = players), 6).state
        return AiDrillScenario(
            id = "drill_exit_yard",
            title = "Exit Yard on 6",
            titleUrdu = "6 پر نئی گوٹی نکالیں",
            prompt = "Only 1 pawn is active and you rolled 6. Choose the strongest play!",
            promptUrdu = "صرف 1 گوٹی میدان میں ہے اور 6 آیا ہے۔ بہترین چال چنیں!",
            lesson = "SmartAI strongly favors bringing a 2nd pawn onto your safe start square before over-extending a lone leader.",
            lessonUrdu = "اسمارٹ AI اکیلی گوٹی کو آگے دھکیلنے کے بجائے محفوظ اسٹارٹ پر دوسری گوٹی نکالنے کو ترجیح دیتا ہے۔",
            difficultyLabel = "Tactical",
            doubleDice = false,
            initialState = state,
            optimalTokenId = 1
        )
    }

    private fun doubleDiceComboCaptureDrill(): AiDrillScenario {
        val base = LudoRulesEngine.createInitialGame(
            seats = baseSeats(),
            rulesPreset = RulesPreset.INTERNATIONAL,
            matchMode = MatchMode.OFFLINE,
            doubleDiceEnabled = true
        )
        // Red tok 0 at steps 1; Green tok 0 at global 7 -> Green steps = (7 - 13 + 52)%52 = 46!
        // With Double Dice 2 & 4, ONLY the combined sum 2+4=6 captures Green!
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 1),
                        p.tokens[1].copy(steps = 19),
                        p.tokens[2].copy(steps = -1),
                        p.tokens[3].copy(steps = -1)
                    )
                )
                1 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 46) else t })
                else -> p
            }
        }
        val state = LudoRulesEngine.applyMultipleDiceRoll(base.copy(players = players), listOf(2, 4)).state
        return AiDrillScenario(
            id = "drill_double_combo_capture",
            title = "Double Dice Combo Strike",
            titleUrdu = "ڈبل ڈائس کمبو اٹیک",
            prompt = "Dice are 2 & 4! Spot the combined 2+4=6 capture.",
            promptUrdu = "ڈائس 2 اور 4 ہیں! 2+4=6 کا مشترکہ کٹاؤ تلاش کریں۔",
            lesson = "In Double Dice mode, combining dice unlocks surprise captures up to 12 tiles away!",
            lessonUrdu = "ڈبل ڈائس موڈ میں دونوں ڈائس جمع کر کے 12 خانے دور بھی گوٹی کاٹی جا سکتی ہے۔",
            difficultyLabel = "Pro",
            doubleDice = true,
            initialState = state,
            optimalTokenId = 0,
            optimalDiceLabel = "2+4=6"
        )
    }

    private fun doubleDiceSafeDodgeDrill(): AiDrillScenario {
        val base = LudoRulesEngine.createInitialGame(
            seats = baseSeats(),
            rulesPreset = RulesPreset.INTERNATIONAL,
            matchMode = MatchMode.OFFLINE,
            doubleDiceEnabled = true
        )
        // Red tok 0 at steps 29 (global 29, threatened by Yellow at global 26 -> dist 3).
        // Landing on 34 (Safe Star!) uses die 5 (29+5=34).
        val players = base.players.map { p ->
            when (p.seatIndex) {
                0 -> p.copy(
                    tokens = listOf(
                        p.tokens[0].copy(steps = 29),
                        p.tokens[1].copy(steps = 11),
                        p.tokens[2].copy(steps = -1),
                        p.tokens[3].copy(steps = -1)
                    )
                )
                2 -> p.copy(tokens = p.tokens.mapIndexed { i, t -> if (i == 0) t.copy(steps = 0) else t })
                else -> p
            }
        }
        val state = LudoRulesEngine.applyMultipleDiceRoll(base.copy(players = players), listOf(1, 5)).state
        return AiDrillScenario(
            id = "drill_double_safe_dodge",
            title = "Double Dice Safe Dodge",
            titleUrdu = "ڈبل ڈائس محفوظ بچاؤ",
            prompt = "Yellow can strike Token #1! Use dice 1 & 5 to land on Star 34.",
            promptUrdu = "پیلی گوٹی حملے کے لیے تیار ہے! 5 سے محفوظ ستارے (34) پر پہنچیں۔",
            lesson = "In Double Dice, always check whether a single die lands on a Safe Star before committing the combined sum.",
            lessonUrdu = "ڈبل ڈائس میں مجموعہ چلانے سے پہلے چیک کریں کہ آیا ایک ڈائس سے محفوظ ستارہ مل رہا ہے۔",
            difficultyLabel = "Pro",
            doubleDice = true,
            initialState = state,
            optimalTokenId = 0,
            optimalDiceLabel = "5"
        )
    }

    /**
     * Real deterministic AI-vs-AI simulation running actual LudoRulesEngine games.
     * Pit Easy vs Medium vs Hard (Balanced) vs Hard (Hunter) head-to-head.
     */
    fun runArenaSimulation(
        games: Int,
        doubleDice: Boolean,
        customHardPersonality: AiPersonality = AiPersonality.BALANCED,
        seed: Int = 2026
    ): AiArenaSummary {
        val startNs = System.nanoTime()
        val rng = Random(seed)
        val count = games.coerceIn(5, 100)
        val wins = mutableMapOf(
            "Easy" to 0,
            "Medium" to 0,
            "Hard" to 0,
            customHardPersonality.label to 0
        )
        val captures = mutableMapOf(
            "Easy" to 0,
            "Medium" to 0,
            "Hard" to 0,
            customHardPersonality.label to 0
        )
        // Unique labels so two Hard seats don't collide in the map
        val seatLabels = listOf(
            "Easy Bot",
            "Medium Bot",
            "Hard Balanced",
            "Hard ${customHardPersonality.label}"
        )
        wins.clear()
        captures.clear()
        seatLabels.forEach {
            wins[it] = 0
            captures[it] = 0
        }

        var totalTurns = 0

        repeat(count) {
            val seats = listOf(
                SeatConfig(0, PlayerColor.RED, seatLabels[0], isAi = true, difficulty = Difficulty.EASY),
                SeatConfig(1, PlayerColor.GREEN, seatLabels[1], isAi = true, difficulty = Difficulty.MEDIUM),
                SeatConfig(2, PlayerColor.YELLOW, seatLabels[2], isAi = true, difficulty = Difficulty.HARD),
                SeatConfig(3, PlayerColor.BLUE, seatLabels[3], isAi = true, difficulty = Difficulty.HARD)
            )
            var state = LudoRulesEngine.createInitialGame(
                seats = seats,
                rulesPreset = RulesPreset.INTERNATIONAL,
                matchMode = MatchMode.OFFLINE,
                doubleDiceEnabled = doubleDice
            ).copy(currentTurnIndex = it % 4)
            var safetyTicks = 0
            while (!state.isMatchOver && safetyTicks < 600) {
                safetyTicks++
                val active = state.activePlayer ?: break
                if (state.phase == TurnPhase.WAIT_ROLL) {
                    val rolled = if (doubleDice) {
                        listOf(rng.nextInt(1, 7), rng.nextInt(1, 7))
                    } else {
                        listOf(rng.nextInt(1, 7))
                    }
                    state = LudoRulesEngine.applyMultipleDiceRoll(state, rolled).state
                } else if (state.phase == TurnPhase.WAIT_MOVE) {
                    val personality = if (active.seatIndex == 3) customHardPersonality else AiPersonality.BALANCED
                    val choice = LudoAiEngine.chooseMove(state, active.difficulty, rng, personality)
                        ?: break
                    state = LudoRulesEngine.applyMove(state, choice).state
                } else break
            }

            val rankings = LudoRulesEngine.sortedRankings(state)
            val winnerName = rankings.firstOrNull()?.name
            if (winnerName != null) {
                wins[winnerName] = (wins[winnerName] ?: 0) + 1
            }
            state.players.forEach { p ->
                captures[p.name] = (captures[p.name] ?: 0) + p.captures
            }
            totalTurns += state.turnNumber
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return AiArenaSummary(
            gamesSimulated = count,
            doubleDice = doubleDice,
            winsByDifficulty = wins,
            avgCapturesByDifficulty = captures.mapValues { it.value.toFloat() / count },
            avgTurnsPerGame = totalTurns.toFloat() / count,
            durationMs = elapsedMs
        )
    }
}
