package com.quare.bibleplanner.core.verseannotations.data.mapper

import com.quare.bibleplanner.core.provider.room.relation.VerseNoteWithVerses
import com.quare.bibleplanner.core.verseannotations.fake.drawnNoteEntity
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseNoteDrawingMappersTest {
    private val entityMapper = VerseNoteEntityMapper()
    private val syncMapper = VerseNoteSyncMapper(SyncTimestampMapper())

    @Test
    fun `GIVEN rows with and without a drawing WHEN mapping to the domain and back THEN keep its timestamp`() {
        // Given
        val relations = createRelations()

        // When
        val notes = relations.map(entityMapper::toDomain)
        val entities = notes.map { note ->
            entityMapper.toEntity(
                note = note,
                isPendingSync = false,
            )
        }

        // Then
        assertEquals(
            expected = listOf(DRAWING_UPDATED_AT, null),
            actual = notes.map { it.drawingUpdatedAtEpochMillis },
        )
        assertEquals(
            expected = relations.map { it.note },
            actual = entities,
        )
    }

    @Test
    fun `GIVEN rows with and without a drawing WHEN mapping to the account and back THEN keep its timestamp`() {
        // Given
        val relations = createRelations()

        // When
        val dtos = relations.map { relation ->
            syncMapper.toDto(
                userId = "user-1",
                relation = relation,
            )
        }
        val entities = dtos.map(syncMapper::toEntity)

        // Then
        assertEquals(
            expected = listOf("2025-12-22T00:00:00.123Z", null),
            actual = dtos.map { it.drawingUpdatedAt },
        )
        assertEquals(
            expected = listOf(DRAWING_UPDATED_AT, null),
            actual = entities.map { it.drawingUpdatedAtEpochMillis },
        )
    }

    private fun createRelations(): List<VerseNoteWithVerses> =
        listOf(DRAWING_UPDATED_AT, null).map { drawingUpdatedAt ->
            VerseNoteWithVerses(
                note = drawnNoteEntity(
                    id = "note-1",
                    drawingUpdatedAt = drawingUpdatedAt,
                    updatedAt = DRAWING_UPDATED_AT + 5,
                ),
                verses = emptyList(),
            )
        }

    private companion object {
        const val DRAWING_UPDATED_AT = 1_766_361_600_123L
    }
}
