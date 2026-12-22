package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable

/*
 * Why: selecting a verse moves the reader to the scene that has the panel, which may compose it anew, so the heights are
 * saved as the list's position is. Another width or the study wraps and places the verses anew, and what the margin
 * took before then says nothing.
 */
@Composable
internal fun rememberNoteMarginHeights(
    windowWidth: Int,
    isChapterStudyBeside: Boolean,
): NoteMarginHeights {
    val layoutKey = "$windowWidth $isChapterStudyBeside"
    return rememberSaveable(
        layoutKey,
        saver = createNoteMarginHeightsSaver(layoutKey),
    ) {
        NoteMarginHeights(emptyMap())
    }
}
