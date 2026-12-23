package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveBookSeriesUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val genesisSeries = series(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1)),
    )
    private val savedSeries = series(
        bookId = BookId.GEN,
        episodes = listOf(episode(0)),
    )
    private lateinit var progressRepository: FakeEpisodeProgressRepository
    private lateinit var emissions: MutableList<BookSeriesModel>

    @Test
    fun `GIVEN a published series WHEN observing THEN emits Loading then the series with its progress`() =
        runTest(testDispatcher) {
            // Given
            val savedProgress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            )
            prepareScenario(
                result = EpisodeSeriesResultModel.Success(genesisSeries),
                savedProgress = savedProgress,
            )

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(
                listOf(
                    BookSeriesModel.Loading,
                    BookSeriesModel.Loaded(
                        EpisodeSeriesProgressModel(
                            series = genesisSeries,
                            progress = savedProgress,
                        ),
                    ),
                ),
                observed,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN the progress changes THEN emits the series with the new progress`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(result = EpisodeSeriesResultModel.Success(genesisSeries))
            val newProgress = listOf(
                progress(
                    episode = 1,
                    positionSeconds = 30.0,
                ),
            )

            // When
            progressRepository.progressOf(BookId.GEN).value = newProgress

            // Then
            assertEquals(
                BookSeriesModel.Loaded(
                    EpisodeSeriesProgressModel(
                        series = genesisSeries,
                        progress = newProgress,
                    ),
                ),
                emissions.last(),
            )
        }

    @Test
    fun `GIVEN a series not published WHEN observing THEN emits Loading then NotPublished`() = runTest(testDispatcher) {
        // Given
        val result = EpisodeSeriesResultModel.NotPublished
        prepareScenario(result = result)

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(
            listOf(BookSeriesModel.Loading, BookSeriesModel.NotPublished),
            observed,
        )
    }

    @Test
    fun `GIVEN a failing fetch WHEN observing THEN emits Loading then Failed`() = runTest(testDispatcher) {
        // Given
        val result = EpisodeSeriesResultModel.Failed(EpisodeFailureModel.NO_CONNECTION)
        prepareScenario(result = result)

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(
            listOf(BookSeriesModel.Loading, BookSeriesModel.Failed(EpisodeFailureModel.NO_CONNECTION)),
            observed,
        )
    }

    @Test
    fun `GIVEN a saved series WHEN the published one is still loading THEN only emits Loading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                result = EpisodeSeriesResultModel.Success(genesisSeries),
                savedResult = EpisodeSeriesResultModel.Success(savedSeries),
                fetchGate = CompletableDeferred(),
            )

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(listOf<BookSeriesModel>(BookSeriesModel.Loading), observed)
        }

    @Test
    fun `GIVEN a saved series WHEN the published one comes THEN never emits the saved one`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            result = EpisodeSeriesResultModel.Success(genesisSeries),
            savedResult = EpisodeSeriesResultModel.Success(savedSeries),
        )

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(
            listOf(
                BookSeriesModel.Loading,
                BookSeriesModel.Loaded(
                    EpisodeSeriesProgressModel(
                        series = genesisSeries,
                        progress = emptyList(),
                    ),
                ),
            ),
            observed,
        )
    }

    @Test
    fun `GIVEN a saved series WHEN the fetch fails THEN emits the failure and not the saved one`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                result = EpisodeSeriesResultModel.Failed(EpisodeFailureModel.NO_CONNECTION),
                savedResult = EpisodeSeriesResultModel.Success(savedSeries),
            )

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(
                listOf(BookSeriesModel.Loading, BookSeriesModel.Failed(EpisodeFailureModel.NO_CONNECTION)),
                observed,
            )
        }

    private fun TestScope.prepareScenario(
        result: EpisodeSeriesResultModel,
        savedProgress: List<EpisodeProgressModel> = emptyList(),
        savedResult: EpisodeSeriesResultModel? = null,
        fetchGate: CompletableDeferred<Unit>? = null,
    ) {
        progressRepository = FakeEpisodeProgressRepository()
        progressRepository.progressOf(BookId.GEN).value = savedProgress
        val episodesRepository = FakeEpisodesRepository(mapOf(BookId.GEN to result))
        episodesRepository.fetchGate = fetchGate
        savedResult?.let { saved -> episodesRepository.savedResults[BookId.GEN] = saved }
        val useCase = ObserveBookSeriesUseCase(
            episodesRepository = episodesRepository,
            progressRepository = progressRepository,
        )
        emissions = mutableListOf()
        backgroundScope.launch { useCase(BookId.GEN).collect { model -> emissions += model } }
    }
}
