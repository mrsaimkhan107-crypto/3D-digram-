package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Bio3DDarkColorScheme = darkColorScheme(
    primary = BioTeal,
    onPrimary = ObsidianVoid,
    primaryContainer = BioTealContainer,
    onPrimaryContainer = BioTeal,
    secondary = BioCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = IceWhite,
    tertiary = StatusAmber,
    onTertiary = ObsidianVoid,
    tertiaryContainer = StatusAmberContainer,
    onTertiaryContainer = StatusAmber,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = ObsidianBase,
    onSurface = IceWhite,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = ObsidianRail,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = ObsidianSurfaceHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = StatusDanger,
    onError = ObsidianVoid,
    errorContainer = StatusDangerContainer,
    onErrorContainer = StatusDanger,
)

private val Bio3DShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun Bio3DVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Bio3DDarkColorScheme,
        typography = Bio3DTypography,
        shapes = Bio3DShapes,
        content = content,
    )
}
