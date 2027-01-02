package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

// Why: null in a preview or a test that draws one screen, which then shows its failure without the two.
val LocalConnectionActions: ProvidableCompositionLocal<ConnectionActions?> = staticCompositionLocalOf { null }
