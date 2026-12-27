package com.example

import com.example.game.GameConfig
import com.example.game.GameMode
import com.example.game.LudoBot
import com.example.game.LudoCoordinates
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.StatusEvent
import com.example.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    @Test
    fun trackCoordinatesAreUniqueAndLength52() {
        assertEquals(52, LudoCoordinates.SHARED_TRACK.size)
        assertEquals(52, LudoCoordinates.SHARED_TRACK.toSet().size)
        assertEquals(6 to 13, LudoCoordinates.SHARED_TRACK[0])
        assertEquals(1 to 6, LudoCoordinates.SHARED_TRACK[13])
        assertEquals(8 to 1, LudoCoordinates.SHARED_TRACK[26])
        assertEquals(13 to 8, LudoCoordinates.SHARED_TRACK[39])
    }

    @Test
    fun rollingLessThanSixInYardPassesTurn() {
        val state = LudoEngine.createNewGame(GameConfig(playerCount = 2))
        val after = LudoEngine.applyDiceRoll(state, 4)
        assertEquals(TurnPhase.WAITING_FOR_ROLL, after.phase)
        assertEquals(StatusEvent.NO_MOVES, after.lastEvent)
        assertEquals(1, after.currentTurnIndex)
    }

    @Test
    fun rollingSixAllowsYardExitAndGrantsBonusTurn() {
        val state = LudoEngine.createNewGame(GameConfig(playerCount = 2))
        val afterRoll = LudoEngine.applyDiceRoll(state, 6)
        assertEquals(TurnPhase.WAITING_FOR_MOVE, afterRoll.phase)
        assertEquals(setOf(0, 1, 2, 3), afterRoll.movableTokenIds)

        val outcome = LudoEngine.applyTokenMove(afterRoll, 0)
        assertEquals(0, outcome.newState.currentPlayer.tokens[0].progress)
        assertTrue(outcome.earnedBonusRoll)
        assertEquals(0, outcome.newState.currentTurnIndex)
    }

    @Test
    fun tripleSixForfeitsTurnWhenEnabled() {
        var state = LudoEngine.createNewGame(GameConfig(playerCount = 2, tripleSixForfeits = true))
        state = LudoEngine.applyDiceRoll(state, 6)
        state = LudoEngine.applyTokenMove(state, 0).newState
        state = LudoEngine.applyDiceRoll(state, 6)
        state = LudoEngine.applyTokenMove(state, 0).newState
        state = LudoEngine.applyDiceRoll(state, 6)
        assertEquals(StatusEvent.TRIPLE_SIX, state.lastEvent)
        assertEquals(1, state.currentTurnIndex)
        assertEquals(0, state.consecutiveSixes)
    }

    @Test
    fun capturingOpponentOnUnsafeCellResetsAndGrantsBonus() {
        val base = LudoEngine.createNewGame(GameConfig(playerCount = 2))
        // Put Red token at progress 1 (global 1), Green/Yellow token at Red's global 4 (Yellow start=26 -> progress 30 => global 4)
        val players = base.players.map { p ->
            when (p.color) {
                PlayerColor.RED -> p.copy(tokens = p.tokens.map { if (it.id == 0) it.copy(progress = 1) else it })
                PlayerColor.YELLOW -> p.copy(tokens = p.tokens.map { if (it.id == 0) it.copy(progress = 30) else it })
                else -> p
            }
        }
        val state = base.copy(players = players, diceValue = 3, phase = TurnPhase.WAITING_FOR_MOVE, movableTokenIds = setOf(0))
        val outcome = LudoEngine.applyTokenMove(state, 0)
        assertEquals(1, outcome.capturedTokens.size)
        assertTrue(outcome.earnedBonusRoll)
        assertEquals(-1, outcome.newState.players[1].tokens[0].progress)
        assertEquals(StatusEvent.CAPTURED_BONUS, outcome.newState.lastEvent)
    }

    @Test
    fun safeStarSquarePreventsCapture() {
        val base = LudoEngine.createNewGame(GameConfig(playerCount = 2))
        // Global index 8 is a safe star (Red progress 8; Yellow progress 34 => (26+34)%52 = 8)
        val players = base.players.map { p ->
            when (p.color) {
                PlayerColor.RED -> p.copy(tokens = p.tokens.map { if (it.id == 0) it.copy(progress = 5) else it })
                PlayerColor.YELLOW -> p.copy(tokens = p.tokens.map { if (it.id == 0) it.copy(progress = 34) else it })
                else -> p
            }
        }
        val state = base.copy(players = players, diceValue = 3, phase = TurnPhase.WAITING_FOR_MOVE, movableTokenIds = setOf(0))
        val outcome = LudoEngine.applyTokenMove(state, 0)
        assertTrue(outcome.capturedTokens.isEmpty())
        assertEquals(34, outcome.newState.players[1].tokens[0].progress)
    }

    @Test
    fun exactFinishRequiredAndWinnerDetected() {
        val base = LudoEngine.createNewGame(GameConfig(playerCount = 2))
        val redDone3 = base.players.map { p ->
            if (p.color == PlayerColor.RED) {
                p.copy(tokens = p.tokens.map {
                    if (it.id < 3) it.copy(progress = 56) else it.copy(progress = 54)
                })
            } else p
        }
        val overshootState = base.copy(players = redDone3)
        assertFalse(LudoEngine.canTokenMove(overshootState.players[0].tokens[3], 3))
        assertTrue(LudoEngine.canTokenMove(overshootState.players[0].tokens[3], 2))

        val afterRoll = LudoEngine.applyDiceRoll(overshootState, 2)
        val outcome = LudoEngine.applyTokenMove(afterRoll, 3)
        assertTrue(outcome.reachedHome)
        assertEquals(TurnPhase.FINISHED, outcome.newState.phase)
        assertEquals(PlayerColor.RED, outcome.newState.winner)
        assertTrue(outcome.newState.showWinnerDialog)
    }

    @Test
    fun botPrefersCapturingOrFinishing() {
        val base = LudoEngine.createNewGame(GameConfig(mode = GameMode.VS_COMPUTER, playerCount = 2, humanColor = PlayerColor.RED))
        val yellowIdx = base.players.indexOfFirst { it.color == PlayerColor.YELLOW }
        val players = base.players.map { p ->
            if (p.color == PlayerColor.YELLOW) {
                p.copy(tokens = p.tokens.map {
                    when (it.id) {
                        0 -> it.copy(progress = 10)
                        1 -> it.copy(progress = 53) // 3 away from finish
                        else -> it
                    }
                })
            } else p
        }
        val state = base.copy(
            players = players,
            currentTurnIndex = yellowIdx,
            diceValue = 3,
            phase = TurnPhase.WAITING_FOR_MOVE,
            movableTokenIds = setOf(0, 1),
        )
        assertEquals(1, LudoBot.chooseBestTokenId(state))
    }
}
