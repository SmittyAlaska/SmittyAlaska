package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = EmeraldBaize,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = BurnishedBrass,
    onSecondary = WalnutDark,
    secondaryContainer = BrassContainer,
    onSecondaryContainer = WalnutDark,
    tertiary = OxbloodCrimson,
    onTertiary = Color.White,
    tertiaryContainer = CrimsonContainer,
    onTertiaryContainer = OxbloodCrimson,
    background = ParchmentBg,
    onBackground = InkEspresso,
    surface = ParchmentSurface,
    onSurface = InkEspresso,
    surfaceVariant = ParchmentElevated,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = ParchmentSurface,
    surfaceContainer = ParchmentElevated,
    surfaceContainerHigh = ParchmentHighest,
    surfaceContainerHighest = OutlineParchment,
    outline = OutlineParchment,
    outlineVariant = ParchmentHighest
)

private val DarkColors = darkColorScheme(
    primary = BrassLight,
    onPrimary = WalnutDark,
    primaryContainer = EmeraldBaize,
    onPrimaryContainer = IvoryText,
    secondary = EmeraldBright,
    onSecondary = IvoryText,
    secondaryContainer = FeltNightElevated,
    onSecondaryContainer = BrassLight,
    tertiary = CrimsonLight,
    onTertiary = WalnutDark,
    tertiaryContainer = OxbloodCrimson,
    onTertiaryContainer = Color.White,
    background = FeltNightBg,
    onBackground = IvoryText,
    surface = FeltNightSurface,
    onSurface = IvoryText,
    surfaceVariant = FeltNightElevated,
    onSurfaceVariant = IvoryMuted,
    surfaceContainerLowest = Color(0xFF0A120F),
    surfaceContainerLow = FeltNightSurface,
    surfaceContainer = FeltNightElevated,
    surfaceContainerHigh = FeltNightHighest,
    surfaceContainerHighest = OutlineFelt,
    outline = OutlineFelt,
    outlineVariant = FeltNightHighest
)

val PeglineShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PeglineCribbageTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PeglineTypography,
        shapes = PeglineShapes,
        content = content
    )
}
