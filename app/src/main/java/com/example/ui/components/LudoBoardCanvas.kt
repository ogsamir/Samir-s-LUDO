package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.BoardPoint
import com.example.game.LudoCoordinates
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.theme.BoardBrassDark
import com.example.ui.theme.BoardBrassInlay
import com.example.ui.theme.BoardCellIvoryBottom
import com.example.ui.theme.BoardCellIvoryTop
import com.example.ui.theme.BoardCellSafeBottom
import com.example.ui.theme.BoardCellSafeTop
import com.example.ui.theme.BoardGridHighlight
import com.example.ui.theme.BoardGridSeam
import com.example.ui.theme.BoardWoodGrain
import com.example.ui.theme.BoardWoodLight
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.BoardWoodOuter
import com.example.ui.theme.PolishedBrassBright
import com.example.ui.theme.StarGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderedToken(
    val token: TokenState,
    val center: Offset,
    val radius: Float,
    val isMovable: Boolean,
    val isHopping: Boolean,
)

@Composable
fun LudoBoardCanvas(
    gameState: LudoGameState,
    activeHoppingToken: Pair<PlayerColor, Int>?,
    onTokenTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestGameState by rememberUpdatedState(gameState)
    val latestOnTap by rememberUpdatedState(onTokenTap)

    val pulseTransition = rememberInfiniteTransition(label = "token_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_value",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(elevation = 18.dp, shape = RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .testTag("ludo_board_canvas")
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val state = latestGameState
                    if (state.phase != TurnPhase.WAITING_FOR_MOVE || state.currentPlayer.isBot) {
                        return@detectTapGestures
                    }
                    val framePx = size.width * 0.042f
                    val boardPx = size.width - framePx * 2f
                    val cell = boardPx / 15f
                    val rendered = computeRenderedTokens(
                        state = state,
                        origin = Offset(framePx, framePx),
                        cell = cell,
                        activeHoppingToken = null,
                    )
                    val hit = rendered
                        .filter { it.isMovable }
                        .minByOrNull { hypot(it.center.x - tapOffset.x, it.center.y - tapOffset.y) }
                    if (hit != null) {
                        val dist = hypot(hit.center.x - tapOffset.x, hit.center.y - tapOffset.y)
                        if (dist <= cell * 1.15f) {
                            latestOnTap(hit.token.id)
                        }
                    }
                }
            },
    ) {
        val total = size.minDimension
        val frame = total * 0.042f
        val boardSize = total - frame * 2f
        val cell = boardSize / 15f
        val origin = Offset(frame, frame)

        // Outer handcrafted walnut wood frame with directional studio light
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(BoardWoodLight, BoardWoodMid, BoardWoodOuter),
                start = Offset.Zero,
                end = Offset(total, total),
            ),
            size = Size(total, total),
        )

        // Subtle horizontal & vertical wood-grain streaks across the frame
        val grainCount = 26
        for (i in 0 until grainCount) {
            val y = total * (i.toFloat() / grainCount)
            drawLine(
                color = BoardWoodGrain.copy(alpha = if (i % 3 == 0) 0.24f else 0.12f),
                start = Offset(0f, y),
                end = Offset(total, y + (if (i % 2 == 0) 6f else -5f)),
                strokeWidth = total * 0.004f,
            )
        }

        // Inlaid antique brass pinstripe bordering the playing field
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(PolishedBrassBright, BoardBrassInlay, BoardBrassDark, BoardBrassInlay),
                start = Offset(frame * 0.55f, frame * 0.55f),
                end = Offset(total - frame * 0.55f, total - frame * 0.55f),
            ),
            topLeft = Offset(frame * 0.62f, frame * 0.62f),
            size = Size(total - frame * 1.24f, total - frame * 1.24f),
            cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
            style = Stroke(width = frame * 0.09f),
        )

        // 4 tiny corner brass rivets
        val rivetOffset = frame * 0.36f
        listOf(
            Offset(rivetOffset, rivetOffset),
            Offset(total - rivetOffset, rivetOffset),
            Offset(rivetOffset, total - rivetOffset),
            Offset(total - rivetOffset, total - rivetOffset),
        ).forEach { rivetCenter ->
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = frame * 0.13f,
                center = Offset(rivetCenter.x + 1f, rivetCenter.y + 1.5f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFEAB0), BoardBrassInlay, BoardBrassDark),
                    center = Offset(rivetCenter.x - 1.5f, rivetCenter.y - 1.5f),
                    radius = frame * 0.18f,
                ),
                radius = frame * 0.12f,
                center = rivetCenter,
            )
        }

        // Recessed lacquered maple/ivory playing surface base
        drawRect(
            color = BoardCellIvoryBottom,
            topLeft = origin,
            size = Size(boardSize, boardSize),
        )

        // 4 richly varnished home yards (6x6 each)
        PlayerColor.CLOCKWISE_ORDER.forEach { color ->
            drawRealisticHomeYard(
                color = color,
                origin = origin,
                cell = cell,
                isActive = gameState.currentPlayer.color == color &&
                    gameState.playerByColor(color) != null &&
                    gameState.phase != TurnPhase.FINISHED,
                pulse = pulse,
                isInMatch = gameState.playerByColor(color) != null,
            )
        }

        // 52 beveled shared track cells
        LudoCoordinates.SHARED_TRACK.forEachIndexed { idx, (col, row) ->
            val topLeft = Offset(origin.x + col * cell, origin.y + row * cell)
            val isStart = idx == 0 || idx == 13 || idx == 26 || idx == 39
            val isStar = idx in LudoCoordinates.STAR_ONLY_INDICES

            if (isStart) {
                val pal = when (idx) {
                    0 -> PlayerColor.RED.palette()
                    13 -> PlayerColor.GREEN.palette()
                    26 -> PlayerColor.YELLOW.palette()
                    else -> PlayerColor.BLUE.palette()
                }
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(pal.bright.copy(alpha = 0.85f), pal.main, pal.deep.copy(alpha = 0.85f)),
                        start = topLeft,
                        end = Offset(topLeft.x + cell, topLeft.y + cell),
                    ),
                    topLeft = topLeft,
                    size = Size(cell, cell),
                )
            } else {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = if (isStar) {
                            listOf(BoardCellSafeTop, BoardCellSafeBottom)
                        } else {
                            listOf(BoardCellIvoryTop, BoardCellIvoryBottom)
                        },
                        start = topLeft,
                        end = Offset(topLeft.x + cell, topLeft.y + cell),
                    ),
                    topLeft = topLeft,
                    size = Size(cell, cell),
                )
            }

            // Inner top-left bevel highlight + crisp dark wood seam
            drawLine(
                color = BoardGridHighlight.copy(alpha = if (isStart) 0.30f else 0.72f),
                start = topLeft,
                end = Offset(topLeft.x + cell, topLeft.y),
                strokeWidth = cell * 0.045f,
            )
            drawLine(
                color = BoardGridHighlight.copy(alpha = if (isStart) 0.25f else 0.65f),
                start = topLeft,
                end = Offset(topLeft.x, topLeft.y + cell),
                strokeWidth = cell * 0.045f,
            )
            drawRect(
                color = BoardGridSeam.copy(alpha = 0.85f),
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = cell * 0.036f),
            )

            // Raised brass/ivory safe star medallion
            if (idx in LudoCoordinates.SAFE_TRACK_INDICES) {
                val c = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
                val starColor = when {
                    isStar -> StarGold
                    idx == 26 -> Color(0xFF472C00).copy(alpha = 0.80f)
                    else -> Color.White.copy(alpha = 0.92f)
                }
                drawSafeStar(center = Offset(c.x, c.y + cell * 0.03f), radius = cell * 0.31f, color = Color.Black.copy(alpha = 0.16f))
                drawSafeStar(center = c, radius = cell * 0.30f, color = starColor)
            }
        }

        // Colored lacquered home lanes
        PlayerColor.CLOCKWISE_ORDER.forEach { color ->
            val pal = color.palette()
            LudoCoordinates.homeLaneCells(color).forEach { (col, row) ->
                val topLeft = Offset(origin.x + col * cell, origin.y + row * cell)
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(pal.bright.copy(alpha = 0.88f), pal.main, pal.deep.copy(alpha = 0.9f)),
                        start = topLeft,
                        end = Offset(topLeft.x + cell, topLeft.y + cell),
                    ),
                    topLeft = topLeft,
                    size = Size(cell, cell),
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.42f),
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    style = Stroke(width = cell * 0.035f),
                )
            }
            drawEntryArrow(color, origin, cell)
        }

        // Center 3x3 inlaid home triangles + gleaming brass medallion
        drawRealisticCenterFinish(origin, cell)

        // Subtle warm overhead lacquer sheen across entire playing field
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.13f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.06f),
                ),
                start = origin,
                end = Offset(origin.x + boardSize, origin.y + boardSize),
            ),
            topLeft = origin,
            size = Size(boardSize, boardSize),
        )

        // Crisp recessed inner shadow around wood frame lip
        drawRect(
            color = BoardWoodOuter.copy(alpha = 0.72f),
            topLeft = origin,
            size = Size(boardSize, boardSize),
            style = Stroke(width = cell * 0.08f),
        )

        // Render glossy 3D turned pawns
        val renderedTokens = computeRenderedTokens(
            state = gameState,
            origin = origin,
            cell = cell,
            activeHoppingToken = activeHoppingToken,
        )
        val sortedTokens = renderedTokens.sortedBy { rt ->
            when {
                rt.isHopping -> 3
                rt.isMovable -> 2
                rt.token.color == gameState.currentPlayer.color -> 1
                else -> 0
            }
        }
        for (rt in sortedTokens) {
            drawRealisticPawn(rt, pulse)
        }
    }
}

