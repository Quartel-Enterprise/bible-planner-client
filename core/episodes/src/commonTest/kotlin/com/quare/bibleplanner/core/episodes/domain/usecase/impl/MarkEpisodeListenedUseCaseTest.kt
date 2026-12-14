package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeProgressRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MarkEpisodeListenedUseCaseTest {
    private lateinit var useCase: MarkEpisodeListenedUseCase
    private lateinit var repository: FakeEpisodeProgressRepository

    @BeforeTest
    fun setUp() {
        repository = FakeEpisodeProgressRepository()
        useCase = MarkEpisodeListenedUseCase(repository)
    }

    @Test
    fun `GIVEN an episode WHEN marking it listened THEN marks that language of it listened in the repository`() =
        runTest {
            // When
            useCase(
                bookId = BookId.GEN,
                episode = 2,
                language = Language.SPANISH,
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 2,
                        third = Language.SPANISH,
                    ),
                ),
                repository.listenedMarks,
            )
        }
}
