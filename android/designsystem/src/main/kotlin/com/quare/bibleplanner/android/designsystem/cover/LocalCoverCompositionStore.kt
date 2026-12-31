package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.staticCompositionLocalOf

// Why: null in a preview or a test without covers, where every screen keeps its icon.
val LocalCoverCompositionStore = staticCompositionLocalOf<CoverCompositionStore?> { null }
