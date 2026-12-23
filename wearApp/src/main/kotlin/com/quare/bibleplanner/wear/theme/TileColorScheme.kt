package com.quare.bibleplanner.wear.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.material3.ColorScheme as TileColorScheme

// Why: Tiles have a ColorScheme type of their own with the same roles, so the app's palette stays written once.
internal fun ColorScheme.toTileColorScheme(): TileColorScheme = TileColorScheme(
    primary = primary.toLayoutColor(),
    primaryDim = primaryDim.toLayoutColor(),
    primaryContainer = primaryContainer.toLayoutColor(),
    onPrimary = onPrimary.toLayoutColor(),
    onPrimaryContainer = onPrimaryContainer.toLayoutColor(),
    secondary = secondary.toLayoutColor(),
    secondaryDim = secondaryDim.toLayoutColor(),
    secondaryContainer = secondaryContainer.toLayoutColor(),
    onSecondary = onSecondary.toLayoutColor(),
    onSecondaryContainer = onSecondaryContainer.toLayoutColor(),
    tertiary = tertiary.toLayoutColor(),
    tertiaryDim = tertiaryDim.toLayoutColor(),
    tertiaryContainer = tertiaryContainer.toLayoutColor(),
    onTertiary = onTertiary.toLayoutColor(),
    onTertiaryContainer = onTertiaryContainer.toLayoutColor(),
    surfaceContainerLow = surfaceContainerLow.toLayoutColor(),
    surfaceContainer = surfaceContainer.toLayoutColor(),
    surfaceContainerHigh = surfaceContainerHigh.toLayoutColor(),
    onSurface = onSurface.toLayoutColor(),
    onSurfaceVariant = onSurfaceVariant.toLayoutColor(),
    outline = outline.toLayoutColor(),
    outlineVariant = outlineVariant.toLayoutColor(),
    background = background.toLayoutColor(),
    onBackground = onBackground.toLayoutColor(),
    error = error.toLayoutColor(),
    errorDim = errorDim.toLayoutColor(),
    errorContainer = errorContainer.toLayoutColor(),
    onError = onError.toLayoutColor(),
    onErrorContainer = onErrorContainer.toLayoutColor(),
)

private fun Color.toLayoutColor(): LayoutColor = toArgb().argb
