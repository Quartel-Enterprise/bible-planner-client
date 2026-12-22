package com.quare.bibleplanner.android.feature.read

import androidx.compose.ui.geometry.Offset
import com.quare.bibleplanner.feature.read.presentation.model.PhraseHandle

internal data class PhraseHandleGrab(
    val handle: PhraseHandle,
    val distance: Float,
    val isOnDot: Boolean,
    val fingerToLine: Offset,
)
