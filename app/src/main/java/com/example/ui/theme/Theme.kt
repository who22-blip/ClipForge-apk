package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ClipForgeDarkScheme = darkColorScheme(
    primary = CrimsonSpark,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainerDark,
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = CyanPulse,
    onSecondary = Color(0xFF00211B),
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = Color(0xFF9DF8E8),
    tertiary = CreatorGold,
    onTertiary = Color(0xFF281B00),
    tertiaryContainer = CreatorGoldContainer,
    onTertiaryContainer = Color(0xFFFFE08D),
    background = StudioObsidian,
    onBackground = StudioTextPrimary,
    surface = StudioCarbon,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioGraphite,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLow = StudioCarbon,
    surfaceContainer = StudioGraphite,
    surfaceContainerHigh = StudioElevated,
    outline = StudioBorder,
    outlineVariant = Color(0xFF22283A),
    error = StudioError,
    onError = Color(0xFF330005),
    errorContainer = StudioErrorContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val ClipForgeLightScheme = lightColorScheme(
    primary = CrimsonLight,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainerLight,
    onPrimaryContainer = Color(0xFF3E0014),
    secondary = CyanLight,
    onSecondary = Color.White,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = Color(0xFF00201A),
    tertiary = Color(0xFFB27B00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFECB3),
    onTertiaryContainer = Color(0xFF2B1C00),
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE1E5F0),
    outline = LightBorder,
    outlineVariant = Color(0xFFE4E8F2),
    error = Color(0xFFD32F2F),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val ClipForgeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClipForgeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ClipForgeDarkScheme else ClipForgeLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ClipForgeTypography,
        shapes = ClipForgeShapes,
        content = content
    )
}
