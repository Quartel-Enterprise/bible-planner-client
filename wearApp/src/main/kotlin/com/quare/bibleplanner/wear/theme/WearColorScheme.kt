package com.quare.bibleplanner.wear.theme

import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme

/*
 * Why: the phone's dark scheme on the watch's roles, always dark and on black, as Wear OS asks for. It repeats the
 * values of android/designsystem because no module outside :androidApp depends on :android:*, and Wear Material 3
 * has a ColorScheme of its own. The dim roles, which the phone has no value for, are a step darker than their color and
 * still keep 4.5:1 with the text drawn on them.
 *
 * Two differences are on purpose, both from the design of the watch. A primary container is the phone's secondary one:
 * its own bright blue would compete with the screen's single filled action. Each surface is one tone lighter than the
 * phone's, since here it sits on black instead of on a dark gray.
 */
internal val wearColorScheme: ColorScheme = ColorScheme(
    primary = Color(0xFFB8C3FF),
    primaryDim = Color(0xFFA9B5F5),
    primaryContainer = Color(0xFF39457E),
    onPrimary = Color(0xFF002388),
    onPrimaryContainer = Color(0xFFA9B5F5),
    secondary = Color(0xFFB8C3FF),
    secondaryDim = Color(0xFFA9B5F5),
    secondaryContainer = Color(0xFF39457E),
    onSecondary = Color(0xFF1F2C63),
    onSecondaryContainer = Color(0xFFA9B5F5),
    tertiary = Color(0xFFE3BADA),
    tertiaryDim = Color(0xFFC79FBF),
    tertiaryContainer = Color(0xFF5B3D57),
    onTertiary = Color(0xFF432740),
    onTertiaryContainer = Color(0xFFFFD7F6),
    surfaceContainerLow = Color(0xFF1E1F27),
    surfaceContainer = Color(0xFF282932),
    surfaceContainerHigh = Color(0xFF33343D),
    onSurface = Color(0xFFE2E1ED),
    onSurfaceVariant = Color(0xFFC4C5D7),
    outline = Color(0xFF8E90A0),
    outlineVariant = Color(0xFF444655),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE2E1ED),
    error = Color(0xFFFFB4AB),
    errorDim = Color(0xFFFF897D),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
)
