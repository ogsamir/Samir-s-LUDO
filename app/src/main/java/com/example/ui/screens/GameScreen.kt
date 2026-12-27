package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.StatusEvent
import com.example.game.TurnPhase
import com.example.ui.LudoUiState
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.LudoDiceControl
import com.example.ui.components.palette
import com.example.ui.strings.LudoText
import com.example.ui.theme.BoardWoodGrain
import com.example.ui.theme.PolishedBrassBright
import com.example.ui.theme.WalnutBg
import com.example.ui.theme.WalnutBgMid

@Composable
fun GameScreen(
    uiState: LudoUiState,
    onBackClick: () -> Unit,
    onRestartClick: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit,
    onDiceTap: () -> Unit,
    onTokenTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gameState = uiState.gameState
    val currentPlayer = gameState.currentPlayer
    val displayedDice = if (gameState.phase == TurnPhase.ROLLING) {
        uiState.rollingFacePreview
    } else {
        gameState.diceValue
    }
    val canRoll = gameState.phase == TurnPhase.WAITING_FOR_ROLL &&
        !currentPlayer.isBot &&
        !gameState.showWinnerDialog

    val statusText = when {
        gameState.phase == TurnPhase.ROLLING -> LudoText.rollingMessage
        gameState.lastEvent == StatusEvent.TRIPLE_SIX -> LudoText.tripleSixMessage
        gameState.lastEvent == StatusEvent.NO_MOVES -> LudoText.noMovesMessage
        gameState.lastEvent == StatusEvent.CAPTURED_BONUS -> LudoText.capturedBonusMessage
        gameState.lastEvent == StatusEvent.HOME_BONUS -> LudoText.homeBonusMessage
        gameState.lastEvent == StatusEvent.SIX_BONUS -> LudoText.sixBonusMessage
        gameState.phase == TurnPhase.WAITING_FOR_MOVE ->
            LudoText.turnToMove(currentPlayer.color, gameState.diceValue, currentPlayer.isBot)
        else -> LudoText.turnToRoll(currentPlayer.color, currentPlayer.isBot)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(WalnutBg, WalnutBgMid, WalnutBg)
                )
            )
            .drawBehind {
                val rows = 36
                for (i in 0 until rows) {
                    val y = size.height * (i.toFloat() / rows)
                    drawLine(
                        color = BoardWoodGrain.copy(alpha = if (i % 3 == 0) 0.34f else 0.16f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y + (if (i % 2 == 0) 10f else -8f)),
                        strokeWidth = 2f,
                    )
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal top toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("game_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = LudoText.appTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = PolishedBrassBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("game_sound_toggle"),
                ) {
                    Icon(
                        imageVector = if (uiState.preferences.soundEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = stringResource(
                            if (uiState.preferences.soundEnabled) R.string.cd_sound_on
                            else R.string.cd_sound_off
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenRules,
                    modifier = Modifier.testTag("game_rules_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.cd_rules),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRestartClick,
                    modifier = Modifier.testTag("game_restart_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_restart),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Responsive layout: side-by-side on wide screens, stacked centered on phones
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            val isWide = maxWidth >= 680.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        LudoBoardCanvas(
                            gameState = gameState,
                            activeHoppingToken = uiState.activeHoppingToken,
                            onTokenTap = onTokenTap,
                            modifier = Modifier.widthIn(max = 560.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.8f)
                            .widthIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        StatusBanner(
                            message = statusText,
                            activeColor = currentPlayer.color,
                        )
                        gameState.players.forEach { player ->
                            PlayerStatusCard(
                                player = player,
                                isActive = player.color == currentPlayer.color &&
                                    gameState.phase != TurnPhase.FINISHED,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        DicePanel(
                            displayedDice = displayedDice,
                            activeColor = currentPlayer.color,
                            canRoll = canRoll,
                            isRolling = gameState.phase == TurnPhase.ROLLING,
                            rollTrigger = uiState.diceRollTrigger,
                            onDiceTap = onDiceTap,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Top row: Green & Yellow
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PlayerSlot(
                            player = gameState.playerByColor(PlayerColor.GREEN),
                            isActive = currentPlayer.color == PlayerColor.GREEN &&
                                gameState.phase != TurnPhase.FINISHED,
                            modifier = Modifier.weight(1f),
                        )
                        PlayerSlot(
                            player = gameState.playerByColor(PlayerColor.YELLOW),
                            isActive = currentPlayer.color == PlayerColor.YELLOW &&
                                gameState.phase != TurnPhase.FINISHED,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Center realistic walnut Ludo board
                    LudoBoardCanvas(
                        gameState = gameState,
                        activeHoppingToken = uiState.activeHoppingToken,
                        onTokenTap = onTokenTap,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .padding(vertical = 4.dp),
                    )

                    // Bottom row: Red & Blue
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PlayerSlot(
                            player = gameState.playerByColor(PlayerColor.RED),
                            isActive = currentPlayer.color == PlayerColor.RED &&
                                gameState.phase != TurnPhase.FINISHED,
                            modifier = Modifier.weight(1f),
                        )
                        PlayerSlot(
                            player = gameState.playerByColor(PlayerColor.BLUE),
                            isActive = currentPlayer.color == PlayerColor.BLUE &&
                                gameState.phase != TurnPhase.FINISHED,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Bottom dark walnut dice tray
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = PolishedBrassBright.copy(alpha = 0.42f),
                        ),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(currentPlayer.color.palette().bright),
                                    )
                                    Text(
                                        text = LudoText.colorName(currentPlayer.color),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = currentPlayer.color.palette().bright,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = displayedDice.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                AnimatedContent(
                                    targetState = statusText,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "status_text",
                                ) { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            LudoDiceControl(
                                value = displayedDice,
                                activeColor = currentPlayer.color,
                                canRoll = canRoll,
                                isRolling = gameState.phase == TurnPhase.ROLLING,
                                rollTrigger = uiState.diceRollTrigger,
                                onRollClick = onDiceTap,
                                diceSize = 66.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSlot(
    player: PlayerState?,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    if (player == null) {
        Spacer(modifier = modifier.height(52.dp))
    } else {
        PlayerStatusCard(
            player = player,
            isActive = isActive,
            modifier = modifier,
        )
    }
}

@Composable
private fun PlayerStatusCard(
    player: PlayerState,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val pal = player.color.palette()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            pal.main.copy(alpha = 0.24f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
        },
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) PolishedBrassBright else MaterialTheme.colorScheme.outline,
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(pal.main),
                ) {
                    when {
                        player.finishRank != null -> Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = LudoText.wonTag,
                            tint = pal.onMain,
                            modifier = Modifier.size(14.dp),
                        )
                        player.isBot -> Icon(
                            imageVector = Icons.Rounded.SmartToy,
                            contentDescription = LudoText.botTag,
                            tint = pal.onMain,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = LudoText.colorName(player.color),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) PolishedBrassBright else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (player.isBot || player.isHumanPrimary || player.finishRank != null) {
                        Text(
                            text = when {
                                player.finishRank != null -> LudoText.rankLabel(player.finishRank)
                                player.isBot -> LudoText.botTag
                                else -> LudoText.youTag
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) pal.bright else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(4) { idx ->
                    val done = idx < player.finishedCount
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (done) pal.bright else pal.main.copy(alpha = 0.30f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(
    message: String,
    activeColor: PlayerColor,
) {
    val pal = activeColor.palette()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = pal.main.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, PolishedBrassBright.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun DicePanel(
    displayedDice: Int,
    activeColor: PlayerColor,
    canRoll: Boolean,
    isRolling: Boolean,
    rollTrigger: Int,
    onDiceTap: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, PolishedBrassBright.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LudoDiceControl(
                value = displayedDice,
                activeColor = activeColor,
                canRoll = canRoll,
                isRolling = isRolling,
                rollTrigger = rollTrigger,
                onRollClick = onDiceTap,
                diceSize = 80.dp,
            )
            Text(
                text = if (canRoll) LudoText.tapDiceHint else displayedDice.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = if (canRoll) PolishedBrassBright else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
