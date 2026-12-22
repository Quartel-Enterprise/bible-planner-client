package com.quare.bibleplanner.core.provider.room.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.quare.bibleplanner.core.provider.room.entity.UNKNOWN_DRAWING_UPDATED_AT
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteVerseEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteDrawingState
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteWithVerses
import kotlinx.coroutines.flow.Flow

private const val INSERT_IGNORED = -1L

@Dao
interface VerseNoteDao {
    @Transaction
    @Query(
        "SELECT * FROM verse_notes WHERE bibleVersionId = :bibleVersionId AND bookId = :bookId " +
            "AND chapterNumber = :chapterNumber AND isDeleted = 0 ORDER BY createdAtEpochMillis",
    )
    fun getChapterNotesFlow(
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
    ): Flow<List<VerseNoteWithVerses>>

    @Transaction
    @Query("SELECT * FROM verse_notes WHERE bibleVersionId = :bibleVersionId AND isDeleted = 0")
    fun getVersionNotesFlow(bibleVersionId: String): Flow<List<VerseNoteWithVerses>>

    @Query("SELECT COUNT(*) FROM verse_notes WHERE isDeleted = 0")
    suspend fun countActiveNotes(): Int

    @Transaction
    @Query("SELECT * FROM verse_notes WHERE id = :noteId")
    suspend fun getNoteById(noteId: String): VerseNoteWithVerses?

    @Transaction
    suspend fun upsertNote(
        note: VerseNoteEntity,
        verses: List<VerseNoteVerseEntity>,
    ) {
        upsertNote(note)
        deleteNoteVerses(note.id)
        insertNoteVerses(verses)
    }

    @Upsert
    suspend fun upsertNote(note: VerseNoteEntity)

    @Query(
        "UPDATE verse_notes SET isDeleted = 1, updatedAtEpochMillis = :updatedAt, isPendingSync = 1 " +
            "WHERE id = :noteId AND isDeleted = 0",
    )
    suspend fun markNoteDeleted(
        noteId: String,
        updatedAt: Long,
    )

    @Transaction
    @Query("SELECT * FROM verse_notes WHERE isPendingSync = 1")
    fun getPendingSyncNotesFlow(): Flow<List<VerseNoteWithVerses>>

    @Transaction
    @Query("SELECT * FROM verse_notes WHERE isPendingSync = 1")
    suspend fun getPendingSyncNotes(): List<VerseNoteWithVerses>

    @Query(
        "UPDATE verse_notes SET isPendingSync = 0 " +
            "WHERE id = :noteId AND updatedAtEpochMillis = :syncedUpdatedAt",
    )
    suspend fun markNoteSynced(
        noteId: String,
        syncedUpdatedAt: Long,
    )

    /*
     * Why: LWW on the note row; its verses are replaced only when that row changed, or a
     * rejected remote update would still overwrite the local passage.
     * The same version is taken once more while the drawing is unknown: only the account can tell.
     */
    @Transaction
    suspend fun applyRemoteNote(
        note: VerseNoteEntity,
        verses: List<VerseNoteVerseEntity>,
    ) {
        val insertedRowId = insertNoteIfAbsent(note)
        val changedRows = if (insertedRowId == INSERT_IGNORED) {
            updateRemoteNote(
                noteId = note.id,
                bibleVersionId = note.bibleVersionId,
                bookId = note.bookId,
                chapterNumber = note.chapterNumber,
                text = note.text,
                drawingUpdatedAt = note.drawingUpdatedAtEpochMillis,
                isDeleted = note.isDeleted,
                remoteUpdatedAt = note.updatedAtEpochMillis,
            )
        } else {
            1
        }
        if (changedRows > 0) {
            deleteNoteVerses(note.id)
            insertNoteVerses(verses)
        }
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteIfAbsent(note: VerseNoteEntity): Long

    @Query(
        "UPDATE verse_notes SET bibleVersionId = :bibleVersionId, bookId = :bookId, " +
            "chapterNumber = :chapterNumber, text = :text, " +
            "drawingUpdatedAtEpochMillis = :drawingUpdatedAt, isDeleted = :isDeleted, " +
            "updatedAtEpochMillis = :remoteUpdatedAt " +
            "WHERE id = :noteId AND isPendingSync = 0 AND (updatedAtEpochMillis < :remoteUpdatedAt " +
            "OR (updatedAtEpochMillis = :remoteUpdatedAt " +
            "AND drawingUpdatedAtEpochMillis = $UNKNOWN_DRAWING_UPDATED_AT))",
    )
    suspend fun updateRemoteNote(
        noteId: String,
        bibleVersionId: String,
        bookId: String,
        chapterNumber: Int,
        text: String,
        drawingUpdatedAt: Long?,
        isDeleted: Boolean,
        remoteUpdatedAt: Long,
    ): Int

    // Why: brings the unknown marker as it is, since not knowing of a drawing isn't the same as there being none.
    @Query("SELECT drawingUpdatedAtEpochMillis FROM verse_notes WHERE id = :noteId AND isDeleted = 0")
    fun getNoteDrawingUpdatedAtFlow(noteId: String): Flow<Long?>

    @Query(
        "SELECT id, NULLIF(drawingUpdatedAtEpochMillis, $UNKNOWN_DRAWING_UPDATED_AT) AS drawingUpdatedAtEpochMillis, " +
            "isDeleted, updatedAtEpochMillis FROM verse_notes",
    )
    fun getNoteDrawingStatesFlow(): Flow<List<VerseNoteDrawingState>>

    @Query(
        "SELECT id, NULLIF(drawingUpdatedAtEpochMillis, $UNKNOWN_DRAWING_UPDATED_AT) AS drawingUpdatedAtEpochMillis, " +
            "isDeleted, updatedAtEpochMillis FROM verse_notes",
    )
    suspend fun getNoteDrawingStates(): List<VerseNoteDrawingState>

    // Why: brings a deleted note too, and the unknown marker as it is: what a save is about to write over.
    @Query(
        "SELECT id, drawingUpdatedAtEpochMillis, isDeleted, updatedAtEpochMillis FROM verse_notes WHERE id = :noteId",
    )
    suspend fun getNoteDrawingState(noteId: String): VerseNoteDrawingState?

    /*
     * Why: one millisecond past the deletion is enough for the server to take it, and a note another device revived
     * after the deletion still wins.
     */
    @Query(
        "UPDATE verse_notes SET drawingUpdatedAtEpochMillis = NULL, " +
            "updatedAtEpochMillis = updatedAtEpochMillis + 1, isPendingSync = 1 " +
            "WHERE id = :noteId AND isDeleted = 1 AND updatedAtEpochMillis = :expectedUpdatedAt",
    )
    suspend fun clearDeletedNoteDrawing(
        noteId: String,
        expectedUpdatedAt: Long,
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteVerses(verses: List<VerseNoteVerseEntity>)

    @Query("DELETE FROM verse_note_verses WHERE noteId = :noteId")
    suspend fun deleteNoteVerses(noteId: String)

    @Query("DELETE FROM verse_notes")
    suspend fun deleteAllNotes()
}
