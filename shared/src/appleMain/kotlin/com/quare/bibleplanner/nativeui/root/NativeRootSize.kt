package com.quare.bibleplanner.nativeui.root

import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport

// Why: all change in one step, so no state in between draws a day or a study as a page that its place replaces at once.
internal data class NativeRootSize(
    val isWide: Boolean,
    val fitsWideDialog: Boolean,
    val isSelectionBeside: Boolean,
    val studyPaneSupport: StudyPaneSupport,
    val isStudyPaneShown: Boolean,
)
