package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Immutable

/*
 * Why: a cover the device doesn't have may still come, and one whose files are there and are no animation will never draw
 * its finale, so a screen that plays it tells them apart.
 */
@Immutable
sealed interface DeviceCover {
    data object Missing : DeviceCover

    data object Unreadable : DeviceCover

    data class Drawable(
        val compositions: CoverCompositions,
    ) : DeviceCover
}

val DeviceCover.compositionsOrNull: CoverCompositions?
    get() = (this as? DeviceCover.Drawable)?.compositions
