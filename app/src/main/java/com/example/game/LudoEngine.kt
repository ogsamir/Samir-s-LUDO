package com.example.game

object LudoEngine {
    const val FINISH_PROGRESS = 56
    const val MAX_SHARED_PROGRESS = 50

    fun createNewGame(config: GameConfig): LudoGameState {
        val colors = activeColorsFor(config)
        val players = colors.map { color ->
            val isHumanPrimary = config.mode == GameMode.VS_COMPUTER && color == config.humanColor
            val isBot = config.mode == GameMode.VS_COMPUTER && color != config.humanColor
            PlayerState(
                color = color,
                isBot = isBot,
                isHumanPrimary = isHumanPrimary,
            )
        }
        // Start turn on the human player when playing vs Computer so the user goes first!
        val startingIndex = if (config.mode == GameMode.VS_COMPUTER) {
            players.indexOfFirst { it.color == config.humanColor }.coerceAtLeast(0)
        } else {
            0
        }
        return LudoGameState(
            config = config,
            players = players,
            currentTurnIndex = startingIndex,
            phase = TurnPhase.WAITING_FOR_ROLL,
            diceValue = 6,
        )
    }

    fun activeColorsFor(config: GameConfig): List<PlayerColor> {
        val count = config.playerCount.coerceIn(2, 4)
        return when (count) {
            2 -> {
                if (config.mode == GameMode.VS_COMPUTER) {
                    val human = config.humanColor
                    val opposite = when (human) {
                        PlayerColor.RED -> PlayerColor.YELLOW
                        PlayerColor.YELLOW -> PlayerColor.RED
                        PlayerColor.GREEN -> PlayerColor.BLUE
                        PlayerColor.BLUE -> PlayerColor.GREEN
                    }
                    listOf(human, opposite)
                } else {
                    listOf(PlayerColor.RED, PlayerColor.YELLOW)
                }
            }
            3 -> {
                val excluded = if (config.mode == GameMode.VS_COMPUTER) {
                    when (config.humanColor) {
                        PlayerColor.BLUE -> PlayerColor.YELLOW
                        PlayerColor.YELLOW -> PlayerColor.BLUE
                        PlayerColor.GREEN -> PlayerColor.BLUE
                        PlayerColor.RED -> PlayerColor.BLUE
                    }
                } else {
                    PlayerColor.BLUE
                }
                PlayerColor.CLOCKWISE_ORDER.filter { it != excluded }
            }
            else -> PlayerColor.CLOCKWISE_ORDER
        }
    }

    fun canTokenMove(token: TokenState, roll: Int): Boolean {
        if (token.isFinished || roll !in 1..6) return false
        return if (token.isInYard) {
            roll == 6
        } else {
            token.progress + roll <= FINISH_PROGRESS
        }
    }

    fun getMovableTokenIds(player: PlayerState, roll: Int): Set<Int> =
        player.tokens
            .filter { canTokenMove(it, roll) }
            .map { it.id }
            .toSet()

    fun applyDiceRoll(state: LudoGameState, roll: Int): LudoGameState {
        require(roll in 1..6) { "Dice roll must be 1..6" }
        val current = state.currentPlayer
        val nextSixes = if (roll == 6) state.consecutiveSixes + 1 else 0

        if (state.config.tripleSixForfeits && nextSixes >= 3) {
            val nextIdx = findNextActivePlayerIndex(state.players, state.currentTurnIndex)
            return state.copy(
                diceValue = roll,
                consecutiveSixes = 0,
                currentTurnIndex = nextIdx,
                phase = TurnPhase.WAITING_FOR_ROLL,
                movableTokenIds = emptySet(),
                lastEvent = StatusEvent.TRIPLE_SIX,
            )
        }

        val movable = getMovableTokenIds(current, roll)
        return if (movable.isEmpty()) {
            val nextIdx = findNextActivePlayerIndex(state.players, state.currentTurnIndex)
            state.copy(
                diceValue = roll,
                consecutiveSixes = 0,
                currentTurnIndex = nextIdx,
                phase = TurnPhase.WAITING_FOR_ROLL,
                movableTokenIds = emptySet(),
                lastEvent = StatusEvent.NO_MOVES,
            )
        } else {
            state.copy(
                diceValue = roll,
                consecutiveSixes = nextSixes,
                phase = TurnPhase.WAITING_FOR_MOVE,
                movableTokenIds = movable,
                lastEvent = StatusEvent.NONE,
            )
        }
    }

