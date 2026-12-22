package com.quare.bibleplanner.core.verseannotations.domain.repository

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import kotlinx.coroutines.flow.Flow

interface NoteDrawingRepository {
    fun observeDrawing(noteId: String): Flow<NoteDrawingContent>

    // Why: false when the drawing is over the size the account's storage takes, and nothing is written then.
    suspend fun save(
        noteId: String,
        drawing: NoteDrawing,
        drawingUpdatedAtEpochMillis: Long,
    ): Boolean

    suspend fun clear(
        noteId: String,
        clearedAtEpochMillis: Long,
    )

    // Why: drops this device's copies only; the account's object goes when the deleted note's row is synced.
    suspend fun deleteFiles(
        noteId: String,
        keptDrawingUpdatedAtEpochMillis: Long?,
    )
}
