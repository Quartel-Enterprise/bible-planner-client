package com.quare.bibleplanner.android.designsystem.pointer

import androidx.compose.runtime.staticCompositionLocalOf

/*
 * Why: the root navigation provides the one it reports to. A screen drawn on its own has none: a default instance would
 * be shared by the whole process, and keep the last screen's callback with nobody to release it.
 */
val LocalHeldPointer = staticCompositionLocalOf<HeldPointerState?> { null }
