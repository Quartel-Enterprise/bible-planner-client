package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// Why: drawings holds each note's versions by their timestamp, like the files the real one keeps.
internal class FakeNoteDrawingRepository(
    private val isTooLarge: Boolean = false,
    private val emptyStatus: NoteDrawingStatus = NoteDrawingStatus.NONE,
) : NoteDrawingRepository {
    val drawings = MutableStateFlow(emptyMap<String, Map<Long, NoteDrawing>>())
    var clearedNoteIds: List<String> = emptyList()
        private set

    override fun observeDrawing(noteId: String): Flow<NoteDrawingContent> = drawings.map { current ->
        val drawing = current[noteId]?.entries?.maxByOrNull { it.key }?.value
        NoteDrawingContent(
            drawingStatus = if (drawing == null) emptyStatus else NoteDrawingStatus.READY,
            drawing = drawing,
        )
    }

    override suspend fun save(
        noteId: String,
        drawing: NoteDrawing,
        drawingUpdatedAtEpochMillis: Long,
    ): Boolean {
        if (isTooLarge) return false
        val versions = drawings.value[noteId].orEmpty() + (drawingUpdatedAtEpochMillis to drawing)
        drawings.value = drawings.value + (noteId to versions)
        return true
    }

    override suspend fun clear(
        noteId: String,
        clearedAtEpochMillis: Long,
    ) {
        clearedNoteIds = clearedNoteIds + noteId
        drawings.value = drawings.value - noteId
    }

    override suspend fun deleteFiles(
        noteId: String,
        keptDrawingUpdatedAtEpochMillis: Long?,
    ) {
        val keptVersions = drawings.value[noteId].orEmpty().filterKeys { it == keptDrawingUpdatedAtEpochMillis }
        drawings.value = drawings.value + (noteId to keptVersions)
    }
}
