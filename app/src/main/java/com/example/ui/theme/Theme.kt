package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ClassicCrimson,
    onPrimary = Color.White,
    primaryContainer = ClassicCrimsonContainer,
    onPrimaryContainer = ClassicOnCrimsonContainer,
    secondary = SlateBlue,
    onSecondary = Color.White,
    secondaryContainer = SlateBlueContainer,
    onSecondaryContainer = Color(0xFF0E2240),
    tertiary = PolishedBrass,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = Color(0xFF3F2B00),
    background = TabletopLightBg,
    onBackground = EspressoInk,
    surface = TabletopLightCard,
    onSurface = EspressoInk,
    surfaceVariant = TabletopLightWarm,
    onSurfaceVariant = EspressoMuted,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = TabletopLightCard,
    surfaceContainer = TabletopLightWarm,
    surfaceContainerHigh = TabletopLightElevated,
    outline = TabletopLightOutline,
    outlineVariant = Color(0xFFD7C7AF),
)

private val DarkColorScheme = darkColorScheme(
    primary = PolishedBrassBright,
    onPrimary = Color(0xFF2B1A05),
    primaryContainer = Color(0xFF563C12),
    onPrimaryContainer = Color(0xFFFFEAB5),
    secondary = Color(0xFF8AB4F8),
    onSecondary = Color(0xFF0E2240),
    secondaryContainer = Color(0xFF1A355C),
    onSecondaryContainer = Color(0xFFD6E4FF),
    tertiary = ClassicCrimsonBright,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF591414),
    onTertiaryContainer = Color(0xFFFFDADA),
    background = WalnutBg,
    onBackground = CreamText,
    surface = WalnutCard,
    onSurface = CreamText,
    surfaceVariant = WalnutSurfaceHigh,
    onSurfaceVariant = CreamMuted,
    surfaceContainerLowest = Color(0xFF120B07),
    surfaceContainerLow = WalnutCard,
    surfaceContainer = WalnutSurfaceHigh,
    surfaceContainerHigh = Color(0xFF473123),
    outline = WalnutOutline,
    outlineVariant = Color(0xFF473123),
)

val LudoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SamirLudoTheme(
    darkTheme: Boolean = true, // Rich dark walnut tabletop look for maximum realism & brass contrast
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LudoTypography,
        shapes = LudoShapes,
        content = content,
    )
}
