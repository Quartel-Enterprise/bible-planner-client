package com.quare.bibleplanner.core.verseannotations.data.model

internal data class NoteDrawingFile(
    val noteId: String,
    val updatedAtEpochMillis: Long,
    val status: NoteDrawingFileStatus,
)
