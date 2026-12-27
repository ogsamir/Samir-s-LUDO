package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.LudoSoundPlayer
import com.example.data.LudoPreferences
import com.example.data.UserPreferences
import com.example.game.GameConfig
import com.example.game.GameMode
import com.example.game.LudoBot
import com.example.game.LudoEngine
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.StatusEvent
import com.example.game.TurnPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen {
    HOME,
    GAME,
}

sealed class HapticCue {
    data object LightTap : HapticCue()
    data object StrongImpact : HapticCue()
}

data class LudoUiState(
    val screen: AppScreen = AppScreen.HOME,
    val preferences: UserPreferences = UserPreferences(),
    val selectedMode: GameMode = GameMode.PASS_AND_PLAY,
    val selectedPlayerCount: Int = 4,
    val selectedHumanColor: PlayerColor = PlayerColor.RED,
    val gameState: LudoGameState = LudoEngine.createNewGame(GameConfig()),
    val showRulesDialog: Boolean = false,
    val showExitConfirm: Boolean = false,
    val showRestartConfirm: Boolean = false,
    val rollingFacePreview: Int = 6,
    val diceRollTrigger: Int = 0,
    val activeHoppingToken: Pair<PlayerColor, Int>? = null,
)

class LudoViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = LudoPreferences(application)
    private val soundPlayer = LudoSoundPlayer()

    private val _uiState = MutableStateFlow(LudoUiState())
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    private val _hapticCues = MutableSharedFlow<HapticCue>(extraBufferCapacity = 8)
    val hapticCues: SharedFlow<HapticCue> = _hapticCues.asSharedFlow()

    private var turnJob: Job? = null
    private var initializedFromPrefs = false

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                soundPlayer.enabled = prefs.soundEnabled
                _uiState.update { state ->
                    if (!initializedFromPrefs) {
                        initializedFromPrefs = true
                        val initialConfig = GameConfig(
                            mode = prefs.lastMode,
                            playerCount = prefs.lastPlayerCount,
                            humanColor = prefs.lastHumanColor,
                            tripleSixForfeits = prefs.tripleSixForfeits,
                            autoMoveSingle = prefs.autoMoveSingle,
                        )
                        state.copy(
                            preferences = prefs,
                            selectedMode = prefs.lastMode,
                            selectedPlayerCount = prefs.lastPlayerCount,
                            selectedHumanColor = prefs.lastHumanColor,
                            gameState = LudoEngine.createNewGame(initialConfig),
                        )
                    } else {
                        state.copy(
                            preferences = prefs,
                            gameState = state.gameState.copy(
                                config = state.gameState.config.copy(
                                    tripleSixForfeits = prefs.tripleSixForfeits,
                                    autoMoveSingle = prefs.autoMoveSingle,
                                )
                            ),
                        )
                    }
                }
            }
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.preferences.soundEnabled
        soundPlayer.enabled = next
        viewModelScope.launch { prefsRepo.setSoundEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.preferences.hapticsEnabled
        viewModelScope.launch { prefsRepo.setHapticsEnabled(next) }
    }

    fun toggleTripleSixForfeits() {
        val next = !_uiState.value.preferences.tripleSixForfeits
        viewModelScope.launch { prefsRepo.setTripleSixForfeits(next) }
    }

    fun toggleAutoMoveSingle() {
        val next = !_uiState.value.preferences.autoMoveSingle
        viewModelScope.launch { prefsRepo.setAutoMoveSingle(next) }
    }

    fun selectMode(mode: GameMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun selectPlayerCount(count: Int) {
        _uiState.update { it.copy(selectedPlayerCount = count.coerceIn(2, 4)) }
    }

    fun selectHumanColor(color: PlayerColor) {
        _uiState.update { it.copy(selectedHumanColor = color) }
    }

    fun openRules(show: Boolean) {
        _uiState.update { it.copy(showRulesDialog = show) }
    }

    fun requestExitGame(show: Boolean) {
        _uiState.update { it.copy(showExitConfirm = show) }
    }

    fun requestRestartGame(show: Boolean) {
        _uiState.update { it.copy(showRestartConfirm = show) }
    }

    fun startNewGame() {
        turnJob?.cancel()
        val state = _uiState.value
        val config = GameConfig(
            mode = state.selectedMode,
            playerCount = state.selectedPlayerCount,
            humanColor = state.selectedHumanColor,
            tripleSixForfeits = state.preferences.tripleSixForfeits,
            autoMoveSingle = state.preferences.autoMoveSingle,
        )
        viewModelScope.launch {
            prefsRepo.saveSetup(config.mode, config.playerCount, config.humanColor)
        }
        val newGame = LudoEngine.createNewGame(config)
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = newGame,
                showExitConfirm = false,
                showRestartConfirm = false,
                activeHoppingToken = null,
                rollingFacePreview = 6,
            )
        }
        maybeScheduleBotTurn()
    }

    fun restartCurrentMatch() {
        turnJob?.cancel()
        val config = _uiState.value.gameState.config
        _uiState.update {
            it.copy(
                gameState = LudoEngine.createNewGame(config),
                showRestartConfirm = false,
                activeHoppingToken = null,
                rollingFacePreview = 6,
            )
        }
        maybeScheduleBotTurn()
    }

    fun continueAfterWinner() {
        _uiState.update {
            it.copy(
                gameState = it.gameState.copy(
                    showWinnerDialog = false,
                    hasContinuedAfterWinner = true,
                )
            )
        }
        maybeScheduleBotTurn()
    }

    fun exitToHome() {
        turnJob?.cancel()
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                showExitConfirm = false,
                showRestartConfirm = false,
                activeHoppingToken = null,
            )
        }
    }

    fun onDiceTapped() {
        val gs = _uiState.value.gameState
        if (gs.phase != TurnPhase.WAITING_FOR_ROLL || gs.currentPlayer.isBot || gs.showWinnerDialog) {
            return
        }
        rollDiceInternal()
    }

    fun onTokenTapped(tokenId: Int) {
        val gs = _uiState.value.gameState
        if (gs.phase != TurnPhase.WAITING_FOR_MOVE || gs.currentPlayer.isBot || gs.showWinnerDialog) {
            return
        }
        if (tokenId !in gs.movableTokenIds) return
        moveTokenWithAnimation(tokenId)
    }

    private fun rollDiceInternal() {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            emitHaptic(HapticCue.LightTap)
            _uiState.update {
                it.copy(
                    diceRollTrigger = it.diceRollTrigger + 1,
                    gameState = it.gameState.copy(
                        phase = TurnPhase.ROLLING,
                        lastEvent = StatusEvent.NONE,
                    ),
                )
            }
            launch { soundPlayer.playDiceRoll() }

            repeat(7) { step ->
                _uiState.update { it.copy(rollingFacePreview = Random.nextInt(1, 7)) }
                delay(if (step < 5) 55L else 85L)
            }

            val finalRoll = Random.nextInt(1, 7)
            val afterRoll = LudoEngine.applyDiceRoll(_uiState.value.gameState, finalRoll)
            if (finalRoll == 6 && afterRoll.lastEvent != StatusEvent.TRIPLE_SIX) {
                launch { soundPlayer.playSix() }
                emitHaptic(HapticCue.StrongImpact)
            }

            _uiState.update {
                it.copy(
                    rollingFacePreview = finalRoll,
                    gameState = afterRoll,
                )
            }

            when (afterRoll.phase) {
                TurnPhase.WAITING_FOR_ROLL -> {
                    delay(820L)
                    maybeScheduleBotTurn()
                }
                TurnPhase.WAITING_FOR_MOVE -> {
                    if (afterRoll.currentPlayer.isBot) {
                        delay(420L)
                        val chosenId = LudoBot.chooseBestTokenId(afterRoll)
                        if (chosenId != null) {
                            moveTokenWithAnimation(chosenId)
                        }
                    } else if (afterRoll.config.autoMoveSingle && afterRoll.movableTokenIds.size == 1) {
                        delay(300L)
                        moveTokenWithAnimation(afterRoll.movableTokenIds.first())
                    }
                }
                else -> Unit
            }
        }
    }

    private fun moveTokenWithAnimation(tokenId: Int) {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val startState = _uiState.value.gameState
            val playerColor = startState.currentPlayer.color
            val outcome = LudoEngine.applyTokenMove(startState, tokenId)
            if (outcome.pathSteps.isEmpty()) return@launch

            _uiState.update {
                it.copy(
                    gameState = it.gameState.copy(
                        phase = TurnPhase.ANIMATING_MOVE,
                        movableTokenIds = emptySet(),
                    ),
                    activeHoppingToken = playerColor to tokenId,
                )
            }

            for (stepProgress in outcome.pathSteps) {
                _uiState.update { current ->
                    val updatedPlayers = current.gameState.players.map { p ->
                        if (p.color == playerColor) {
                            p.copy(tokens = p.tokens.map { t ->
                                if (t.id == tokenId) t.copy(progress = stepProgress) else t
                            })
                        } else {
                            p
                        }
                    }
                    current.copy(
                        gameState = current.gameState.copy(players = updatedPlayers)
                    )
                }
                emitHaptic(HapticCue.LightTap)
                launch { soundPlayer.playStep() }
                delay(if (outcome.pathSteps.size == 1) 170L else 125L)
            }

            if (outcome.capturedTokens.isNotEmpty()) {
                emitHaptic(HapticCue.StrongImpact)
                launch { soundPlayer.playCapture() }
                delay(180L)
            } else if (outcome.reachedHome) {
                emitHaptic(HapticCue.StrongImpact)
                launch { soundPlayer.playHome() }
                delay(200L)
            }

            if (outcome.newState.showWinnerDialog) {
                launch { soundPlayer.playWin() }
                emitHaptic(HapticCue.StrongImpact)
            }

            _uiState.update {
                it.copy(
                    gameState = outcome.newState,
                    activeHoppingToken = null,
                )
            }

            if (!outcome.newState.showWinnerDialog && outcome.newState.phase == TurnPhase.WAITING_FOR_ROLL) {
                maybeScheduleBotTurn()
            }
        }
    }

    private fun maybeScheduleBotTurn() {
        val gs = _uiState.value.gameState
        if (gs.screenReadyForBot()) {
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                delay(650L)
                val latest = _uiState.value.gameState
                if (latest.screenReadyForBot()) {
                    rollDiceInternal()
                }
            }
        }
    }

    private fun LudoGameState.screenReadyForBot(): Boolean =
        _uiState.value.screen == AppScreen.GAME &&
            phase == TurnPhase.WAITING_FOR_ROLL &&
            currentPlayer.isBot &&
            !showWinnerDialog

    private fun emitHaptic(cue: HapticCue) {
        if (_uiState.value.preferences.hapticsEnabled) {
            _hapticCues.tryEmit(cue)
        }
    }

    override fun onCleared() {
        turnJob?.cancel()
        super.onCleared()
    }
}
