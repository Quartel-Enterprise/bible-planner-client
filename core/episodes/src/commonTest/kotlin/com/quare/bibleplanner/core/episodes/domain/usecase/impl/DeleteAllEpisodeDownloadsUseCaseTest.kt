package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadCoordinator
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadNotifier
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
    private lateinit var notifier: FakeEpisodeDownloadNotifier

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

    @Test
    fun `GIVEN a paused download and one under way WHEN deleting all THEN cancels both and answers the latter`() =
        runTest {
            // Given
            prepareScenario(
                progress = mapOf(english to 0.2f),
                fetchInterrupted = { listOf(spanish) },
            )

            // When
            val cancelled = useCase()

            // Then
            assertEquals(listOf(english), cancelled)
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
    fun `GIVEN a download both under way and interrupted WHEN deleting all THEN cancels it once`() = runTest {
        // Given
        prepareScenario(
            progress = mapOf(english to 0.2f),
            fetchInterrupted = { listOf(english) },
        )

        // When
        val cancelled = useCase()

        // Then
        assertEquals(listOf(english), cancelled)
        assertEquals(
            listOf(
                "cancel $english",
                "deleteAll",
            ),
            calls,
        )
    }

    @Test
    fun `GIVEN only a paused download WHEN deleting all THEN cancels it and answers none`() = runTest {
        // Given
        prepareScenario(
            progress = emptyMap(),
            fetchInterrupted = { listOf(spanish) },
        )

        // When
        val cancelled = useCase()

        // Then
        assertEquals(emptyList(), cancelled)
        assertEquals(
            listOf(
                "cancel $spanish",
                "deleteAll",
            ),
            calls,
        )
    }

    @Test
    fun `GIVEN interrupted downloads that cannot be read WHEN deleting all THEN still removes the rest`() = runTest {
        // Given
        prepareScenario(
            progress = mapOf(english to 0.2f),
            fetchInterrupted = { error("disk") },
        )

        // When
        val cancelled = useCase()

        // Then
        assertEquals(listOf(english), cancelled)
        assertEquals(
            listOf(
                "cancel $english",
                "deleteAll",
            ),
            calls,
        )
    }

    @Test
    fun `GIVEN a finished download still shown outside the app WHEN deleting all THEN nothing stays shown`() = runTest {
        // Given
        prepareScenario(progress = emptyMap())

        // When
        useCase()

        // Then
        assertEquals(listOf("dismissAll"), notifier.shown)
    }

    private fun prepareScenario(
        progress: Map<EpisodeDownloadKeyModel, Float>,
        fetchInterrupted: suspend () -> List<EpisodeDownloadKeyModel> = { emptyList() },
    ) {
        calls = mutableListOf()
        notifier = FakeEpisodeDownloadNotifier()
        val coordinator = FakeEpisodeDownloadCoordinator(
            isSupported = true,
            calls = calls,
        )
        coordinator.progressByKey.value = progress
        val fake = FakeEpisodeDownloadRepository(
            isSupported = true,
            calls = calls,
        )
        useCase = DeleteAllEpisodeDownloadsUseCase(
            repository = object : EpisodeDownloadRepository by fake {
                override suspend fun fetchInterrupted(): List<EpisodeDownloadKeyModel> = fetchInterrupted()
            },
            coordinator = coordinator,
            notifier = notifier,
        )
    }
}
