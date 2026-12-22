package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.usecase.impl.ObserveNoteDrawingUseCase
import com.quare.bibleplanner.core.verseannotations.fake.FakeNoteDrawingRepository
import com.quare.bibleplanner.core.verseannotations.fake.noteDrawing
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveNoteDrawingUseCaseTest {
    @Test
    fun `GIVEN a note with a drawing WHEN observing it THEN gives the drawing of that note`() = runTest {
        // Given
        val repository = FakeNoteDrawingRepository()
        repository.drawings.value = mapOf(
            "note-1" to mapOf(10L to noteDrawing()),
            "note-2" to mapOf(10L to noteDrawing(emptyList())),
        )
        val useCase = ObserveNoteDrawingUseCase(repository)

        // When
        val content = useCase("note-1").first()

        // Then
        assertEquals(
            expected = NoteDrawingContent(
                drawingStatus = NoteDrawingStatus.READY,
                drawing = noteDrawing(),
            ),
            actual = content,
        )
    }
}
