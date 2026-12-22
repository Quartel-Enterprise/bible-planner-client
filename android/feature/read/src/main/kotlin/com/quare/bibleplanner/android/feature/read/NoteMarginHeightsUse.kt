package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.compositionLocalOf

internal data class NoteMarginHeightsUse(
    val heights: NoteMarginHeights,
    val isRoomKept: Boolean,
)

internal val LocalNoteMarginHeightsUse = compositionLocalOf<NoteMarginHeightsUse?> { null }
