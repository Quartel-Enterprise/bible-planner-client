package com.quare.bibleplanner.android.designsystem.readerpane

import androidx.compose.runtime.compositionLocalOf

// Why: a chapter study over a wide window is beside the reader only while the pane is open; closed, it is a page.
val LocalIsStudyPaneShown = compositionLocalOf { false }
