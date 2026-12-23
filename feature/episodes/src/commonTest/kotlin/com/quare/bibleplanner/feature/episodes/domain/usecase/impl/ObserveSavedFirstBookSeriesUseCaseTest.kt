package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.testing.FakeEpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.testing.FakeEpisodesRepository
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.series
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveSavedFirstBookSeriesUseCaseTest {
    private val savedSeries = series(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1)),
    )
    private val publishedSeries = series(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1), episode(2)),
    )
    private val introductionHeard = listOf(
        progress(
            episode = 0,
            isFinished = true,
        ),
    )
    private val offline = EpisodeSeriesResultModel.Failed(EpisodeFailureModel.NO_CONNECTION)
    private lateinit var progressRepository: FakeEpisodeProgressRepository
    private lateinit var fetchGate: CompletableDeferred<Unit>
    private lateinit var emissions: MutableList<BookSeriesModel>

    @Test
    fun `GIVEN a saved series WHEN the published one is still loading THEN emits the saved one with its progress`() =
        runTest {
            // Given
            prepareScenario(
                saved = EpisodeSeriesResultModel.Success(savedSeries),
                savedProgress = introductionHeard,
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    loaded(
                        series = savedSeries,
                        progress = introductionHeard,
                    ),
                ),
                emissions,
            )
        }

    @Test
    fun `GIVEN a saved series on show WHEN the published one comes THEN emits it with the same progress`() = runTest {
        // Given
        prepareScenario(
            saved = EpisodeSeriesResultModel.Success(savedSeries),
            savedProgress = introductionHeard,
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(
            listOf(
                loaded(
                    series = savedSeries,
                    progress = introductionHeard,
                ),
                loaded(
                    series = publishedSeries,
                    progress = introductionHeard,
                ),
            ),
            emissions,
        )
    }

    @Test
    fun `GIVEN a saved series on show WHEN the published one is the same THEN does not emit it again`() = runTest {
        // Given
        prepareScenario(
            saved = EpisodeSeriesResultModel.Success(savedSeries),
            fetched = EpisodeSeriesResultModel.Success(savedSeries),
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(listOf(loaded(savedSeries)), emissions)
    }

    @Test
    fun `GIVEN a saved series on show WHEN the server says it is not published THEN emits NotPublished`() = runTest {
        // Given
        prepareScenario(
            saved = EpisodeSeriesResultModel.Success(savedSeries),
            fetched = EpisodeSeriesResultModel.NotPublished,
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(
            listOf(loaded(savedSeries), BookSeriesModel.NotPublished),
            emissions,
        )
    }

    @Test
    fun `GIVEN not published saved WHEN the published answer is still loading THEN emits NotPublished`() = runTest {
        // Given
        prepareScenario(saved = EpisodeSeriesResultModel.NotPublished)

        // When
        runCurrent()

        // Then
        assertEquals(listOf<BookSeriesModel>(BookSeriesModel.NotPublished), emissions)
    }

    @Test
    fun `GIVEN not published saved WHEN the series turns out published THEN emits the published one after it`() =
        runTest {
            // Given
            prepareScenario(saved = EpisodeSeriesResultModel.NotPublished)
            runCurrent()

            // When
            answerFetch()

            // Then
            assertEquals(
                listOf(BookSeriesModel.NotPublished, loaded(publishedSeries)),
                emissions,
            )
        }

    @Test
    fun `GIVEN nothing saved WHEN the published answer is still pending THEN only loads`() = runTest {
        // Given
        prepareScenario(saved = null)

        // When
        runCurrent()

        // Then
        assertEquals(listOf<BookSeriesModel>(BookSeriesModel.Loading), emissions)
    }

    @Test
    fun `GIVEN nothing saved WHEN the published series comes THEN emits it with its progress`() = runTest {
        // Given
        prepareScenario(
            saved = null,
            savedProgress = introductionHeard,
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(
            loaded(
                series = publishedSeries,
                progress = introductionHeard,
            ),
            emissions.last(),
        )
    }

    @Test
    fun `GIVEN nothing saved WHEN the server says it is not published THEN emits NotPublished`() = runTest {
        // Given
        prepareScenario(
            saved = null,
            fetched = EpisodeSeriesResultModel.NotPublished,
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(BookSeriesModel.NotPublished, emissions.last())
    }

    @Test
    fun `GIVEN nothing saved WHEN the fresh load fails THEN emits the failure`() = runTest {
        // Given
        prepareScenario(
            saved = null,
            fetched = offline,
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(BookSeriesModel.Failed(EpisodeFailureModel.NO_CONNECTION), emissions.last())
    }

    @Test
    fun `GIVEN a saved series on show WHEN the fresh load fails THEN keeps the saved one`() = runTest {
        // Given
        prepareScenario(
            saved = EpisodeSeriesResultModel.Success(savedSeries),
            fetched = offline,
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(listOf(loaded(savedSeries)), emissions)
    }

    @Test
    fun `GIVEN a saved series and older downloads WHEN the fresh load fails THEN keeps the saved one`() = runTest {
        // Given
        prepareScenario(
            saved = EpisodeSeriesResultModel.Success(savedSeries),
            fetched = EpisodeSeriesResultModel.Success(publishedSeries),
            published = offline,
        )

        // When
        answerFetch()

        // Then
        assertEquals(listOf(loaded(savedSeries)), emissions)
    }

    @Test
    fun `GIVEN not published saved WHEN the fresh load fails THEN keeps NotPublished`() = runTest {
        // Given
        prepareScenario(
            saved = EpisodeSeriesResultModel.NotPublished,
            fetched = offline,
        )
        runCurrent()

        // When
        answerFetch()

        // Then
        assertEquals(listOf<BookSeriesModel>(BookSeriesModel.NotPublished), emissions)
    }

    @Test
    fun `GIVEN not published saved and newer downloads WHEN the fresh load fails THEN emits the downloaded series`() =
        runTest {
            // Given
            prepareScenario(
                saved = EpisodeSeriesResultModel.NotPublished,
                fetched = EpisodeSeriesResultModel.Success(publishedSeries),
                published = offline,
            )
            runCurrent()

            // When
            answerFetch()

            // Then
            assertEquals(
                listOf(BookSeriesModel.NotPublished, loaded(publishedSeries)),
                emissions,
            )
        }

    @Test
    fun `GIVEN a saved series on show WHEN an episode is heard before the published one THEN updates its progress`() =
        runTest {
            // Given
            prepareScenario(saved = EpisodeSeriesResultModel.Success(savedSeries))
            runCurrent()

            // When
            hearIntroduction()

            // Then
            assertEquals(
                listOf(
                    loaded(savedSeries),
                    loaded(
                        series = savedSeries,
                        progress = introductionHeard,
                    ),
                ),
                emissions,
            )
        }

    @Test
    fun `GIVEN a saved series kept after a failed load WHEN an episode is heard THEN updates its progress`() = runTest {
        // Given
        prepareScenario(
            saved = EpisodeSeriesResultModel.Success(savedSeries),
            fetched = offline,
        )
        runCurrent()
        answerFetch()

        // When
        hearIntroduction()

        // Then
        assertEquals(
            loaded(
                series = savedSeries,
                progress = introductionHeard,
            ),
            emissions.last(),
        )
    }

    @Test
    fun `GIVEN the published series on show WHEN an episode is heard THEN updates its progress`() = runTest {
        // Given
        prepareScenario(saved = EpisodeSeriesResultModel.Success(savedSeries))
        runCurrent()
        answerFetch()

        // When
        hearIntroduction()

        // Then
        assertEquals(
            listOf(
                loaded(savedSeries),
                loaded(publishedSeries),
                loaded(
                    series = publishedSeries,
                    progress = introductionHeard,
                ),
            ),
            emissions,
        )
    }

    private fun loaded(
        series: EpisodeSeriesModel,
        progress: List<EpisodeProgressModel> = emptyList(),
    ): BookSeriesModel = BookSeriesModel.Loaded(
        EpisodeSeriesProgressModel(
            series = series,
            progress = progress,
        ),
    )

    private fun TestScope.answerFetch() {
        fetchGate.complete(Unit)
        runCurrent()
    }

    private fun TestScope.hearIntroduction() {
        progressRepository.progressOf(BookId.GEN).value = introductionHeard
        runCurrent()
    }

    // The fetch stays unanswered until answerFetch, so each test sees what comes before the network does.
    private fun TestScope.prepareScenario(
        saved: EpisodeSeriesResultModel?,
        fetched: EpisodeSeriesResultModel = EpisodeSeriesResultModel.Success(publishedSeries),
        published: EpisodeSeriesResultModel = fetched,
        savedProgress: List<EpisodeProgressModel> = emptyList(),
    ) {
        progressRepository = FakeEpisodeProgressRepository()
        progressRepository.progressOf(BookId.GEN).value = savedProgress
        fetchGate = CompletableDeferred()
        val episodesRepository = FakeEpisodesRepository(mapOf(BookId.GEN to fetched))
        episodesRepository.publishedResults[BookId.GEN] = published
        episodesRepository.fetchGate = fetchGate
        saved?.let { result -> episodesRepository.savedResults[BookId.GEN] = result }
        val useCase = ObserveSavedFirstBookSeriesUseCase(
            episodesRepository = episodesRepository,
            progressRepository = progressRepository,
        )
        emissions = mutableListOf()
        backgroundScope.launch { useCase(BookId.GEN).collect { model -> emissions += model } }
    }
}
