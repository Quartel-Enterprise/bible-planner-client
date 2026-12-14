package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveEpisodeDownloadsUseCaseTest {
    private val downloaded = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.ENGLISH,
    )
    private val running = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 2,
        language = Language.ENGLISH,
    )
    private val download = EpisodeDownloadModel(
        key = downloaded,
        version = 1,
        sizeBytes = 2_000_000L,
        downloadedAtEpochMillis = 1_000L,
    )
    private lateinit var useCase: ObserveEpisodeDownloadsUseCase
    private lateinit var coordinator: FakeEpisodeDownloadCoordinator

    @Test
    fun `GIVEN a stored download and one under way WHEN observing THEN combines both with the support flag`() =
        runTest {
            // Given
            prepareScenario(isSupported = true)
            coordinator.progressByKey.value = mapOf(running to 0.3f)

            // When
            val model = useCase().first()

            // Then
            assertEquals(
                EpisodeDownloadsModel(
                    isSupported = true,
                    downloads = listOf(download),
                    progressByKey = mapOf(running to 0.3f),
                ),
                model,
            )
        }

    @Test
    fun `GIVEN a platform without downloads WHEN observing THEN tells they are not supported`() = runTest {
        // Given
        prepareScenario(isSupported = false)

        // When
        val model = useCase().first()

        // Then
        assertEquals(false, model.isSupported)
    }

    @Test
    fun `GIVEN an observer WHEN a download progresses THEN emits the new progress`() = runTest {
        // Given
        prepareScenario(isSupported = true)
        val models = mutableListOf<EpisodeDownloadsModel>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase().collect(models::add) }

        // When
        coordinator.progressByKey.value = mapOf(running to 0.6f)

        // Then
        assertEquals(
            listOf(
                emptyMap(),
                mapOf(running to 0.6f),
            ),
            models.map(EpisodeDownloadsModel::progressByKey),
        )
    }

    private fun prepareScenario(isSupported: Boolean) {
        val calls = mutableListOf<String>()
        val repository = FakeEpisodeDownloadRepository(
            isSupported = isSupported,
            calls = calls,
        )
        repository.downloads.value = listOf(download)
        coordinator = FakeEpisodeDownloadCoordinator(
            isSupported = isSupported,
            calls = calls,
        )
        useCase = ObserveEpisodeDownloadsUseCase(
            repository = repository,
            coordinator = coordinator,
        )
    }
}
