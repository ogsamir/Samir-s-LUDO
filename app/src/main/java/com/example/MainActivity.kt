package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.HapticCue
import com.example.ui.LudoViewModel
import com.example.ui.components.RulesDialog
import com.example.ui.components.WinnerDialog
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.strings.LudoText
import com.example.ui.theme.SamirLudoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SamirLudoTheme {
                SamirLudoApp()
            }
        }
    }
}

@Composable
fun SamirLudoApp(viewModel: LudoViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        viewModel.hapticCues.collect { cue ->
            when (cue) {
                HapticCue.LightTap -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                HapticCue.StrongImpact -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    AnimatedContent(
        targetState = uiState.screen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screen_switch",
    ) { screen ->
        when (screen) {
            AppScreen.HOME -> {
                HomeScreen(
                    uiState = uiState,
                    onSelectMode = viewModel::selectMode,
                    onSelectPlayerCount = viewModel::selectPlayerCount,
                    onSelectHumanColor = viewModel::selectHumanColor,
                    onToggleSound = viewModel::toggleSound,
                    onOpenRules = { viewModel.openRules(true) },
                    onStartGame = viewModel::startNewGame,
                )
            }
            AppScreen.GAME -> {
                BackHandler {
                    viewModel.requestExitGame(true)
                }
                GameScreen(
                    uiState = uiState,
                    onBackClick = { viewModel.requestExitGame(true) },
                    onRestartClick = { viewModel.requestRestartGame(true) },
                    onToggleSound = viewModel::toggleSound,
                    onOpenRules = { viewModel.openRules(true) },
                    onDiceTap = viewModel::onDiceTapped,
                    onTokenTap = viewModel::onTokenTapped,
                )
            }
        }
    }

    if (uiState.showRulesDialog) {
        RulesDialog(
            preferences = uiState.preferences,
            onToggleSound = viewModel::toggleSound,
            onToggleHaptics = viewModel::toggleHaptics,
            onToggleTripleSix = viewModel::toggleTripleSixForfeits,
            onToggleAutoMove = viewModel::toggleAutoMoveSingle,
            onDismiss = { viewModel.openRules(false) },
        )
    }

    if (uiState.showExitConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.requestExitGame(false) },
            title = { Text(LudoText.confirmExitTitle) },
            text = { Text(LudoText.confirmExitBody) },
            confirmButton = {
                Button(
                    onClick = viewModel::exitToHome,
                    modifier = Modifier.testTag("confirm_exit_button"),
                ) {
                    Text(LudoText.confirmLeave)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.requestExitGame(false) },
                    modifier = Modifier.testTag("cancel_exit_button"),
                ) {
                    Text(LudoText.cancel)
                }
            },
        )
    }

    if (uiState.showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.requestRestartGame(false) },
            title = { Text(LudoText.confirmRestartTitle) },
            text = { Text(LudoText.confirmRestartBody) },
            confirmButton = {
                Button(
                    onClick = viewModel::restartCurrentMatch,
                    modifier = Modifier.testTag("confirm_restart_button"),
                ) {
                    Text(LudoText.confirmRestart)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.requestRestartGame(false) },
                    modifier = Modifier.testTag("cancel_restart_button"),
                ) {
                    Text(LudoText.cancel)
                }
            },
        )
    }

    if (uiState.screen == AppScreen.GAME && uiState.gameState.showWinnerDialog) {
        WinnerDialog(
            gameState = uiState.gameState,
            onPlayAgain = viewModel::restartCurrentMatch,
            onContinuePlaying = viewModel::continueAfterWinner,
            onHome = viewModel::exitToHome,
        )
    }
}
