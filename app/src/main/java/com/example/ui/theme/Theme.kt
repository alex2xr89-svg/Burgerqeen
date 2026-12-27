package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val QueenKioskoLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonPrimaryContainer,
    onPrimaryContainer = OnCrimsonPrimaryContainer,
    secondary = MustardSecondary,
    onSecondary = EspressoInk,
    secondaryContainer = MustardContainer,
    onSecondaryContainer = OnMustardContainer,
    tertiary = FreshGreen,
    onTertiary = Color.White,
    tertiaryContainer = FreshGreenContainer,
    onTertiaryContainer = OnFreshGreenContainer,
    background = CreamBackground,
    onBackground = EspressoInk,
    surface = CreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = EspressoMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamSurface,
    surfaceContainer = CreamSurfaceVariant,
    surfaceContainerHigh = CreamContainerHigh,
    outline = WarmOutline,
    outlineVariant = WarmOutlineSubtle,
    error = CrimsonPrimaryDark,
    onError = Color.White,
)

private val QueenKioskoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun QueenKioskoTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = QueenKioskoLightColorScheme,
        typography = QueenKioskoTypography,
        shapes = QueenKioskoShapes,
        content = content,
    )
}
