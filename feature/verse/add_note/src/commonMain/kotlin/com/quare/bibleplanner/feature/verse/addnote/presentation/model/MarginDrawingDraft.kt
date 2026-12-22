package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote

/*
 * Why: a saved draft steps aside once the note listed is the one it was saved as, or a newer one from another device.
 * savedAt is that note's updatedAt, null while unsaved and for a note the save deleted.
 */
internal data class MarginDrawingDraft(
    val noteId: String,
    val verseNumber: Int,
    val noteDrawing: NoteDrawing,
    val isNewNote: Boolean,
    val isSaved: Boolean,
    val savedAt: Long?,
    val isTooLarge: Boolean,
) {
    fun hasLanded(listedNote: VerseNote?): Boolean = isSaved &&
        if (savedAt == null || listedNote == null) {
            savedAt == null && listedNote == null
        } else {
            listedNote.updatedAtEpochMillis >= savedAt
        }
}
