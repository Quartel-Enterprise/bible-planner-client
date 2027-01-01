package com.quare.bibleplanner.android.feature.contactsupport

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity

private const val MAX_REGULAR_FONT_SCALE = 1.3f

// Why: past it, half of a phone's width breaks the words of a button or of a row's value.
@Composable
internal fun hasLargeFont(): Boolean = LocalDensity.current.fontScale > MAX_REGULAR_FONT_SCALE
