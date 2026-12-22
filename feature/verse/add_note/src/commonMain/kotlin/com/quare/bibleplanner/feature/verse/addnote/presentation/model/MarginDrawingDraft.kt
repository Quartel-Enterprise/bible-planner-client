package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

/*
 * Why: baseVersion is the drawing the draft was drawn over; a saved draft steps aside once the note shows another
 * version, which is the draft itself coming back from the database, or a newer one from another device.
 */
internal data class MarginDrawingDraft(
    val noteId: String,
    val verseNumber: Int,
    val noteDrawing: NoteDrawing,
    val baseVersion: Long?,
    val isSaved: Boolean,
    val isTooLarge: Boolean,
)
