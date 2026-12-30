package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.model.ThemeMode
import com.example.ui.screens.BrandingKitScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RulesGuideScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.WinnerScreen
import com.example.ui.theme.SmartAILudoTheme

object LudoRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_SETUP = "setup"
    const val ROUTE_GAME = "game"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_WINNER = "winner"
    const val ROUTE_RULES = "rules"
    const val ROUTE_BRANDING = "branding"
    const val ROUTE_PRIVACY = "privacy"
}

@Composable
fun SmartAILudoApp(vm: LudoViewModel = viewModel()) {
    val settings by vm.settings.collectAsState()
    val dailyStreak by vm.dailyStreak.collectAsState()
    val releaseManifest by vm.releaseManifest.collectAsState()
    val savedMatchSummary by vm.savedMatchSummary.collectAsState()
    val profiles by vm.profiles.collectAsState()
    val matchHistory by vm.matchHistory.collectAsState()
    val selectedPlayerCount by vm.selectedPlayerCount.collectAsState()
    val selectedDifficulty by vm.selectedDifficulty.collectAsState()
    val selectedMatchMode by vm.selectedMatchMode.collectAsState()
    val selectedRulesPreset by vm.selectedRulesPreset.collectAsState()
    val setupSeats by vm.setupSeats.collectAsState()
    val guestRoomInfo by vm.guestRoomInfo.collectAsState()
    val guestRoomBusy by vm.guestRoomBusy.collectAsState()
    val gameState by vm.gameState.collectAsState()
    val diceDisplayFace by vm.diceDisplayFace.collectAsState()
    val boardRotationDeg by vm.boardRotationDeg.collectAsState()
    val bannerMessage by vm.bannerMessage.collectAsState()
    val pendingConfirmMove by vm.pendingConfirmMove.collectAsState()
    val shouldNavigateToWinner by vm.onMatchFinishedNavigate.collectAsState()

    val navController = rememberNavController()

    SmartAILudoTheme(darkTheme = settings.themeMode == ThemeMode.DARK_SLATE) {
        NavHost(
            navController = navController,
            startDestination = LudoRoutes.ROUTE_HOME
        ) {
            composable(LudoRoutes.ROUTE_HOME) {
                HomeScreen(
                    selectedPlayerCount = selectedPlayerCount,
                    selectedDifficulty = selectedDifficulty,
                    selectedMatchMode = selectedMatchMode,
                    dailyStreak = dailyStreak,
                    savedMatchSummary = savedMatchSummary,
                    guestRoomInfo = guestRoomInfo,
                    guestRoomBusy = guestRoomBusy,
                    onSelectPlayerCount = vm::selectPlayerCount,
                    onSelectDifficulty = vm::selectDifficulty,
                    onSelectMatchMode = vm::selectMatchMode,
                    onCreateGuestRoom = vm::createGuestRoom,
                    onJoinGuestRoom = vm::joinGuestRoom,
                    onResumeSavedMatch = {
                        if (vm.resumeSavedMatch()) {
                            navController.navigate(LudoRoutes.ROUTE_GAME)
                        }
                    },
                    onDiscardSavedMatch = vm::discardSavedMatch,
                    onQuickPlay = {
                        vm.startQuickPlay()
                        navController.navigate(LudoRoutes.ROUTE_GAME)
                    },
                    onOpenSetup = { navController.navigate(LudoRoutes.ROUTE_SETUP) },
                    onOpenProfile = { navController.navigate(LudoRoutes.ROUTE_PROFILE) },
                    onOpenSettings = { navController.navigate(LudoRoutes.ROUTE_SETTINGS) },
                    onOpenRulesGuide = { navController.navigate(LudoRoutes.ROUTE_RULES) },
                    onOpenBrandingKit = { navController.navigate(LudoRoutes.ROUTE_BRANDING) },
                    onOpenPrivacyPolicy = { navController.navigate(LudoRoutes.ROUTE_PRIVACY) }
                )
            }

            composable(LudoRoutes.ROUTE_SETUP) {
                SetupScreen(
                    seats = setupSeats,
                    rulesPreset = selectedRulesPreset,
                    defaultRotationDeg = settings.defaultBoardRotationDeg,
                    onBack = { navController.popBackStack() },
                    onUpdateSeatName = vm::updateSeatName,
                    onToggleSeatAi = vm::toggleSeatAi,
                    onUpdateSeatDifficulty = vm::updateSeatDifficulty,
                    onCycleSeatColor = vm::cycleSeatColor,
                    onPickSeatAvatar = vm::pickSeatAvatar,
                    onRemoveSeatAvatar = vm::removeSeatAvatar,
                    onSelectRulesPreset = vm::selectRulesPreset,
                    onSelectDefaultRotation = vm::setDefaultRotation,
                    onStartMatch = {
                        vm.startConfiguredMatch()
                        navController.navigate(LudoRoutes.ROUTE_GAME) {
                            popUpTo(LudoRoutes.ROUTE_HOME)
                        }
                    }
                )
            }

            composable(LudoRoutes.ROUTE_GAME) {
                GameScreen(
                    gameState = gameState,
                    diceDisplayFace = diceDisplayFace,
                    rotationDegrees = boardRotationDeg,
                    settings = settings,
                    bannerMessage = bannerMessage,
                    pendingConfirmMove = pendingConfirmMove,
                    shouldNavigateToWinner = shouldNavigateToWinner,
                    onMatchFinishedConsumed = vm::consumeMatchFinishedNavigation,
                    onNavigateToWinner = {
                        navController.navigate(LudoRoutes.ROUTE_WINNER)
                    },
                    onPersistLifecycle = vm::persistActiveMatchNow,
                    onOpenRulesGuide = { navController.navigate(LudoRoutes.ROUTE_RULES) },
                    onRollDice = vm::onDiceClicked,
                    onTokenTap = vm::onTokenClicked,
                    onConfirmMove = vm::confirmPendingMove,
                    onCancelConfirmMove = vm::cancelPendingMove,
                    onUndo = vm::undoLastMove,
                    onRotate90 = vm::rotateBoardBy90,
                    onSetRotation = vm::setBoardRotation,
                    onToggleAutoRotate = vm::toggleAutoRotateToCurrent,
                    onToggleSound = vm::toggleSound,
                    onRestartMatch = vm::rematch,
                    onForfeitExit = {
                        vm.forfeitAndExitMatch()
                        navController.popBackStack(LudoRoutes.ROUTE_HOME, inclusive = false)
                    }
                )
            }

            composable(LudoRoutes.ROUTE_PROFILE) {
                ProfileScreen(
                    profiles = profiles,
                    matchHistory = matchHistory,
                    onBack = { navController.popBackStack() },
                    onUpdateName = vm::updateProfileName,
                    onUpdateColor = vm::updateProfileColor,
                    onUploadAvatar = vm::uploadProfileAvatar,
                    onRemoveAvatar = vm::removeProfileAvatar,
                    onCreateProfile = vm::createNewProfile
                )
            }

            composable(LudoRoutes.ROUTE_SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onOpenRulesGuide = { navController.navigate(LudoRoutes.ROUTE_RULES) },
                    onOpenBrandingKit = { navController.navigate(LudoRoutes.ROUTE_BRANDING) },
                    onOpenPrivacyPolicy = { navController.navigate(LudoRoutes.ROUTE_PRIVACY) },
                    onToggleSound = vm::toggleSound,
                    onToggleHaptics = vm::toggleHaptics,
                    onToggleAutoRotateBoard = vm::toggleAutoRotateBoard,
                    onToggleAutoRotateToCurrent = vm::toggleAutoRotateToCurrent,
                    onToggleShowMoveHints = vm::toggleShowMoveHints,
                    onToggleConfirmBeforeMove = vm::toggleConfirmBeforeMove,
                    onToggleTurnTimer = vm::toggleTurnTimer,
                    onToggleAiAutoFill = vm::toggleAiAutoFill,
                    onToggleOfflineOnlineFallback = vm::toggleOfflineOnlineFallback,
                    onToggleKeepScreenAwake = vm::toggleKeepScreenAwake,
                    onToggleBackgroundStateSave = vm::toggleBackgroundStateSave,
                    onSetAiSpeed = vm::setAiSpeed,
                    onSetThemeMode = vm::setThemeMode,
                    onSetDefaultRotation = vm::setDefaultRotation,
                    onSetGreetingLanguage = vm::setGreetingLanguage,
                    onClearLocalData = {
                        vm.clearAllLocalData()
                        navController.popBackStack(LudoRoutes.ROUTE_HOME, inclusive = false)
                    }
                )
            }

            composable(LudoRoutes.ROUTE_RULES) {
                RulesGuideScreen(
                    onBack = { navController.popBackStack() },
                    onQuickPlay = {
                        vm.startQuickPlay()
                        navController.navigate(LudoRoutes.ROUTE_GAME) {
                            popUpTo(LudoRoutes.ROUTE_HOME)
                        }
                    }
                )
            }

            composable(LudoRoutes.ROUTE_BRANDING) {
                BrandingKitScreen(
                    releaseManifest = releaseManifest,
                    onBack = { navController.popBackStack() },
                    onOpenPrivacyPolicy = { navController.navigate(LudoRoutes.ROUTE_PRIVACY) },
                    onBumpVersion = vm::bumpReleaseVersion
                )
            }

            composable(LudoRoutes.ROUTE_PRIVACY) {
                PrivacyPolicyScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(LudoRoutes.ROUTE_WINNER) {
                WinnerScreen(
                    gameState = gameState,
                    greetingLanguage = settings.greetingLanguage,
                    onToggleGreetingLanguage = vm::toggleGreetingLanguage,
                    onRematch = {
                        vm.rematch()
                        navController.navigate(LudoRoutes.ROUTE_GAME) {
                            popUpTo(LudoRoutes.ROUTE_HOME)
                        }
                    },
                    onContinueRankings = {
                        vm.continueForRemainingRankings()
                        navController.popBackStack()
                    },
                    onChangeMode = {
                        navController.popBackStack(LudoRoutes.ROUTE_HOME, inclusive = false)
                    }
                )
            }
        }
    }
}
