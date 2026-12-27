package com.example.game

object LudoBot {
    fun chooseBestTokenId(state: LudoGameState): Int? {
        val player = state.currentPlayer
        val roll = state.diceValue
        val candidates = state.movableTokenIds.ifEmpty {
            LudoEngine.getMovableTokenIds(player, roll)
        }
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates.first()

        val opponentPositions = state.players
            .filter { it.color != player.color }
            .flatMap { it.tokens }
            .mapNotNull { it.globalTrackIndex() }

        return candidates.maxByOrNull { tokenId ->
            val token = player.tokens.first { it.id == tokenId }
            scoreMove(token, roll, opponentPositions)
        }
    }

    private fun scoreMove(
        token: TokenState,
        roll: Int,
        opponentTrackIndices: List<Int>,
    ): Int {
        val nextProgress = if (token.isInYard) 0 else token.progress + roll
        val nextGlobal = if (nextProgress in 0..50) {
            (token.color.startIndex + nextProgress) % 52
        } else {
            null
        }
        val currGlobal = token.globalTrackIndex()
        var score = 0

        // Highest priority: reach center finish triangle
        if (nextProgress == LudoEngine.FINISH_PROGRESS) score += 1000

        // Second priority: capture an opponent on an unsafe cell
        if (nextGlobal != null && nextGlobal !in LudoCoordinates.SAFE_TRACK_INDICES) {
            val captureCount = opponentTrackIndices.count { it == nextGlobal }
            if (captureCount > 0) score += 700 + (captureCount * 100)
        }

        // Entering the private home lane is very safe and strong
        if (token.progress <= LudoEngine.MAX_SHARED_PROGRESS && nextProgress > LudoEngine.MAX_SHARED_PROGRESS) {
            score += 360
        }

        // Landing on a safe star protects the token
        if (nextGlobal != null && nextGlobal in LudoCoordinates.SAFE_TRACK_INDICES) {
            score += 220
        }

        // Bringing a new token out of yard on a 6 keeps options flexible
        if (token.isInYard && roll == 6) {
            score += 260
        }

        // Moving away from immediate danger (opponent within 1..6 steps behind)
        if (currGlobal != null && currGlobal !in LudoCoordinates.SAFE_TRACK_INDICES) {
            val wasThreatened = opponentTrackIndices.any { oppIdx ->
                val dist = (currGlobal - oppIdx + 52) % 52
                dist in 1..6
            }
            if (wasThreatened) score += 180
        }

        // Slightly avoid stepping right in front of an opponent unless safe
        if (nextGlobal != null && nextGlobal !in LudoCoordinates.SAFE_TRACK_INDICES) {
            val willBeThreatened = opponentTrackIndices.any { oppIdx ->
                val dist = (nextGlobal - oppIdx + 52) % 52
                dist in 1..6
            }
            if (willBeThreatened) score -= 120
        }

        // Prefer advancing tokens already further along
        score += nextProgress * 2
        return score
    }
}
