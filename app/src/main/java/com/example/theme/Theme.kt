package com.example.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AreneDarkColorScheme = darkColorScheme(
    primary = ArcadeGold,
    onPrimary = DeepViolet,
    primaryContainer = RoyalViolet,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricCyan,
    onSecondary = DeepViolet,
    secondaryContainer = SurfaceViolet,
    onSecondaryContainer = ElectricCyan,
    tertiary = NeonMagenta,
    onTertiary = TextPrimary,
    background = DeepViolet,
    onBackground = TextPrimary,
    surface = SurfaceViolet,
    onSurface = TextPrimary,
    surfaceVariant = RoyalViolet,
    onSurfaceVariant = TextSecondary,
    error = DangerRed,
    onError = TextPrimary,
    outline = SubtleBorder
)

private val AreneShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun AreneRoyaleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AreneDarkColorScheme,
        typography = AreneTypography,
        shapes = AreneShapes,
        content = content
    )
}
