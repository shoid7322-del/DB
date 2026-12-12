package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GamingNeonDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepCyberBlue,
    onPrimaryContainer = IceWhite,
    secondary = ElectricBlue,
    onSecondary = IceWhite,
    secondaryContainer = CyberSurfaceElevated,
    onSecondaryContainer = NeonCyan,
    tertiary = NeonMint,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = IceWhite,
    surface = MidnightNavy,
    onSurface = IceWhite,
    surfaceVariant = CyberSlate,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = CyberSlate,
    surfaceContainerHigh = CyberSurfaceElevated,
    outline = CyberBorder,
    outlineVariant = Color(0xFF1A2844),
    error = CrimsonAlert,
    onError = IceWhite,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun One1111VpnTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = GamingNeonDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