private fun DrawScope.drawRealisticHomeYard(
    color: PlayerColor,
    origin: Offset,
    cell: Float,
    isActive: Boolean,
    pulse: Float,
    isInMatch: Boolean,
) {
    val pal = color.palette()
    val x = origin.x + color.yardOriginCol * cell
    val y = origin.y + color.yardOriginRow * cell
    val yardSize = 6f * cell
    val dimAlpha = if (isInMatch) 1f else 0.34f

    // Rich lacquered colored wood base
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                pal.bright.copy(alpha = 0.92f * dimAlpha),
                pal.main.copy(alpha = dimAlpha),
                pal.deep.copy(alpha = dimAlpha),
            ),
            start = Offset(x, y),
            end = Offset(x + yardSize, y + yardSize),
        ),
        topLeft = Offset(x, y),
        size = Size(yardSize, yardSize),
    )

    // Subtle brass double inlay border inside each yard
    val inlayPad = cell * 0.30f
    drawRoundRect(
        color = Color(0xFFFFE5A0).copy(alpha = if (isInMatch) 0.38f else 0.14f),
        topLeft = Offset(x + inlayPad, y + inlayPad),
        size = Size(yardSize - inlayPad * 2f, yardSize - inlayPad * 2f),
        cornerRadius = CornerRadius(cell * 0.25f, cell * 0.25f),
        style = Stroke(width = cell * 0.04f),
    )

    // Recessed cream ivory courtyard tray with soft shadow
    val pad = cell * 0.88f
    val innerSize = yardSize - pad * 2f
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.22f * dimAlpha),
        topLeft = Offset(x + pad, y + pad + cell * 0.05f),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.42f, cell * 0.42f),
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(BoardCellIvoryTop, BoardCellIvoryBottom),
            start = Offset(x + pad, y + pad),
            end = Offset(x + pad + innerSize, y + pad + innerSize),
        ),
        topLeft = Offset(x + pad, y + pad),
        size = Size(innerSize, innerSize),
        cornerRadius = CornerRadius(cell * 0.42f, cell * 0.42f),
        alpha = if (isInMatch) 1f else 0.72f,
    )

    // Active turn warm brass spotlight glow
    if (isActive) {
        drawRoundRect(
            color = PolishedBrassBright.copy(alpha = 0.55f + pulse * 0.40f),
            topLeft = Offset(x + cell * 0.12f, y + cell * 0.12f),
            size = Size(yardSize - cell * 0.24f, yardSize - cell * 0.24f),
            cornerRadius = CornerRadius(cell * 0.22f, cell * 0.22f),
            style = Stroke(width = cell * 0.16f),
        )
    }

    // Recessed circular pawn sockets
    for (id in 0 until 4) {
        val pt = LudoCoordinates.yardPoint(color, id)
        val cx = origin.x + pt.x * cell
        val cy = origin.y + pt.y * cell
        val wellRadius = cell * 0.58f

        // Outer concave shadow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.yardTint, pal.trackTint.copy(alpha = 0.9f * dimAlpha)),
                center = Offset(cx + cell * 0.06f, cy + cell * 0.06f),
                radius = wellRadius * 1.15f,
            ),
            radius = wellRadius,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = pal.deep.copy(alpha = 0.35f * dimAlpha),
            radius = wellRadius,
            center = Offset(cx, cy),
            style = Stroke(width = cell * 0.065f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f * dimAlpha),
            radius = wellRadius * 0.88f,
            center = Offset(cx - cell * 0.02f, cy - cell * 0.02f),
            style = Stroke(width = cell * 0.03f),
        )
    }

    drawRect(
        color = BoardWoodOuter.copy(alpha = 0.50f),
        topLeft = Offset(x, y),
        size = Size(yardSize, yardSize),
        style = Stroke(width = cell * 0.038f),
    )
}

