package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.PlayerColor
import com.example.ui.theme.DiceDepthSide
import com.example.ui.theme.DiceIvoryEdge
import com.example.ui.theme.DiceIvoryLight
import com.example.ui.theme.DiceIvoryMid
import com.example.ui.theme.DicePipDark
import com.example.ui.theme.DicePipRed
import com.example.ui.theme.PolishedBrassBright
import kotlinx.coroutines.launch

@Composable
fun LudoDiceControl(
    value: Int,
    activeColor: PlayerColor,
    canRoll: Boolean,
    isRolling: Boolean,
    rollTrigger: Int,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    diceSize: Dp = 74.dp,
) {
    val palette = activeColor.palette()
    val rotZ = remember { Animatable(0f) }
    val rotX = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(1f) }
    val hopY = remember { Animatable(0f) }

    LaunchedEffect(rollTrigger) {
        if (rollTrigger > 0) {
            rotZ.snapTo(0f)
            rotX.snapTo(0f)
            scaleAnim.snapTo(0.88f)
            hopY.snapTo(0f)

            launch {
                rotZ.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                )
            }
            launch {
                rotX.animateTo(
                    targetValue = 180f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                )
                rotX.snapTo(0f)
            }
            launch {
                hopY.animateTo(-18f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                hopY.animateTo(
                    0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "dice_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

    val cdText = stringResource(R.string.cd_dice, value.coerceIn(1, 6))
    val effectiveScale = scaleAnim.value * if (canRoll && !isRolling) pulseScale else 1f
    val containerShape = RoundedCornerShape(22.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(diceSize + 22.dp)
            .clip(containerShape)
            .semantics { contentDescription = cdText }
            .testTag("dice_roll_button")
            .clickable(
                enabled = canRoll && !isRolling,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = PolishedBrassBright),
                onClick = onRollClick,
            ),
    ) {
        if (canRoll && !isRolling) {
            Box(
                modifier = Modifier
                    .size(diceSize + 14.dp)
                    .border(
                        width = 2.5.dp,
                        color = PolishedBrassBright.copy(alpha = glowAlpha),
                        shape = RoundedCornerShape(22.dp),
                    )
                    .background(
                        color = palette.main.copy(alpha = glowAlpha * 0.20f),
                        shape = RoundedCornerShape(22.dp),
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(diceSize)
                .graphicsLayer {
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                    translationY = hopY.value
                    rotationZ = if (isRolling) rotZ.value else 0f
                    rotationX = if (isRolling) rotX.value else 0f
                    cameraDistance = 12f * density
                },
        ) {
            Canvas(modifier = Modifier.size(diceSize)) {
                val s = size.minDimension
                val depth = s * 0.08f
                val faceSize = s - depth
                val corner = CornerRadius(s * 0.22f, s * 0.22f)

                // Realistic grounded drop shadow on walnut wood
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(depth * 0.45f, depth * 1.15f),
                    size = Size(faceSize, faceSize),
                    cornerRadius = corner,
                )

                // 3D beveled ivory side/bottom extrusion
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(DiceIvoryEdge, DiceDepthSide),
                        startY = depth * 0.4f,
                        endY = s,
                    ),
                    topLeft = Offset(0f, depth),
                    size = Size(s, faceSize),
                    cornerRadius = corner,
                )

                // Main glossy ivory top face
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(DiceIvoryLight, DiceIvoryMid, DiceIvoryEdge),
                        center = Offset(faceSize * 0.28f, faceSize * 0.22f),
                        radius = faceSize * 1.25f,
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(s, faceSize + depth * 0.15f),
                    cornerRadius = corner,
                )

                // Subtle studio specular edge rim
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.90f),
                            Color.Transparent,
                            DiceDepthSide.copy(alpha = 0.55f),
                        ),
                        start = Offset.Zero,
                        end = Offset(s, faceSize),
                    ),
                    topLeft = Offset(s * 0.03f, s * 0.03f),
                    size = Size(s * 0.94f, faceSize - s * 0.03f),
                    cornerRadius = CornerRadius(s * 0.19f, s * 0.19f),
                    style = Stroke(width = s * 0.028f),
                )

                // Concave recessed pips with inner shadow & rim highlight
                val pipRadius = s * 0.094f
                val pipColor = if (value == 1 || value == 6) DicePipRed else DicePipDark
                val lo = s * 0.26f
                val mid = s * 0.50f
                val hi = s * 0.74f
                val vShift = -depth * 0.35f

                val pips = when (value.coerceIn(1, 6)) {
                    1 -> listOf(Offset(mid, mid + vShift))
                    2 -> listOf(Offset(lo, lo + vShift), Offset(hi, hi + vShift))
                    3 -> listOf(
                        Offset(lo, lo + vShift),
                        Offset(mid, mid + vShift),
                        Offset(hi, hi + vShift),
                    )
                    4 -> listOf(
                        Offset(lo, lo + vShift), Offset(hi, lo + vShift),
                        Offset(lo, hi + vShift), Offset(hi, hi + vShift),
                    )
                    5 -> listOf(
                        Offset(lo, lo + vShift), Offset(hi, lo + vShift),
                        Offset(mid, mid + vShift),
                        Offset(lo, hi + vShift), Offset(hi, hi + vShift),
                    )
                    else -> listOf(
                        Offset(lo, lo + vShift), Offset(hi, lo + vShift),
                        Offset(lo, mid + vShift), Offset(hi, mid + vShift),
                        Offset(lo, hi + vShift), Offset(hi, hi + vShift),
                    )
                }

                for (p in pips) {
                    // Bottom bright lip of concave dimple
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f),
                        radius = pipRadius * 1.06f,
                        center = Offset(p.x, p.y + s * 0.016f),
                    )
                    // Recessed pip well with radial depth shading
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                pipColor.copy(alpha = 0.85f),
                                pipColor,
                                Color.Black.copy(alpha = 0.92f),
                            ),
                            center = Offset(p.x + pipRadius * 0.20f, p.y + pipRadius * 0.24f),
                            radius = pipRadius * 1.2f,
                        ),
                        radius = pipRadius,
                        center = p,
                    )
                    // Glossy lacquered catchlight inside dimple
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f),
                        radius = pipRadius * 0.24f,
                        center = Offset(p.x - pipRadius * 0.24f, p.y - pipRadius * 0.26f),
                    )
                }
            }
        }
    }
}
