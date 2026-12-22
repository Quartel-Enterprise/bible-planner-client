package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

/*
 * Why: the stored drawing comes back rounded and as another object, which a canvas takes for a change from outside and
 * drops its undo steps. While the listed note is still the one this save wrote, the strokes as drawn stand for it.
 */
internal data class SavedMarginDrawing(
    val noteUpdatedAtEpochMillis: Long,
    val noteDrawing: NoteDrawing,
)
