package com.quare.bibleplanner.core.model.navigation

/*
 * Why: every UI measures its own window, but whether the chapter study can sit beside the reader there, and whether the
 * person may close it, is one rule for all of them. The root (which lays the pane out) and the reader (which shows its
 * button) both answer from this, so they never disagree about a pane being there.
 */
enum class StudyPaneSupport {
    // Why: one column; the study opens over the text.
    UNAVAILABLE,

    // Why: the pane shows only while the person keeps it open.
    TOGGLEABLE,

    // Why: the hinge splits the window in two whatever the person chose, and with no margin page a half would be empty.
    ALWAYS_SHOWN,
    ;

    fun isPaneShown(isPaneOpen: Boolean): Boolean = when (this) {
        UNAVAILABLE -> false
        TOGGLEABLE -> isPaneOpen
        ALWAYS_SHOWN -> true
    }

    companion object {
        private const val MIN_WINDOW_WIDTH = 840f

        // Why: a phone on its side is this wide, but too short to share between a chapter and its study.
        private const val MIN_WINDOW_HEIGHT = 480f

        // Why: the sizes are in dp or points, which are the same measure.
        fun getForWindow(
            width: Float,
            height: Float,
            isSplitByVerticalHinge: Boolean,
            // Why: a UI that draws the notes' margin fills the half the study leaves, so there the study can close.
            hasMarginPage: Boolean = false,
        ): StudyPaneSupport = when {
            isSplitByVerticalHinge -> if (hasMarginPage) TOGGLEABLE else ALWAYS_SHOWN
            width >= MIN_WINDOW_WIDTH && height >= MIN_WINDOW_HEIGHT -> TOGGLEABLE
            else -> UNAVAILABLE
        }
    }
}
