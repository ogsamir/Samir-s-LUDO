package com.example.game

data class BoardPoint(val x: Float, val y: Float)

object LudoCoordinates {
    // 52 clockwise shared track cell coordinates (col, row) on a 15x15 grid.
    // Index 0 = Red start (6,13), 13 = Green start (1,6), 26 = Yellow start (8,1), 39 = Blue start (13,8).
    val SHARED_TRACK: List<Pair<Int, Int>> = listOf(
        // Red arm going UP (col 6, rows 13..9)
        6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
        // Green arm bottom going LEFT (row 8, cols 5..0)
        5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        // Turn UP at col 0
        0 to 7,
        // Green arm top going RIGHT (row 6, cols 0..5)
        0 to 6, 1 to 6, 2 to 6, 3 to 6, 4 to 6, 5 to 6,
        // Yellow arm left going UP (col 6, rows 5..0)
        6 to 5, 6 to 4, 6 to 3, 6 to 2, 6 to 1, 6 to 0,
        // Turn RIGHT at row 0
        7 to 0,
        // Yellow arm right going DOWN (col 8, rows 0..5)
        8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5,
        // Blue arm top going RIGHT (row 6, cols 9..14)
        9 to 6, 10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
        // Turn DOWN at col 14
        14 to 7,
        // Blue arm bottom going LEFT (row 8, cols 14..9)
        14 to 8, 13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
        // Red arm right going DOWN (col 8, rows 9..14)
        8 to 9, 8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
        // Turn LEFT at row 14 (Red home entry at 7,14, then 6,14)
        7 to 14, 6 to 14,
    )

    // Standard 8 safe squares (4 start cells + 4 star cells)
    val SAFE_TRACK_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val STAR_ONLY_INDICES: Set<Int> = setOf(8, 21, 34, 47)

    fun homeLaneCells(color: PlayerColor): List<Pair<Int, Int>> = when (color) {
        PlayerColor.RED -> listOf(7 to 13, 7 to 12, 7 to 11, 7 to 10, 7 to 9)
        PlayerColor.GREEN -> listOf(1 to 7, 2 to 7, 3 to 7, 4 to 7, 5 to 7)
        PlayerColor.YELLOW -> listOf(7 to 1, 7 to 2, 7 to 3, 7 to 4, 7 to 5)
        PlayerColor.BLUE -> listOf(13 to 7, 12 to 7, 11 to 7, 10 to 7, 9 to 7)
    }

    // Center finish position within the 3x3 home triangle (0..15 grid units)
    fun finishPoint(color: PlayerColor, tokenId: Int): BoardPoint {
        val spread = when (tokenId) {
            0 -> -0.24f to -0.14f
            1 -> 0.24f to -0.14f
            2 -> -0.24f to 0.14f
            else -> 0.24f to 0.14f
        }
        return when (color) {
            PlayerColor.RED -> BoardPoint(7.5f + spread.first, 8.38f + spread.second * 0.65f)
            PlayerColor.GREEN -> BoardPoint(6.62f + spread.first * 0.65f, 7.5f + spread.second)
            PlayerColor.YELLOW -> BoardPoint(7.5f + spread.first, 6.62f + spread.second * 0.65f)
            PlayerColor.BLUE -> BoardPoint(8.38f + spread.first * 0.65f, 7.5f + spread.second)
        }
    }

    // 4 well positions inside each 6x6 home yard (offset from yard origin)
    private val YARD_OFFSETS: List<Pair<Float, Float>> = listOf(
        1.9f to 1.9f,
        4.1f to 1.9f,
        1.9f to 4.1f,
        4.1f to 4.1f,
    )

    fun yardPoint(color: PlayerColor, tokenId: Int): BoardPoint {
        val offset = YARD_OFFSETS[tokenId.coerceIn(0, 3)]
        return BoardPoint(
            x = color.yardOriginCol + offset.first,
            y = color.yardOriginRow + offset.second,
        )
    }

    // Returns the center board coordinate (in 0..15 grid units) for any token progress
    fun tokenPoint(color: PlayerColor, progress: Int, tokenId: Int): BoardPoint = when {
        progress < 0 -> yardPoint(color, tokenId)
        progress in 0..50 -> {
            val (col, row) = SHARED_TRACK[(color.startIndex + progress) % 52]
            BoardPoint(col + 0.5f, row + 0.5f)
        }
        progress in 51..55 -> {
            val (col, row) = homeLaneCells(color)[progress - 51]
            BoardPoint(col + 0.5f, row + 0.5f)
        }
        else -> finishPoint(color, tokenId)
    }
}
