package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Realistic Walnut, Brass & Ivory Tabletop Palette
val ClassicCrimson = Color(0xFFB32424)
val ClassicCrimsonBright = Color(0xFFD93B3B)
val ClassicCrimsonContainer = Color(0xFFF9E5E5)
val ClassicOnCrimsonContainer = Color(0xFF5A0D0D)

val PolishedBrass = Color(0xFFC5932E)
val PolishedBrassBright = Color(0xFFE9C46A)
val BrassContainer = Color(0xFFF9EFD6)

val SlateBlue = Color(0xFF1E4C7A)
val SlateBlueContainer = Color(0xFFE2EDF8)

// Light Surface Palette (Warm Polished Maple & Cream Linen)
val TabletopLightBg = Color(0xFFEFE5D5)
val TabletopLightCard = Color(0xFFFAF5EC)
val TabletopLightWarm = Color(0xFFE6D8C3)
val TabletopLightElevated = Color(0xFFDACAB2)
val TabletopLightOutline = Color(0xFFC5B194)
val EspressoInk = Color(0xFF23160E)
val EspressoMuted = Color(0xFF5E4738)

// Dark Surface Palette (Rich Handcrafted Walnut Tabletop)
val WalnutBg = Color(0xFF1B110B)
val WalnutBgMid = Color(0xFF291A11)
val WalnutCard = Color(0xFF2D1E15)
val WalnutSurfaceHigh = Color(0xFF3A271B)
val WalnutOutline = Color(0xFF5C4231)
val CreamText = Color(0xFFF7EFE3)
val CreamMuted = Color(0xFFC8B5A0)

// Realistic Wooden Board Surface Colors
val BoardWoodOuter = Color(0xFF3A2112)
val BoardWoodMid = Color(0xFF5B3620)
val BoardWoodLight = Color(0xFF7B4D2F)
val BoardWoodGrain = Color(0xFF2B160B)
val BoardBrassInlay = Color(0xFFD4A847)
val BoardBrassDark = Color(0xFF8C681B)

val BoardCellIvoryTop = Color(0xFFFFFCF6)
val BoardCellIvoryBottom = Color(0xFFECE0CB)
val BoardCellSafeTop = Color(0xFFF8EEDB)
val BoardCellSafeBottom = Color(0xFFE4D1B1)
val BoardGridSeam = Color(0xFFBBA384)
val BoardGridHighlight = Color(0xFFFFFFFF)
val StarGold = Color(0xFFC08A1A)

// Realistic Ivory Die Colors
val DiceIvoryLight = Color(0xFFFFFEFA)
val DiceIvoryMid = Color(0xFFF3EBDC)
val DiceIvoryEdge = Color(0xFFD4C4A8)
val DiceDepthSide = Color(0xFFBFA98A)
val DicePipDark = Color(0xFF23160E)
val DicePipRed = Color(0xFFA91F1F)

data class PlayerPalette(
    val main: Color,
    val bright: Color,
    val deep: Color,
    val yardTint: Color,
    val trackTint: Color,
    val onMain: Color,
)

// Glossy lacquered acrylic/wood pawn palettes
val LudoRedPalette = PlayerPalette(
    main = Color(0xFFB82121),
    bright = Color(0xFFF05E5E),
    deep = Color(0xFF660B0B),
    yardTint = Color(0xFFF8E8E8),
    trackTint = Color(0xFFEEC9C9),
    onMain = Color(0xFFFFFFFF),
)

val LudoGreenPalette = PlayerPalette(
    main = Color(0xFF1F7434),
    bright = Color(0xFF54B669),
    deep = Color(0xFF0C3E18),
    yardTint = Color(0xFFE6F3E9),
    trackTint = Color(0xFFC1E0C8),
    onMain = Color(0xFFFFFFFF),
)

val LudoYellowPalette = PlayerPalette(
    main = Color(0xFFC98B0A),
    bright = Color(0xFFFAD35C),
    deep = Color(0xFF704A00),
    yardTint = Color(0xFFFBF3DD),
    trackTint = Color(0xFFF3DDA0),
    onMain = Color(0xFF291A00),
)

val LudoBluePalette = PlayerPalette(
    main = Color(0xFF165BA8),
    bright = Color(0xFF4CA0F5),
    deep = Color(0xFF092F5C),
    yardTint = Color(0xFFE6F0FA),
    trackTint = Color(0xFFBED8F2),
    onMain = Color(0xFFFFFFFF),
)
