package com.example.ui.strings

import com.example.game.PlayerColor

object LudoText {
    const val appTitle: String = "Samir's LUDO"
    const val appSubtitle: String = "Classic wooden tabletop board game"

    const val playModeLabel: String = "Game Mode"
    const val passAndPlay: String = "Pass & Play"
    const val vsComputer: String = "vs Computer"

    const val playersLabel: String = "Players"
    fun playerCountLabel(count: Int): String = "$count Players"

    const val chooseColorLabel: String = "Your Color"
    const val startGame: String = "Play Now"
    const val rulesButton: String = "Rules"
    const val rulesTitle: String = "Rules & Settings"
    const val close: String = "Done"

    const val ruleThreeSixes: String = "Triple 6 forfeits turn"
    const val autoMoveSingle: String = "Auto-move single option"

    val rulesBody: List<String> = listOf(
        "Roll a 6 to bring a pawn out of your home yard onto the starting square.",
        "Rolling a 6 earns a bonus roll. Three consecutive 6s forfeit your turn.",
        "Star (★) squares and colored starting squares are safe zones.",
        "Capture an opponent's pawn on a non-safe square to send it home and earn a bonus roll.",
        "Bring all 4 pawns exactly into the center triangle to win the match.",
    )

    fun colorName(color: PlayerColor): String = when (color) {
        PlayerColor.RED -> "Red"
        PlayerColor.GREEN -> "Green"
        PlayerColor.YELLOW -> "Yellow"
        PlayerColor.BLUE -> "Blue"
    }

    const val botTag: String = "BOT"
    const val youTag: String = "YOU"
    const val wonTag: String = "DONE"

    fun turnToRoll(color: PlayerColor, isBot: Boolean): String {
        val name = colorName(color)
        return if (isBot) "$name (Bot) is rolling…" else "$name's turn — Tap dice"
    }

    fun turnToMove(color: PlayerColor, roll: Int, isBot: Boolean): String {
        val name = colorName(color)
        return if (isBot) "$name (Bot) moves $roll…" else "Rolled $roll — Pick a pawn"
    }

    const val rollingMessage: String = "Rolling dice…"
    const val tapDiceHint: String = "ROLL"
    const val noMovesMessage: String = "No valid move"
    const val tripleSixMessage: String = "Triple 6! Turn forfeited"
    const val capturedBonusMessage: String = "Captured! Roll again"
    const val homeBonusMessage: String = "Reached home! Roll again"
    const val sixBonusMessage: String = "Rolled 6! Roll again"

    const val confirmExitTitle: String = "Leave game?"
    const val confirmExitBody: String = "Your current match progress will be reset."
    const val confirmRestartTitle: String = "Restart match?"
    const val confirmRestartBody: String = "All pawns will return to their home yards."
    const val cancel: String = "Cancel"
    const val confirmLeave: String = "Leave"
    const val confirmRestart: String = "Restart"

    const val gameOverTitle: String = "Congratulations!"
    fun winnerSubtitle(color: PlayerColor): String = "${colorName(color)} wins the match!"

    fun rankLabel(rank: Int): String = when (rank) {
        1 -> "1st"
        2 -> "2nd"
        3 -> "3rd"
        else -> "4th"
    }

    const val playAgain: String = "Play Again"
    const val continueMatch: String = "Continue for 2nd / 3rd"
    const val backHome: String = "Home"
    const val soundLabel: String = "Sound effects"
    const val vibrateLabel: String = "Haptic feedback"
}
