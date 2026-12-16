package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.fake.EpisodeVoteSetCall
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeVoteRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class KeepEpisodeVoteForSignInUseCaseTest {
    private lateinit var useCase: KeepEpisodeVoteForSignInUseCase
    private lateinit var repository: FakeEpisodeVoteRepository

    @BeforeTest
    fun setUp() {
        repository = FakeEpisodeVoteRepository()
        useCase = KeepEpisodeVoteForSignInUseCase(repository)
    }

    @Test
    fun `GIVEN a dislike tapped signed out WHEN keeping it THEN passes it on to the repository`() = runTest {
        // When
        useCase(
            bookId = BookId.EXO,
            episode = 4,
            vote = EpisodeVoteModel.DISLIKE,
            language = Language.SPANISH,
        )

        // Then
        assertEquals(
            listOf(
                EpisodeVoteSetCall(
                    bookId = BookId.EXO,
                    episode = 4,
                    vote = EpisodeVoteModel.DISLIKE,
                    language = Language.SPANISH,
                ),
            ),
            repository.keptVotes,
        )
        assertEquals(emptyList(), repository.setVotes)
    }
}