private fun DrawScope.drawEntryArrow(color: PlayerColor, origin: Offset, cell: Float) {
    val pal = color.palette()
    val (cx, cy, angleDeg) = when (color) {
        PlayerColor.RED -> Triple(origin.x + 7.5f * cell, origin.y + 14.5f * cell, -90f)
        PlayerColor.GREEN -> Triple(origin.x + 0.5f * cell, origin.y + 7.5f * cell, 0f)
        PlayerColor.YELLOW -> Triple(origin.x + 7.5f * cell, origin.y + 0.5f * cell, 90f)
        PlayerColor.BLUE -> Triple(origin.x + 14.5f * cell, origin.y + 7.5f * cell, 180f)
    }
    val r = cell * 0.24f
    val rad = Math.toRadians(angleDeg.toDouble())
    val tip = Offset(cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat())
    val backLeft = Offset(
        cx + (cos(rad + 2.35) * r).toFloat(),
        cy + (sin(rad + 2.35) * r).toFloat(),
    )
    val backRight = Offset(
        cx + (cos(rad - 2.35) * r).toFloat(),
        cy + (sin(rad - 2.35) * r).toFloat(),
    )
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(backLeft.x, backLeft.y)
        lineTo(backRight.x, backRight.y)
        close()
    }
    drawPath(path = path, color = pal.main)
}

