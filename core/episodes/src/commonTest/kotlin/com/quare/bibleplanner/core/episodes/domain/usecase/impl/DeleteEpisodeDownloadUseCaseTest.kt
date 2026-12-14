package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteEpisodeDownloadUseCaseTest {
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.PORTUGUESE_BRAZIL,
    )
    private lateinit var useCase: DeleteEpisodeDownloadUseCase
    private lateinit var calls: MutableList<String>

    @BeforeTest
    fun setUp() {
        calls = mutableListOf()
        useCase = DeleteEpisodeDownloadUseCase(
            repository = FakeEpisodeDownloadRepository(
                isSupported = true,
                calls = calls,
            ),
            coordinator = FakeEpisodeDownloadCoordinator(
                isSupported = true,
                calls = calls,
            ),
        )
    }

    @Test
    fun `GIVEN a download WHEN deleting it THEN cancels it before deleting its files`() = runTest {
        // When
        useCase(key)

        // Then
        assertEquals(
            listOf(
                "cancel $key",
                "delete $key",
            ),
            calls,
        )
    }
}
