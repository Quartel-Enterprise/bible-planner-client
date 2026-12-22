package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.dao.VerseNoteDao
import com.quare.bibleplanner.core.provider.room.entity.UNKNOWN_DRAWING_UPDATED_AT
import com.quare.bibleplanner.core.verseannotations.data.mapper.VerseNoteEntityMapper
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.repository.NoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseNoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class VerseNoteRepositoryImpl(
    private val verseNoteDao: VerseNoteDao,
    private val verseNoteEntityMapper: VerseNoteEntityMapper,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val noteDrawingRepository: NoteDrawingRepository,
) : VerseNoteRepository {
    override fun observeChapterNotes(chapter: ChapterRef): Flow<List<VerseNote>> = verseNoteDao
        .getChapterNotesFlow(
            bibleVersionId = chapter.bibleVersionId,
            bookId = chapter.bookId.name,
            chapterNumber = chapter.chapterNumber,
        ).map { relations -> relations.map(verseNoteEntityMapper::toDomain) }

    override fun observeVersionNotes(bibleVersionId: String): Flow<List<VerseNote>> = verseNoteDao
        .getVersionNotesFlow(bibleVersionId)
        .map { relations -> relations.map(verseNoteEntityMapper::toDomain) }

    override suspend fun getNote(noteId: String): VerseNote? = verseNoteDao
        .getNoteById(noteId)
        ?.takeUnless { it.note.isDeleted }
        ?.let(verseNoteEntityMapper::toDomain)

    override suspend fun countNotes(): Int = verseNoteDao.countActiveNotes()

    override suspend fun upsert(note: VerseNote) {
        val stamped = note.copy(updatedAtEpochMillis = currentTimestampProvider.getCurrentTimestamp())
        val entity = verseNoteEntityMapper.toEntity(
            note = stamped,
            isPendingSync = true,
        )
        verseNoteDao.upsertNote(
            note = entity.copy(
                drawingUpdatedAtEpochMillis = entity.drawingUpdatedAtEpochMillis ?: findUnknownDrawing(note.id),
            ),
            verses = verseNoteEntityMapper.toVerseEntities(stamped),
        )
    }

    // Why: the note shows no drawing while nobody knows of one, and saving that as none would erase it in the account.
    private suspend fun findUnknownDrawing(noteId: String): Long? = verseNoteDao
        .getNoteById(noteId)
        ?.note
        ?.drawingUpdatedAtEpochMillis
        ?.takeIf { it == UNKNOWN_DRAWING_UPDATED_AT }

    override suspend fun delete(noteId: String) {
        verseNoteDao.markNoteDeleted(
            noteId = noteId,
            updatedAt = currentTimestampProvider.getCurrentTimestamp(),
        )
        noteDrawingRepository.deleteFiles(
            noteId = noteId,
            keptDrawingUpdatedAtEpochMillis = null,
        )
    }
}
