package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenHighest = androidx.compose.ui.graphics.Color(0xFF22332B)

private val ProfesseurDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = ObsidianVoid,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldSoft,
    secondary = EmeraldBright,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = TextPrimary,
    tertiary = GoldAccent,
    onTertiary = ObsidianVoid,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = GoldAccent,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ColorTokenHighest,
    outline = ObsidianBorderStrong,
    outlineVariant = ObsidianBorder,
    error = ErrorRose,
    onError = ObsidianVoid,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerLight
)

val ProfesseurShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ProfesseurAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ProfesseurDarkColorScheme,
        typography = ProfesseurTypography,
        shapes = ProfesseurShapes,
        content = content
    )
}
