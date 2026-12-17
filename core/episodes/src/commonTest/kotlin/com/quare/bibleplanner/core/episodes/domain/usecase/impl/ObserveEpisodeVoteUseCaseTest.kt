package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeVoteRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveEpisodeVoteUseCaseTest {
    private lateinit var useCase: ObserveEpisodeVoteUseCase
    private lateinit var repository: FakeEpisodeVoteRepository

    @BeforeTest
    fun setUp() {
        repository = FakeEpisodeVoteRepository()
        repository.votes.value = mapOf(
            (BookId.GEN to 1) to EpisodeVoteModel.LIKE,
            (BookId.GEN to 2) to EpisodeVoteModel.DISLIKE,
        )
        useCase = ObserveEpisodeVoteUseCase(repository)
    }

    @Test
    fun `GIVEN votes on two episodes WHEN observing one of them THEN emits the vote of that episode`() = runTest {
        // When
        val vote = useCase(
            bookId = BookId.GEN,
            episode = 2,
        ).first()

        // Then
        assertEquals(EpisodeVoteModel.DISLIKE, vote)
    }
}
