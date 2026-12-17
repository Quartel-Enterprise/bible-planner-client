package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.fake.EpisodeVoteSetCall
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeVoteRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class SetEpisodeVoteUseCaseTest {
    private lateinit var useCase: SetEpisodeVoteUseCase
    private lateinit var repository: FakeEpisodeVoteRepository

    @Test
    fun `GIVEN the repository saves the vote WHEN voting THEN returns true and passes the vote on`() = runTest {
        // Given
        prepareScenario(setVoteError = null)

        // When
        val saved = useCase(
            bookId = BookId.GEN,
            episode = 2,
            vote = EpisodeVoteModel.LIKE,
            language = Language.SPANISH,
        )

        // Then
        assertTrue(saved)
        assertEquals(
            listOf(
                EpisodeVoteSetCall(
                    bookId = BookId.GEN,
                    episode = 2,
                    vote = EpisodeVoteModel.LIKE,
                    language = Language.SPANISH,
                ),
            ),
            repository.setVotes,
        )
    }

    @Test
    fun `GIVEN the repository throws WHEN voting THEN returns false`() = runTest {
        // Given
        prepareScenario(setVoteError = IllegalStateException("refused"))

        // When
        val saved = useCase(
            bookId = BookId.GEN,
            episode = 2,
            vote = EpisodeVoteModel.DISLIKE,
            language = Language.ENGLISH,
        )

        // Then
        assertFalse(saved)
    }

    @Test
    fun `GIVEN the repository saves the cleared vote WHEN clearing it THEN returns true and passes a null vote`() =
        runTest {
            // Given
            prepareScenario(setVoteError = null)

            // When
            val saved = useCase(
                bookId = BookId.EXO,
                episode = 0,
                vote = null,
                language = Language.PORTUGUESE_BRAZIL,
            )

            // Then
            assertTrue(saved)
            assertEquals(
                null,
                repository.setVotes
                    .single()
                    .vote,
            )
        }

    private fun prepareScenario(setVoteError: Throwable?) {
        repository = FakeEpisodeVoteRepository().also { fake -> fake.setVoteError = setVoteError }
        useCase = SetEpisodeVoteUseCase(repository)
    }
}
