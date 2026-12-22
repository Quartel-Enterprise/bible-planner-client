package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.provider.room.dao.VerseNoteDao
import com.quare.bibleplanner.core.verseannotations.data.datasource.NoteDrawingFileStore
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteDrawingCodec
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFile
import com.quare.bibleplanner.core.verseannotations.data.model.NoteDrawingFileStatus
import com.quare.bibleplanner.core.verseannotations.data.sync.NoteDrawingSyncRequests
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

internal class NoteDrawingRepositoryImpl(
    private val verseNoteDao: VerseNoteDao,
    private val fileStore: NoteDrawingFileStore,
    private val codec: NoteDrawingCodec,
    private val requests: NoteDrawingSyncRequests,
    private val dispatcher: CoroutineDispatcher,
) : NoteDrawingRepository {
    private val drawingStatuses = listOf(
        NoteDrawingFileStatus.PENDING_UPLOAD,
        NoteDrawingFileStatus.STORED,
    )

    // Why: the strokes are read only when this drawing changed or arrived, not on every file of another note.
    override fun observeDrawing(noteId: String): Flow<NoteDrawingContent> = combine(
        verseNoteDao.getNoteDrawingUpdatedAtFlow(noteId),
        fileStore.revision,
    ) { drawingUpdatedAt, _ ->
        drawingUpdatedAt to (
            drawingUpdatedAt != null && fileStore.fetchFiles().any { file ->
                file.isDrawingOf(noteId) && file.updatedAtEpochMillis == drawingUpdatedAt
            }
        )
    }.distinctUntilChanged()
        .map { (drawingUpdatedAt, _) ->
            if (drawingUpdatedAt == null) {
                createEmptyContent(NoteDrawingStatus.NONE)
            } else {
                readOrNull(
                    noteId = noteId,
                    drawingUpdatedAtEpochMillis = drawingUpdatedAt,
                )?.let(codec::decode) ?: createEmptyContent(NoteDrawingStatus.NOT_DOWNLOADED)
            }
        }.onStart { requests.addNote(noteId) }
        .flowOn(dispatcher)

    override suspend fun save(
        noteId: String,
        drawing: NoteDrawing,
        drawingUpdatedAtEpochMillis: Long,
    ): Boolean {
        val text = codec.encode(
            drawing = drawing,
            updatedAtEpochMillis = drawingUpdatedAtEpochMillis,
        )
        // Why: the format is ASCII, so its length is its size in bytes.
        if (text.length > MAX_SIZE_BYTES) return false
        fileStore.write(
            file = NoteDrawingFile(
                noteId = noteId,
                updatedAtEpochMillis = drawingUpdatedAtEpochMillis,
                status = NoteDrawingFileStatus.PENDING_UPLOAD,
            ),
            text = text,
        )
        return true
    }

    override suspend fun clear(
        noteId: String,
        clearedAtEpochMillis: Long,
    ) {
        fileStore.write(
            file = NoteDrawingFile(
                noteId = noteId,
                updatedAtEpochMillis = clearedAtEpochMillis,
                status = NoteDrawingFileStatus.PENDING_REMOVAL,
            ),
            text = "",
        )
        deleteFiles(
            noteId = noteId,
            keptDrawingUpdatedAtEpochMillis = null,
        )
        requests.requestRemoval()
    }

    override suspend fun deleteFiles(
        noteId: String,
        keptDrawingUpdatedAtEpochMillis: Long?,
    ) {
        fileStore
            .fetchFiles()
            .filter { file ->
                file.isDrawingOf(noteId) && file.updatedAtEpochMillis != keptDrawingUpdatedAtEpochMillis
            }.forEach { fileStore.delete(it) }
    }

    private suspend fun readOrNull(
        noteId: String,
        drawingUpdatedAtEpochMillis: Long,
    ): String? = drawingStatuses.firstNotNullOfOrNull { status ->
        fileStore.readOrNull(
            NoteDrawingFile(
                noteId = noteId,
                updatedAtEpochMillis = drawingUpdatedAtEpochMillis,
                status = status,
            ),
        )
    }

    private fun NoteDrawingFile.isDrawingOf(noteId: String): Boolean =
        this.noteId == noteId && status != NoteDrawingFileStatus.PENDING_REMOVAL

    private fun createEmptyContent(status: NoteDrawingStatus): NoteDrawingContent = NoteDrawingContent(
        drawingStatus = status,
        drawing = null,
    )

    private companion object {
        const val MAX_SIZE_BYTES = 1_048_576
    }
}
