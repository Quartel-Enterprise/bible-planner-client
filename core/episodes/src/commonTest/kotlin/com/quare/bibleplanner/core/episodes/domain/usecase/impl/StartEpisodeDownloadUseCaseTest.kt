package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StartEpisodeDownloadUseCaseTest {
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.ENGLISH,
    )
    private lateinit var useCase: StartEpisodeDownloadUseCase
    private lateinit var calls: MutableList<String>

    @BeforeTest
    fun setUp() {
        calls = mutableListOf()
        useCase = StartEpisodeDownloadUseCase(
            FakeEpisodeDownloadCoordinator(
                isSupported = true,
                calls = calls,
            ),
        )
    }

    @Test
    fun `GIVEN an episode WHEN starting its download THEN asks the coordinator to start it`() {
        // When
        useCase(key)

        // Then
        assertEquals(listOf("start $key"), calls)
    }
}
