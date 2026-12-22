package com.quare.bibleplanner.android.designsystem.pointer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates

// Why: coordinates kept from the last placement throw once their node leaves the screen, as a change of scene makes it.
fun LayoutCoordinates?.toRootOrNull(position: Offset): Offset? = this
    ?.takeIf(LayoutCoordinates::isAttached)
    ?.localToRoot(position)
