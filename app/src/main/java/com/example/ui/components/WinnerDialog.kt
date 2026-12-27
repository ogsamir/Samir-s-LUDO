package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.LudoGameState
import com.example.game.TurnPhase
import com.example.ui.strings.LudoText
import com.example.ui.theme.LudoBluePalette
import com.example.ui.theme.LudoGreenPalette
import com.example.ui.theme.LudoRedPalette
import com.example.ui.theme.LudoYellowPalette
import com.example.ui.theme.PolishedBrassBright
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val radius: Float,
    val swayAmplitude: Float,
    val color: Color,
)

@Composable
fun WinnerDialog(
    gameState: LudoGameState,
    onPlayAgain: () -> Unit,
    onContinuePlaying: () -> Unit,
    onHome: () -> Unit,
) {
    val winner = gameState.winner ?: return
    val canContinue = gameState.phase != TurnPhase.FINISHED &&
        gameState.players.count { !it.allFinished } >= 2

    val confettiColors = remember {
        listOf(
            LudoRedPalette.bright,
            LudoGreenPalette.bright,
            LudoYellowPalette.bright,
            LudoBluePalette.bright,
            PolishedBrassBright,
        )
    }
    val pieces = remember {
        val rng = Random(42)
        List(28) {
            ConfettiPiece(
                xFraction = rng.nextFloat(),
                startYOffset = rng.nextFloat(),
                speed = 0.6f + rng.nextFloat() * 0.7f,
                radius = 4f + rng.nextFloat() * 5f,
                swayAmplitude = 6f + rng.nextFloat() * 14f,
                color = confettiColors[rng.nextInt(confettiColors.size)],
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confetti_progress",
    )

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, PolishedBrassBright.copy(alpha = 0.55f)),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    pieces.forEach { piece ->
                        val yFrac = (piece.startYOffset + progress * piece.speed) % 1f
                        val x = size.width * piece.xFraction +
                            sin((yFrac * 6.28f) + piece.startYOffset * 4f) * piece.swayAmplitude
                        val y = size.height * yFrac
                        drawCircle(
                            color = piece.color.copy(alpha = 0.28f),
                            radius = piece.radius,
                            center = Offset(x, y),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(winner.palette().main),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = LudoText.gameOverTitle,
                            tint = winner.palette().onMain,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    Text(
                        text = LudoText.gameOverTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = LudoText.winnerSubtitle(winner),
                        style = MaterialTheme.typography.titleMedium,
                        color = winner.palette().bright,
                        textAlign = TextAlign.Center,
                    )

                    val orderedPlayers = gameState.players.sortedBy { p ->
                        p.finishRank ?: (100 - p.finishedCount)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        orderedPlayers.forEachIndexed { idx, player ->
                            val rank = player.finishRank ?: (idx + 1)
                            val pal = player.color.palette()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(pal.main),
                                        )
                                        Text(
                                            text = LudoText.colorName(player.color) +
                                                if (player.isBot) " (${LudoText.botTag})" else "",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (rank == 1) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Text(
                                        text = if (player.finishRank != null) {
                                            LudoText.rankLabel(rank)
                                        } else {
                                            "${player.finishedCount}/4"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (rank == 1) pal.bright else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Button(
                        onClick = onPlayAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("winner_play_again_button"),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(text = LudoText.playAgain, style = MaterialTheme.typography.labelLarge)
                    }

                    if (canContinue) {
                        OutlinedButton(
                            onClick = onContinuePlaying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("winner_continue_button"),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = LudoText.continueMatch,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    TextButton(
                        onClick = onHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("winner_home_button"),
                    ) {
                        Text(text = LudoText.backHome, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
