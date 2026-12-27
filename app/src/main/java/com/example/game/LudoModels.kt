package com.example.game

enum class PlayerColor(
    val startIndex: Int,
    val yardOriginCol: Int,
    val yardOriginRow: Int,
) {
    RED(startIndex = 0, yardOriginCol = 0, yardOriginRow = 9),
    GREEN(startIndex = 13, yardOriginCol = 0, yardOriginRow = 0),
    YELLOW(startIndex = 26, yardOriginCol = 9, yardOriginRow = 0),
    BLUE(startIndex = 39, yardOriginCol = 9, yardOriginRow = 9);

    companion object {
        val CLOCKWISE_ORDER = listOf(RED, GREEN, YELLOW, BLUE)
    }
}

enum class GameMode {
    PASS_AND_PLAY,
    VS_COMPUTER,
}

enum class TurnPhase {
    WAITING_FOR_ROLL,
    ROLLING,
    WAITING_FOR_MOVE,
    ANIMATING_MOVE,
    FINISHED,
}

data class TokenState(
    val id: Int,
    val color: PlayerColor,
    val progress: Int = -1, // -1 yard, 0..50 shared ring, 51..55 home lane, 56 finished
) {
    val isInYard: Boolean get() = progress == -1
    val isFinished: Boolean get() = progress == 56
    val isOnSharedTrack: Boolean get() = progress in 0..50
    val isInHomeLane: Boolean get() = progress in 51..55

    fun globalTrackIndex(): Int? =
        if (isOnSharedTrack) (color.startIndex + progress) % 52 else null
}

data class PlayerState(
    val color: PlayerColor,
    val isBot: Boolean,
    val isHumanPrimary: Boolean = false,
    val tokens: List<TokenState> = (0 until 4).map { TokenState(id = it, color = color) },
    val finishRank: Int? = null,
) {
    val finishedCount: Int get() = tokens.count { it.isFinished }
    val allFinished: Boolean get() = finishedCount == 4
}

data class GameConfig(
    val mode: GameMode = GameMode.PASS_AND_PLAY,
    val playerCount: Int = 4,
    val humanColor: PlayerColor = PlayerColor.RED,
    val tripleSixForfeits: Boolean = true,
    val autoMoveSingle: Boolean = true,
)

enum class StatusEvent {
    NONE,
    NO_MOVES,
    TRIPLE_SIX,
    CAPTURED_BONUS,
    HOME_BONUS,
    SIX_BONUS,
}

data class MoveOutcome(
    val newState: LudoGameState,
    val capturedTokens: List<TokenState>,
    val reachedHome: Boolean,
    val earnedBonusRoll: Boolean,
    val pathSteps: List<Int>, // sequence of progress values for hopping animation
)

data class LudoGameState(
    val config: GameConfig,
    val players: List<PlayerState>,
    val currentTurnIndex: Int = 0,
    val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val diceValue: Int = 6,
    val consecutiveSixes: Int = 0,
    val movableTokenIds: Set<Int> = emptySet(),
    val finishOrder: List<PlayerColor> = emptyList(),
    val lastEvent: StatusEvent = StatusEvent.NONE,
    val showWinnerDialog: Boolean = false,
    val hasContinuedAfterWinner: Boolean = false,
) {
    val currentPlayer: PlayerState get() = players[currentTurnIndex]
    val winner: PlayerColor? get() = finishOrder.firstOrNull()

    fun playerByColor(color: PlayerColor): PlayerState? =
        players.firstOrNull { it.color == color }
}
