package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.provider.room.dao.VerseNoteDao
import com.quare.bibleplanner.core.provider.room.entity.UNKNOWN_DRAWING_UPDATED_AT
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteVerseEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteDrawingState
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteWithVerses
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal class FakeVerseNoteDao(
    initialNotes: List<VerseNoteEntity> = emptyList(),
    initialVerses: List<VerseNoteVerseEntity> = emptyList(),
) : VerseNoteDao {
    val notes = MutableStateFlow(initialNotes)
    val verses = MutableStateFlow(initialVerses)

    override fun getChapterNotesFlow(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
    ): Flow<List<VerseNoteWithVerses>> = combine(notes, verses) { currentNotes, currentVerses ->
        currentNotes
            .filter { it.bibleVersionId == bibleVersionId && it.bookId == bookId && it.chapterNumber == chapterNumber }
            .filterNot { it.isDeleted }
            .sortedBy { it.createdAtEpochMillis }
            .map { note -> note.withVerses(currentVerses) }
    }

    override fun getVersionNotesFlow(bibleVersionId: String): Flow<List<VerseNoteWithVerses>> =
        combine(notes, verses) { currentNotes, currentVerses ->
            currentNotes
                .filter { it.bibleVersionId == bibleVersionId && !it.isDeleted }
                .map { note -> note.withVerses(currentVerses) }
        }

    override suspend fun countActiveNotes(): Int = notes.value.count { !it.isDeleted }

    override suspend fun getNoteById(noteId: String): VerseNoteWithVerses? =
        notes.value.find { it.id == noteId }?.withVerses(verses.value)

    override suspend fun upsertNote(note: VerseNoteEntity) {
        notes.value = notes.value.filterNot { it.id == note.id } + note
    }

    override suspend fun markNoteDeleted(
        noteId: String,
        updatedAt: Long,
    ) {
        notes.value = notes.value.map { note ->
            if (note.id == noteId && !note.isDeleted) {
                note.copy(
                    isDeleted = true,
                    updatedAtEpochMillis = updatedAt,
                    isPendingSync = true,
                )
            } else {
                note
            }
        }
    }

    override fun getPendingSyncNotesFlow(): Flow<List<VerseNoteWithVerses>> =
        combine(notes, verses) { currentNotes, currentVerses ->
            currentNotes.filter { it.isPendingSync }.map { note -> note.withVerses(currentVerses) }
        }

    override suspend fun getPendingSyncNotes(): List<VerseNoteWithVerses> =
        notes.value.filter { it.isPendingSync }.map { note -> note.withVerses(verses.value) }

    override suspend fun markNoteSynced(
        noteId: String,
        syncedUpdatedAt: Long,
    ) {
        notes.value = notes.value.map { note ->
            if (note.id == noteId &&
                note.updatedAtEpochMillis == syncedUpdatedAt
            ) {
                note.copy(isPendingSync = false)
            } else {
                note
            }
        }
    }

    override suspend fun insertNoteIfAbsent(note: VerseNoteEntity): Long {
        if (notes.value.any { it.id == note.id }) return INSERT_IGNORED
        notes.value = notes.value + note
        return notes.value.size.toLong()
    }

    override suspend fun updateRemoteNote(
        noteId: String,
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        text: String,
        drawingUpdatedAt: Long?,
        isDeleted: Boolean,
        remoteUpdatedAt: Long,
    ): Int {
        var changedRows = 0
        notes.value = notes.value.map { note ->
            if (note.id == noteId && !note.isPendingSync && note.isBehind(remoteUpdatedAt)) {
                changedRows++
                note.copy(
                    bibleVersionId = bibleVersionId,
                    bookId = bookId,
                    chapterNumber = chapterNumber,
                    text = text,
                    drawingUpdatedAtEpochMillis = drawingUpdatedAt,
                    isDeleted = isDeleted,
                    updatedAtEpochMillis = remoteUpdatedAt,
                )
            } else {
                note
            }
        }
        return changedRows
    }

    override fun getNoteDrawingUpdatedAtFlow(noteId: String): Flow<Long?> = notes.map { currentNotes ->
        currentNotes.find { it.id == noteId && !it.isDeleted }?.drawingUpdatedAtEpochMillis
    }

    override fun getNoteDrawingStatesFlow(): Flow<List<VerseNoteDrawingState>> = notes.map(::toDrawingStates)

    override suspend fun getNoteDrawingStates(): List<VerseNoteDrawingState> = toDrawingStates(notes.value)

    override suspend fun getNoteDrawingState(noteId: String): VerseNoteDrawingState? =
        notes.value.find { it.id == noteId }?.let { note ->
            VerseNoteDrawingState(
                id = note.id,
                drawingUpdatedAtEpochMillis = note.drawingUpdatedAtEpochMillis,
                isDeleted = note.isDeleted,
                updatedAtEpochMillis = note.updatedAtEpochMillis,
            )
        }

    override suspend fun clearDeletedNoteDrawing(
        noteId: String,
        expectedUpdatedAt: Long,
    ) {
        notes.value = notes.value.map { note ->
            if (note.id == noteId && note.isDeleted && note.updatedAtEpochMillis == expectedUpdatedAt) {
                note.copy(
                    drawingUpdatedAtEpochMillis = null,
                    updatedAtEpochMillis = expectedUpdatedAt + 1,
                    isPendingSync = true,
                )
            } else {
                note
            }
        }
    }

    override suspend fun insertNoteVerses(verses: List<VerseNoteVerseEntity>) {
        this.verses.value = this.verses.value.filterNot { current ->
            verses.any { it.noteId == current.noteId && it.verseNumber == current.verseNumber }
        } + verses
    }

    override suspend fun deleteNoteVerses(noteId: String) {
        verses.value = verses.value.filterNot { it.noteId == noteId }
    }

    override suspend fun deleteAllNotes() {
        notes.value = emptyList()
        verses.value = emptyList()
    }

    private fun VerseNoteEntity.isBehind(remoteUpdatedAt: Long): Boolean = updatedAtEpochMillis < remoteUpdatedAt ||
        (updatedAtEpochMillis == remoteUpdatedAt && drawingUpdatedAtEpochMillis == UNKNOWN_DRAWING_UPDATED_AT)

    private fun VerseNoteEntity.toKnownDrawing(): Long? =
        drawingUpdatedAtEpochMillis.takeUnless { it == UNKNOWN_DRAWING_UPDATED_AT }

    private fun toDrawingStates(currentNotes: List<VerseNoteEntity>): List<VerseNoteDrawingState> =
        currentNotes.map { note ->
            VerseNoteDrawingState(
                id = note.id,
                drawingUpdatedAtEpochMillis = note.toKnownDrawing(),
                isDeleted = note.isDeleted,
                updatedAtEpochMillis = note.updatedAtEpochMillis,
            )
        }

    private fun VerseNoteEntity.withVerses(allVerses: List<VerseNoteVerseEntity>): VerseNoteWithVerses =
        VerseNoteWithVerses(
            note = this,
            verses = allVerses.filter { it.noteId == id },
        )

    private companion object {
        const val INSERT_IGNORED = -1L
    }
}
