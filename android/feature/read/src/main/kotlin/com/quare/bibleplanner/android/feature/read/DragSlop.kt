package com.quare.bibleplanner.android.feature.read

import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.ViewConfiguration

private const val STYLUS_SLOP_RATIO = 0.5f

// Why: a stylus trembles less than a finger, and one that sets off slowly must not turn into a hold first.
internal fun ViewConfiguration.getDragSlop(type: PointerType): Float = if (type == PointerType.Stylus) {
    touchSlop * STYLUS_SLOP_RATIO
} else {
    touchSlop
}