    fun applyTokenMove(state: LudoGameState, tokenId: Int): MoveOutcome {
        val roll = state.diceValue
        val currentIdx = state.currentTurnIndex
        val current = state.players[currentIdx]
        val token = current.tokens.firstOrNull { it.id == tokenId }
            ?: return MoveOutcome(state, emptyList(), false, false, emptyList())

        if (!canTokenMove(token, roll)) {
            return MoveOutcome(state, emptyList(), false, false, emptyList())
        }

        val pathSteps = if (token.isInYard) {
            listOf(0)
        } else {
            (token.progress + 1..token.progress + roll).toList()
        }
        val targetProgress = pathSteps.last()
        val movedToken = token.copy(progress = targetProgress)
        val reachedHome = targetProgress == FINISH_PROGRESS

        val capturedTokens = mutableListOf<TokenState>()
        val targetGlobalIdx = movedToken.globalTrackIndex()
        val isSafeCell = targetGlobalIdx != null && targetGlobalIdx in LudoCoordinates.SAFE_TRACK_INDICES

        var updatedPlayers = state.players.mapIndexed { idx, player ->
            if (idx == currentIdx) {
                val newTokens = player.tokens.map { if (it.id == tokenId) movedToken else it }
                player.copy(tokens = newTokens)
            } else if (targetGlobalIdx != null && !isSafeCell) {
                val newTokens = player.tokens.map { oppToken ->
                    if (oppToken.globalTrackIndex() == targetGlobalIdx) {
                        capturedTokens.add(oppToken)
                        oppToken.copy(progress = -1)
                    } else {
                        oppToken
                    }
                }
                player.copy(tokens = newTokens)
            } else {
                player
            }
        }

        // Update finish order and ranks
        var updatedFinishOrder = state.finishOrder
        val updatedCurrent = updatedPlayers[currentIdx]
        if (updatedCurrent.allFinished && updatedCurrent.color !in updatedFinishOrder) {
            updatedFinishOrder = updatedFinishOrder + updatedCurrent.color
            val rank = updatedFinishOrder.size
            updatedPlayers = updatedPlayers.mapIndexed { idx, p ->
                if (idx == currentIdx) p.copy(finishRank = rank) else p
            }
        }

        // Check if only one player remains unfinished — assign final rank automatically
        val unfinishedIndices = updatedPlayers.indices.filter { !updatedPlayers[it].allFinished }
        val isMatchCompletelyFinished = unfinishedIndices.size <= 1
        if (isMatchCompletelyFinished && unfinishedIndices.size == 1) {
            val lastIdx = unfinishedIndices.first()
            val lastColor = updatedPlayers[lastIdx].color
            if (lastColor !in updatedFinishOrder) {
                updatedFinishOrder = updatedFinishOrder + lastColor
                val lastRank = updatedFinishOrder.size
                updatedPlayers = updatedPlayers.mapIndexed { idx, p ->
                    if (idx == lastIdx) p.copy(finishRank = lastRank) else p
                }
            }
        }

        val firstWinnerJustAppeared = state.finishOrder.isEmpty() && updatedFinishOrder.isNotEmpty()
        val shouldShowWinnerDialog = isMatchCompletelyFinished ||
            (firstWinnerJustAppeared && !state.hasContinuedAfterWinner)

        val currentFinishedAll = updatedPlayers[currentIdx].allFinished
        val rolledSix = roll == 6
        val captured = capturedTokens.isNotEmpty()
        val earnedBonusRoll = !isMatchCompletelyFinished &&
            !currentFinishedAll &&
            (rolledSix || captured || reachedHome)

        val nextTurnIdx = if (earnedBonusRoll) {
            currentIdx
        } else {
            findNextActivePlayerIndex(updatedPlayers, currentIdx)
        }

        val event = when {
            captured -> StatusEvent.CAPTURED_BONUS
            reachedHome && !currentFinishedAll -> StatusEvent.HOME_BONUS
            rolledSix && earnedBonusRoll -> StatusEvent.SIX_BONUS
            else -> StatusEvent.NONE
        }

        val nextState = state.copy(
            players = updatedPlayers,
            currentTurnIndex = if (isMatchCompletelyFinished) currentIdx else nextTurnIdx,
            phase = if (isMatchCompletelyFinished) TurnPhase.FINISHED else TurnPhase.WAITING_FOR_ROLL,
            consecutiveSixes = if (earnedBonusRoll && rolledSix) state.consecutiveSixes else 0,
            movableTokenIds = emptySet(),
            finishOrder = updatedFinishOrder,
            lastEvent = event,
            showWinnerDialog = shouldShowWinnerDialog,
        )

        return MoveOutcome(
            newState = nextState,
            capturedTokens = capturedTokens,
            reachedHome = reachedHome,
            earnedBonusRoll = earnedBonusRoll,
            pathSteps = pathSteps,
        )
    }

    fun findNextActivePlayerIndex(players: List<PlayerState>, currentIndex: Int): Int {
        if (players.isEmpty()) return 0
        for (offset in 1..players.size) {
            val candidate = (currentIndex + offset) % players.size
            if (!players[candidate].allFinished) return candidate
        }
        return currentIndex
    }
}
