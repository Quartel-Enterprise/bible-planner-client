package com.quare.bibleplanner.android.designsystem.pointer

import androidx.compose.runtime.staticCompositionLocalOf

// Why: the root navigation provides the one it reports to; a screen drawn on its own gets one that never moves.
val LocalHeldPointer = staticCompositionLocalOf { HeldPointerState() }
