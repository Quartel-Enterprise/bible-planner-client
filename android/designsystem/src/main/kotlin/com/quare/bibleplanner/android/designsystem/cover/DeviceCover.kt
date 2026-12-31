package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Immutable

/*
 * Why: compositions is null both for a cover the device doesn't have, which may still come, and for one whose files are
 * there and are no animation. isUnreadable tells them apart, since only the second one will never draw its finale.
 */
@Immutable
class DeviceCover internal constructor(
    val compositions: CoverCompositions?,
    val isUnreadable: Boolean,
)
