package com.quare.bibleplanner.core.provider.room.relation

// Why: the drawings' sync reads every note on each change, so it takes neither their text nor their verses.
data class VerseNoteDrawingState(
    val id: String,
    val drawingUpdatedAtEpochMillis: Long?,
    val isDeleted: Boolean,
    val updatedAtEpochMillis: Long,
)
