package com.quare.bibleplanner.nativeui.root

import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport

// Why: all change in one step, so no state in between draws the day as a page that a dialog replaces at once.
internal data class NativeRootSize(
    val isWide: Boolean,
    val fitsWideDialog: Boolean,
    val isSelectionBeside: Boolean,
    val studyPaneSupport: StudyPaneSupport,
)
