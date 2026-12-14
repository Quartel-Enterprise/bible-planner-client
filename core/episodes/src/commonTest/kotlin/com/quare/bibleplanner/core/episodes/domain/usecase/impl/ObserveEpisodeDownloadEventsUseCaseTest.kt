package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveEpisodeDownloadEventsUseCaseTest {
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.ENGLISH,
    )
    private lateinit var useCase: ObserveEpisodeDownloadEventsUseCase
    private lateinit var coordinator: FakeEpisodeDownloadCoordinator

    @BeforeTest
    fun setUp() {
        coordinator = FakeEpisodeDownloadCoordinator(
            isSupported = true,
            calls = mutableListOf(),
        )
        useCase = ObserveEpisodeDownloadEventsUseCase(coordinator)
    }

    @Test
    fun `GIVEN an observer WHEN the coordinator emits an event THEN the observer gets it`() = runTest {
        // Given
        val events = mutableListOf<EpisodeDownloadEventModel>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase().collect(events::add) }

        // When
        coordinator.events.emit(
            EpisodeDownloadEventModel.Failed(
                key = key,
                isNoStorage = false,
            ),
        )

        // Then
        assertEquals(
            listOf<EpisodeDownloadEventModel>(
                EpisodeDownloadEventModel.Failed(
                    key = key,
                    isNoStorage = false,
                ),
            ),
            events,
        )
    }
}
