package com.quare.bibleplanner.android.designsystem.readerpane

import androidx.compose.runtime.compositionLocalOf
import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport

// Why: only the root knows the window's size and posture, and the reader shows the pane's button by it.
val LocalStudyPaneSupport = compositionLocalOf { StudyPaneSupport.UNAVAILABLE }
