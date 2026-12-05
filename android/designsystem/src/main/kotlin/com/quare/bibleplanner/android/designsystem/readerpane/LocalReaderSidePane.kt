package com.quare.bibleplanner.android.designsystem.readerpane

import androidx.compose.runtime.staticCompositionLocalOf

// Why: the root navigation provides the one the reader and its pane share; a preview or a test gets one of its own.
val LocalReaderSidePane = staticCompositionLocalOf { ReaderSidePaneState() }
