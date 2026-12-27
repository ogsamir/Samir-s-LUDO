package com.example.ui.components

import com.example.game.PlayerColor
import com.example.ui.theme.LudoBluePalette
import com.example.ui.theme.LudoGreenPalette
import com.example.ui.theme.LudoRedPalette
import com.example.ui.theme.LudoYellowPalette
import com.example.ui.theme.PlayerPalette

fun PlayerColor.palette(): PlayerPalette = when (this) {
    PlayerColor.RED -> LudoRedPalette
    PlayerColor.GREEN -> LudoGreenPalette
    PlayerColor.YELLOW -> LudoYellowPalette
    PlayerColor.BLUE -> LudoBluePalette
}
