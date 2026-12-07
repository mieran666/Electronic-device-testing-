package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PurpleObsidianColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = ObsidianBg,
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = CyberCyan,
    secondary = ElectricBlue,
    onSecondary = TextPrimary,
    secondaryContainer = GlassSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = OrchidGlow,
    onTertiary = ObsidianBg,
    tertiaryContainer = DeepCyanContainer,
    onTertiaryContainer = OrchidGlow,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceDark,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderCyan,
    outlineVariant = GlassBorderSubtle,
    error = CoralError,
    onError = TextPrimary,
    errorContainer = CoralErrorContainer,
    onErrorContainer = TextPrimary,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun DeviceIdentifierTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PurpleObsidianColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
