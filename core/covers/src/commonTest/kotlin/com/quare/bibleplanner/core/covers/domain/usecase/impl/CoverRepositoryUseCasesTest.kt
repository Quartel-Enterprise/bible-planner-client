package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.testing.FakeCoverRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CoverRepositoryUseCasesTest {
    private val repository = FakeCoverRepository()

    @Test
    fun `GIVEN the app starting WHEN refreshing the covers THEN asks once and returns`() = runTest {
        // Given
        val refreshCovers = RefreshCoversUseCase(repository)

        // When
        refreshCovers()

        // Then
        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `GIVEN a cover on the device WHEN observing it THEN gives the cover of the repository`() = runTest {
        // Given
        val animation = CoverAnimation(
            coloredJson = "colored",
            greyJson = "grey",
        )
        repository.cover.value = animation
        val observeCover = ObserveCoverUseCase(repository)

        // When
        val cover = observeCover(
            bookId = BookId.RUT,
            kind = CoverKind.BOOK,
        ).first()

        // Then
        assertEquals(animation, cover)
        assertEquals(listOf(BookId.RUT to CoverKind.BOOK), repository.observedCovers)
    }
}
