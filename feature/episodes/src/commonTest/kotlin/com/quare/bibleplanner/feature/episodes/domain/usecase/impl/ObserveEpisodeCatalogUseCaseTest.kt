package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.FakeEpisodeProgressRepository
import com.quare.bibleplanner.feature.episodes.FakeEpisodesRepository
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.progress
import com.quare.bibleplanner.feature.episodes.series
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveEpisodeCatalogUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val genesisSeries = series(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1)),
    )
    private val exodusSeries = series(
        bookId = BookId.EXO,
        episodes = listOf(episode(0)),
    )
    private val matthewSeries = series(
        bookId = BookId.MAT,
        episodes = listOf(episode(0)),
    )
    private val failure = EpisodeSeriesResultModel.Failed(EpisodeFailureModel.NO_CONNECTION)
    private lateinit var episodesRepository: FakeEpisodesRepository
    private lateinit var progressRepository: FakeEpisodeProgressRepository
    private lateinit var bookIds: MutableStateFlow<List<BookId>>
    private lateinit var emissions: MutableList<EpisodeCatalogModel>

    @Test
    fun `GIVEN published series WHEN observing THEN emits Loading then every series with its progress in order`() =
        runTest(testDispatcher) {
            // Given
            val genesisProgress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            )
            prepareScenario(
                bookIdList = listOf(BookId.GEN, BookId.EXO),
                results = mapOf(
                    BookId.GEN to EpisodeSeriesResultModel.Success(genesisSeries),
                    BookId.EXO to EpisodeSeriesResultModel.Success(exodusSeries),
                ),
                genesisProgress = genesisProgress,
            )

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(
                listOf(
                    EpisodeCatalogModel.Loading,
                    EpisodeCatalogModel.Loaded(
                        series = listOf(
                            EpisodeSeriesProgressModel(
                                series = genesisSeries,
                                progress = genesisProgress,
                            ),
                            EpisodeSeriesProgressModel(
                                series = exodusSeries,
                                progress = emptyList(),
                            ),
                        ),
                        hasFailedSeries = false,
                    ),
                ),
                observed,
            )
        }

    @Test
    fun `GIVEN a book whose series is not published WHEN observing THEN leaves that book out`() =
        runTest(testDispatcher) {
            // Given
            val results = mapOf(
                BookId.GEN to EpisodeSeriesResultModel.Success(genesisSeries),
                BookId.EXO to EpisodeSeriesResultModel.NotPublished,
            )
            prepareScenario(
                bookIdList = listOf(BookId.GEN, BookId.EXO),
                results = results,
            )

            // When
            val loadedSeries = getLoadedSeries()

            // Then
            assertEquals(
                listOf(genesisSeries),
                loadedSeries,
            )
        }

    @Test
    fun `GIVEN one fetch failing and another succeeding WHEN observing THEN shows the series that loaded`() =
        runTest(testDispatcher) {
            // Given
            val results = mapOf(
                BookId.GEN to failure,
                BookId.EXO to EpisodeSeriesResultModel.Success(exodusSeries),
            )
            prepareScenario(
                bookIdList = listOf(BookId.GEN, BookId.EXO),
                results = results,
            )

            // When
            val loadedSeries = getLoadedSeries()

            // Then
            assertEquals(
                listOf(exodusSeries),
                loadedSeries,
            )
        }

    @Test
    fun `GIVEN one fetch failing and another succeeding WHEN observing THEN reports the failed series`() =
        runTest(testDispatcher) {
            // Given
            val results = mapOf(
                BookId.GEN to failure,
                BookId.EXO to EpisodeSeriesResultModel.Success(exodusSeries),
            )
            prepareScenario(
                bookIdList = listOf(BookId.GEN, BookId.EXO),
                results = results,
            )

            // When
            val loaded = emissions.last() as EpisodeCatalogModel.Loaded

            // Then
            assertEquals(true, loaded.hasFailedSeries)
        }

    @Test
    fun `GIVEN one series not published and another loaded WHEN observing THEN reports no failed series`() =
        runTest(testDispatcher) {
            // Given
            val results = mapOf(
                BookId.GEN to EpisodeSeriesResultModel.Success(genesisSeries),
                BookId.EXO to EpisodeSeriesResultModel.NotPublished,
            )
            prepareScenario(
                bookIdList = listOf(BookId.GEN, BookId.EXO),
                results = results,
            )

            // When
            val loaded = emissions.last() as EpisodeCatalogModel.Loaded

            // Then
            assertEquals(false, loaded.hasFailedSeries)
        }

    @Test
    fun `GIVEN every fetch failing WHEN observing THEN emits Failed`() = runTest(testDispatcher) {
        // Given
        val results = mapOf(
            BookId.GEN to failure,
            BookId.EXO to failure,
        )
        prepareScenario(
            bookIdList = listOf(BookId.GEN, BookId.EXO),
            results = results,
        )

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(
            listOf(EpisodeCatalogModel.Loading, EpisodeCatalogModel.Failed),
            observed,
        )
    }

    @Test
    fun `GIVEN one series not published and the other failing WHEN observing THEN emits Failed`() =
        runTest(testDispatcher) {
            // Given
            val results = mapOf(
                BookId.GEN to EpisodeSeriesResultModel.NotPublished,
                BookId.EXO to failure,
            )
            prepareScenario(
                bookIdList = listOf(BookId.GEN, BookId.EXO),
                results = results,
            )

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(EpisodeCatalogModel.Failed, observed.last())
        }

    @Test
    fun `GIVEN no books with episodes WHEN observing THEN emits an empty catalog`() = runTest(testDispatcher) {
        // Given
        val bookIdList = emptyList<BookId>()
        prepareScenario(
            bookIdList = bookIdList,
            results = emptyMap(),
        )

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(
            EpisodeCatalogModel.Loaded(
                series = emptyList(),
                hasFailedSeries = false,
            ),
            observed.last(),
        )
    }

    @Test
    fun `GIVEN every series not published WHEN observing THEN emits an empty catalog`() = runTest(testDispatcher) {
        // Given
        val results = mapOf(
            BookId.GEN to EpisodeSeriesResultModel.NotPublished,
            BookId.EXO to EpisodeSeriesResultModel.NotPublished,
        )
        prepareScenario(
            bookIdList = listOf(BookId.GEN, BookId.EXO),
            results = results,
        )

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(
            EpisodeCatalogModel.Loaded(
                series = emptyList(),
                hasFailedSeries = false,
            ),
            observed.last(),
        )
    }

    @Test
    fun `GIVEN fetches still running WHEN observing THEN emits Loading and fetches every book in parallel`() =
        runTest(testDispatcher) {
            // Given
            val fetchGate = CompletableDeferred<Unit>()
            prepareScenario(
                bookIdList = listOf(BookId.GEN, BookId.EXO),
                results = mapOf(
                    BookId.GEN to EpisodeSeriesResultModel.Success(genesisSeries),
                    BookId.EXO to EpisodeSeriesResultModel.Success(exodusSeries),
                ),
                fetchGate = fetchGate,
            )

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(listOf<EpisodeCatalogModel>(EpisodeCatalogModel.Loading), observed)
            assertEquals(listOf(BookId.GEN, BookId.EXO), episodesRepository.fetchedBookIds)
        }

    @Test
    fun `GIVEN a loaded catalog WHEN the progress of a book changes THEN emits the catalog with the new progress`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                bookIdList = listOf(BookId.GEN),
                results = mapOf(BookId.GEN to EpisodeSeriesResultModel.Success(genesisSeries)),
            )
            val newProgress = listOf(
                progress(
                    episode = 1,
                    positionSeconds = 42.0,
                ),
            )

            // When
            progressRepository.progressOf(BookId.GEN).value = newProgress

            // Then
            assertEquals(
                EpisodeCatalogModel.Loaded(
                    series = listOf(
                        EpisodeSeriesProgressModel(
                            series = genesisSeries,
                            progress = newProgress,
                        ),
                    ),
                    hasFailedSeries = false,
                ),
                emissions.last(),
            )
        }

    @Test
    fun `GIVEN a loaded catalog WHEN the book list changes THEN fetches the new books and emits their catalog`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                bookIdList = listOf(BookId.GEN),
                results = mapOf(
                    BookId.GEN to EpisodeSeriesResultModel.Success(genesisSeries),
                    BookId.MAT to EpisodeSeriesResultModel.Success(matthewSeries),
                ),
            )

            // When
            bookIds.value = listOf(BookId.GEN, BookId.MAT)

            // Then
            assertEquals(
                listOf(BookId.GEN, BookId.GEN, BookId.MAT),
                episodesRepository.fetchedBookIds,
            )
            assertEquals(
                listOf(genesisSeries, matthewSeries),
                getLoadedSeries(),
            )
        }

    private fun getLoadedSeries(): List<EpisodeSeriesModel> =
        (emissions.last() as EpisodeCatalogModel.Loaded).series.map { seriesProgress -> seriesProgress.series }

    private fun TestScope.prepareScenario(
        bookIdList: List<BookId>,
        results: Map<BookId, EpisodeSeriesResultModel>,
        genesisProgress: List<EpisodeProgressModel> = emptyList(),
        fetchGate: CompletableDeferred<Unit>? = null,
    ) {
        bookIds = MutableStateFlow(bookIdList)
        episodesRepository = FakeEpisodesRepository(results)
        episodesRepository.fetchGate = fetchGate
        progressRepository = FakeEpisodeProgressRepository()
        progressRepository.progressOf(BookId.GEN).value = genesisProgress
        val useCase = ObserveEpisodeCatalogUseCase(
            observeEpisodeBookIds = { bookIds },
            episodesRepository = episodesRepository,
            progressRepository = progressRepository,
        )
        emissions = mutableListOf()
        backgroundScope.launch { useCase().collect { model -> emissions += model } }
    }
}