private fun DrawScope.drawRealisticCenterFinish(origin: Offset, cell: Float) {
    val left = origin.x + 6f * cell
    val top = origin.y + 6f * cell
    val right = origin.x + 9f * cell
    val bottom = origin.y + 9f * cell
    val center = Offset(origin.x + 7.5f * cell, origin.y + 7.5f * cell)

    // Green left
    val gp = PlayerColor.GREEN.palette()
    drawPath(
        path = Path().apply { moveTo(left, top); lineTo(center.x, center.y); lineTo(left, bottom); close() },
        brush = Brush.linearGradient(listOf(gp.bright, gp.main, gp.deep), Offset(left, top), center),
    )
    // Yellow top
    val yp = PlayerColor.YELLOW.palette()
    drawPath(
        path = Path().apply { moveTo(left, top); lineTo(right, top); lineTo(center.x, center.y); close() },
        brush = Brush.linearGradient(listOf(yp.bright, yp.main, yp.deep), Offset(left, top), Offset(right, center.y)),
    )
    // Blue right
    val bp = PlayerColor.BLUE.palette()
    drawPath(
        path = Path().apply { moveTo(right, top); lineTo(right, bottom); lineTo(center.x, center.y); close() },
        brush = Brush.linearGradient(listOf(bp.bright, bp.main, bp.deep), Offset(right, top), center),
    )
    // Red bottom
    val rp = PlayerColor.RED.palette()
    drawPath(
        path = Path().apply { moveTo(left, bottom); lineTo(right, bottom); lineTo(center.x, center.y); close() },
        brush = Brush.linearGradient(listOf(rp.bright, rp.main, rp.deep), center, Offset(right, bottom)),
    )

    // Antique brass seams dividing home triangles
    val lineStroke = cell * 0.055f
    drawLine(BoardBrassInlay, Offset(left, top), Offset(right, bottom), lineStroke)
    drawLine(BoardBrassInlay, Offset(right, top), Offset(left, bottom), lineStroke)
    drawRect(
        color = BoardBrassInlay,
        topLeft = Offset(left, top),
        size = Size(3f * cell, 3f * cell),
        style = Stroke(width = lineStroke),
    )

    // Center raised brass & ivory medallion
    drawCircle(
        color = Color.Black.copy(alpha = 0.28f),
        radius = cell * 0.38f,
        center = Offset(center.x, center.y + cell * 0.04f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF1C7), BoardBrassInlay, BoardBrassDark),
            center = Offset(center.x - cell * 0.1f, center.y - cell * 0.1f),
            radius = cell * 0.45f,
        ),
        radius = cell * 0.37f,
        center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(BoardCellIvoryTop, BoardCellIvoryBottom),
            center = Offset(center.x - cell * 0.08f, center.y - cell * 0.08f),
            radius = cell * 0.32f,
        ),
        radius = cell * 0.28f,
        center = center,
    )
    drawSafeStar(center = center, radius = cell * 0.20f, color = StarGold)
}

