package com.quare.bibleplanner.core.provider.room.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.quare.bibleplanner.core.provider.room.entity.UNKNOWN_DRAWING_UPDATED_AT
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteVerseEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseNoteWithVerses
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class Migration25To26Test {
    private val synced = note(
        id = "synced",
        isDeleted = false,
        isPendingSync = false,
    )
    private val pendingDeletion = note(
        id = "pending-deletion",
        isDeleted = true,
        isPendingSync = true,
    )
    private val stored = listOf(synced, pendingDeletion)

    private lateinit var migration: MigrationTestDatabase
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setUp() {
        migration = MigrationTestDatabase(
            version = 25,
            insertRows = { connection -> stored.forEach { connection.insertVersion25Note(it) } },
        )
        database = migration.database
    }

    @AfterTest
    fun tearDown() {
        migration.close()
    }

    @Test
    fun `GIVEN notes of version 25 WHEN migrating THEN keeps each one and doesnt know its drawing`() = runTest {
        // When
        val notes = stored.map { database.verseNoteDao().getNoteById(it.note.id) }

        // Then
        assertEquals(
            expected = stored,
            actual = notes,
        )
    }

    @Test
    fun `GIVEN notes of version 25 WHEN adding a drawing to one THEN keeps its timestamp`() = runTest {
        // Given
        val drawn = synced.note.copy(drawingUpdatedAtEpochMillis = 50L)

        // When
        database.verseNoteDao().upsertNote(drawn)

        // Then
        assertEquals(
            expected = synced.copy(note = drawn),
            actual = database.verseNoteDao().getNoteById(drawn.id),
        )
    }

    private fun note(
        id: String,
        isDeleted: Boolean,
        isPendingSync: Boolean,
    ): VerseNoteWithVerses = VerseNoteWithVerses(
        note = VerseNoteEntity(
            id = id,
            bibleVersionId = "ACF",
            bookId = "GEN",
            chapterNumber = 1,
            text = "A note",
            drawingUpdatedAtEpochMillis = UNKNOWN_DRAWING_UPDATED_AT,
            isDeleted = isDeleted,
            createdAtEpochMillis = 10L,
            updatedAtEpochMillis = 20L,
            isPendingSync = isPendingSync,
        ),
        verses = listOf(
            VerseNoteVerseEntity(
                noteId = id,
                verseNumber = 3,
                position = 0,
            ),
        ),
    )

    private fun SQLiteConnection.insertVersion25Note(relation: VerseNoteWithVerses) {
        val note = relation.note
        val deletedFlag = if (note.isDeleted) 1 else 0
        val pendingFlag = if (note.isPendingSync) 1 else 0
        execSQL(
            "INSERT INTO verse_notes (id, bibleVersionId, bookId, chapterNumber, text, isDeleted, " +
                "createdAtEpochMillis, updatedAtEpochMillis, isPendingSync) VALUES ('${note.id}', " +
                "'${note.bibleVersionId}', '${note.bookId}', ${note.chapterNumber}, '${note.text}', $deletedFlag, " +
                "${note.createdAtEpochMillis}, ${note.updatedAtEpochMillis}, $pendingFlag)",
        )
        relation.verses.forEach { verse ->
            execSQL(
                "INSERT INTO verse_note_verses (noteId, verseNumber, position) VALUES " +
                    "('${verse.noteId}', ${verse.verseNumber}, ${verse.position})",
            )
        }
    }
}
