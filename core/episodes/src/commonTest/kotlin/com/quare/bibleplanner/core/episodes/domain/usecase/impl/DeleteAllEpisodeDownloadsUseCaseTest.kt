package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteAllEpisodeDownloadsUseCaseTest {
    private val english = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 1,
        language = Language.ENGLISH,
    )
    private val spanish = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 2,
        language = Language.SPANISH,
    )
    private lateinit var useCase: DeleteAllEpisodeDownloadsUseCase
    private lateinit var calls: MutableList<String>

    @Test
    fun `GIVEN two downloads under way WHEN deleting all THEN cancels both before deleting everything`() = runTest {
        // Given
        prepareScenario(
            progress = mapOf(
                english to 0.2f,
                spanish to 0.7f,
            ),
        )

        // When
        val cancelled = useCase()

        // Then
        assertEquals(
            listOf(
                english,
                spanish,
            ),
            cancelled,
        )
        assertEquals(
            listOf(
                "cancel $english",
                "cancel $spanish",
                "deleteAll",
            ),
            calls,
        )
    }

    @Test
    fun `GIVEN no download under way WHEN deleting all THEN only deletes everything`() = runTest {
        // Given
        prepareScenario(progress = emptyMap())

        // When
        val cancelled = useCase()

        // Then
        assertEquals(listOf("deleteAll"), calls)
        assertEquals(emptyList(), cancelled)
    }

    private fun prepareScenario(progress: Map<EpisodeDownloadKeyModel, Float>) {
        calls = mutableListOf()
        val coordinator = FakeEpisodeDownloadCoordinator(
            isSupported = true,
            calls = calls,
        )
        coordinator.progressByKey.value = progress
        useCase = DeleteAllEpisodeDownloadsUseCase(
            repository = FakeEpisodeDownloadRepository(
                isSupported = true,
                calls = calls,
            ),
            coordinator = coordinator,
        )
    }
}