private fun DrawScope.drawSafeStar(center: Offset, radius: Float, color: Color) {
    val points = 5
    val innerRadius = radius * 0.44f
    val path = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) radius else innerRadius
        val angle = -PI / 2.0 + i * PI / points
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun computeRenderedTokens(
    state: LudoGameState,
    origin: Offset,
    cell: Float,
    activeHoppingToken: Pair<PlayerColor, Int>?,
): List<RenderedToken> {
    val allTokens = state.players.flatMap { it.tokens }
    val groupedByCell = allTokens.groupBy { token ->
        when {
            token.isInYard -> "yard_${token.color}_${token.id}"
            token.isFinished -> "done_${token.color}_${token.id}"
            token.isOnSharedTrack -> "track_${token.globalTrackIndex()}"
            else -> "lane_${token.color}_${token.progress}"
        }
    }

    val results = mutableListOf<RenderedToken>()
    for ((_, group) in groupedByCell) {
        val count = group.size
        val baseRadius = when {
            group.first().isInYard -> cell * 0.42f
            group.first().isFinished -> cell * 0.22f
            count == 1 -> cell * 0.38f
            count == 2 -> cell * 0.29f
            count == 3 -> cell * 0.25f
            else -> cell * 0.22f
        }
        group.forEachIndexed { idx, token ->
            val pt: BoardPoint = LudoCoordinates.tokenPoint(token.color, token.progress, token.id)
            val spreadOffset = if (count <= 1 || token.isInYard || token.isFinished) {
                Offset.Zero
            } else {
                val angle = (2.0 * PI * idx) / count - PI / 4.0
                val dist = cell * if (count == 2) 0.19f else 0.24f
                Offset((cos(angle) * dist).toFloat(), (sin(angle) * dist).toFloat())
            }
            val isMovable = state.phase == TurnPhase.WAITING_FOR_MOVE &&
                !state.currentPlayer.isBot &&
                token.color == state.currentPlayer.color &&
                token.id in state.movableTokenIds
            val isHopping = activeHoppingToken != null &&
                activeHoppingToken.first == token.color &&
                activeHoppingToken.second == token.id
            results.add(
                RenderedToken(
                    token = token,
                    center = Offset(
                        x = origin.x + pt.x * cell + spreadOffset.x,
                        y = origin.y + pt.y * cell + spreadOffset.y,
                    ),
                    radius = if (isHopping) baseRadius * 1.22f else baseRadius,
                    isMovable = isMovable,
                    isHopping = isHopping,
                )
            )
        }
    }
    return results
}

