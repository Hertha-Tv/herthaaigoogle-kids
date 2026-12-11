package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HomeTvDarkColorScheme = darkColorScheme(
    primary = HerthaElectricBlue,
    onPrimary = HerthaWhite,
    primaryContainer = HerthaRoyalBlue,
    onPrimaryContainer = HerthaWhite,
    secondary = HerthaFocusGlow,
    onSecondary = HerthaAbyss,
    secondaryContainer = HerthaSurfaceElevated,
    onSecondaryContainer = HerthaSkyAccent,
    tertiary = PitchEmerald,
    onTertiary = HerthaAbyss,
    background = HerthaAbyss,
    onBackground = HerthaWhite,
    surface = HerthaNavy,
    onSurface = HerthaWhite,
    surfaceVariant = HerthaSurface,
    onSurfaceVariant = HerthaTextMuted,
    outline = HerthaBorderSubtle,
    error = LiveRed,
    onError = HerthaWhite,
)

private val HomeTvShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun HomeTvTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HomeTvDarkColorScheme,
        typography = Typography,
        shapes = HomeTvShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) = HomeTvTheme(content = content)
