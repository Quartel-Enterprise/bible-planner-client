package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Composable

// Why: the person's switch and the system's request for less motion, one rule for every screen with covers.
@Composable
fun rememberAreCoversMoving(areCoverAnimationsEnabled: Boolean): Boolean =
    areCoverAnimationsEnabled && !rememberIsReducedMotion()