// Realistic 3D turned glossy wooden/acrylic pawn with brass base ring and studio specular dome
private fun DrawScope.drawRealisticPawn(rt: RenderedToken, pulse: Float) {
    val pal = rt.token.color.palette()
    val c = rt.center
    val r = rt.radius

    // Pulsing golden selection halo beneath movable pawns
    if (rt.isMovable) {
        val ringRadius = r * (1.28f + pulse * 0.28f)
        drawCircle(
            color = PolishedBrassBright.copy(alpha = 0.35f + (1f - pulse) * 0.25f),
            radius = ringRadius,
            center = c,
        )
        drawCircle(
            color = PolishedBrassBright.copy(alpha = 0.92f),
            radius = ringRadius,
            center = c,
            style = Stroke(width = r * 0.18f),
        )
    }

    // Cast drop shadow onto varnished board
    val shadowOffsetY = if (rt.isHopping) r * 0.48f else r * 0.22f
    val shadowOffsetX = if (rt.isHopping) r * 0.18f else r * 0.08f
    drawCircle(
        color = Color.Black.copy(alpha = if (rt.isHopping) 0.36f else 0.34f),
        radius = r * 1.02f,
        center = Offset(c.x + shadowOffsetX, c.y + shadowOffsetY),
    )

    // Machined antique brass base ring
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFFEAB0), BoardBrassInlay, BoardBrassDark),
            start = Offset(c.x - r, c.y - r),
            end = Offset(c.x + r, c.y + r),
        ),
        radius = r,
        center = c,
    )

    // Deep glossy pawn skirt / lower flange
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.main, pal.deep),
            center = Offset(c.x - r * 0.22f, c.y - r * 0.24f),
            radius = r * 1.30f,
        ),
        radius = r * 0.86f,
        center = c,
    )

    // Inner turned neck ridge shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.28f),
        radius = r * 0.62f,
        center = Offset(c.x + r * 0.04f, c.y + r * 0.05f),
    )

    // Raised translucent lacquered top dome (shifted slightly toward overhead light)
    val headCenter = Offset(c.x - r * 0.04f, c.y - r * 0.08f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.bright, pal.main, pal.deep),
            center = Offset(headCenter.x - r * 0.22f, headCenter.y - r * 0.24f),
            radius = r * 0.90f,
        ),
        radius = r * 0.56f,
        center = headCenter,
    )

    // Sharp studio glass catchlight on top-left of pawn head
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = r * 0.16f,
        center = Offset(headCenter.x - r * 0.20f, headCenter.y - r * 0.22f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.30f),
        radius = r * 0.09f,
        center = Offset(headCenter.x + r * 0.18f, headCenter.y + r * 0.20f),
    )
}
