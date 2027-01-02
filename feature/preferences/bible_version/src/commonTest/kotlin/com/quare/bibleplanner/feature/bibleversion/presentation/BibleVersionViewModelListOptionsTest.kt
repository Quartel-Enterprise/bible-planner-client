package com.quare.bibleplanner.feature.bibleversion.presentation

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersionUseCase
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.books.testing.FakeBibleVersionDownloaderFacade
import com.quare.bibleplanner.core.books.testing.FakeDeletedVersionRepository
import com.quare.bibleplanner.core.books.testing.bibleModel
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestDownloadNotificationPermissionUseCase
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.DeleteBibleVersionDownloadUseCase
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.UpdateBibleVersionUseCase
import com.quare.bibleplanner.feature.bibleversion.fake.InMemoryBibleVersionDao
import com.quare.bibleplanner.feature.bibleversion.fake.NoOpDeleteVerseDao
import com.quare.bibleplanner.feature.bibleversion.fake.RecordingDownloadNotifier
import com.quare.bibleplanner.feature.bibleversion.fake.RecordingNotificationPermissionRequester
import com.quare.bibleplanner.feature.bibleversion.presentation.factory.BibleVersionsUiStateFactory
import com.quare.bibleplanner.feature.bibleversion.presentation.helper.BibleVersionMatcher
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionGroupUiModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class BibleVersionViewModelListOptionsTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val searchTrackDelay: Duration = 1.seconds
    private val justBeforeSearchTrackDelay: Duration = 999.milliseconds
    private val ara = bibleModel(
        id = "ARA",
        name = "Almeida Revista e Atualizada",
        isSelected = true,
    )
    private val nvi = bibleModel(
        id = "NVI",
        name = "Nova Versão Internacional",
        downloadStatus = DownloadStatusModel.InProgress.Downloading(progress = 0.4f),
    )
    private val kjv = bibleModel(
        id = "KJV",
        language = Language.ENGLISH,
        name = "King James Version",
    )
    private val web = bibleModel(
        id = "WEB",
        language = Language.ENGLISH,
        name = "World English Bible",
        downloadStatus = DownloadStatusModel.NotStarted,
    )
    private val rvr = bibleModel(
        id = "RVR",
        language = Language.SPANISH,
        name = "Reina Valera",
        downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.5f),
    )
    private val almeida = bibleModel(
        id = "ALM",
        name = "Almeida",
    )
    private val almeidaSuggestion = SearchSuggestionModel(
        id = "ALM",
        name = "Almeida",
    )
    private lateinit var viewModel: BibleVersionViewModel
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var states: MutableList<BibleVersionsUiState>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the version list WHEN typing part of a name THEN shows only the matching versions right away`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("king"))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = "king",
                actual = success.searchQuery,
            )
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.ENGLISH,
                        versions = listOf(kjv),
                    ),
                ),
                actual = success.groups,
            )
        }

    @Test
    fun `GIVEN the filter menu closed WHEN toggling the menu THEN opens it and tracks it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(BibleVersionUiEvent.OnToggleFilterMenu)

        // Then
        assertTrue(assertIs<BibleVersionsUiState.Success>(states.last()).isFilterMenuVisible)
        assertEquals(
            expected = listOf(AnalyticsEventNames.BIBLE_VERSION_FILTER_MENU_OPENED to emptyMap<String, Any>()),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the filter menu open WHEN toggling the menu THEN closes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(BibleVersionUiEvent.OnToggleFilterMenu)

        // When
        viewModel.onEvent(BibleVersionUiEvent.OnToggleFilterMenu)

        // Then
        assertFalse(assertIs<BibleVersionsUiState.Success>(states.last()).isFilterMenuVisible)
    }

    @Test
    fun `GIVEN the filter menu open WHEN dismissing the menu THEN closes it and tracks it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(BibleVersionUiEvent.OnToggleFilterMenu)
        trackedEvents.clear()

        // When
        viewModel.onEvent(BibleVersionUiEvent.OnDismissFilterMenu)

        // Then
        assertFalse(assertIs<BibleVersionsUiState.Success>(states.last()).isFilterMenuVisible)
        assertEquals(
            expected = listOf(AnalyticsEventNames.BIBLE_VERSION_FILTER_MENU_DISMISSED to emptyMap<String, Any>()),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN the menu open WHEN turning downloaded on THEN shows only downloaded versions and closes the menu`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilterMenu)

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.PORTUGUESE_BRAZIL,
                        versions = listOf(ara),
                    ),
                    BibleVersionGroupUiModel(
                        language = Language.ENGLISH,
                        versions = listOf(kjv),
                    ),
                ),
                actual = success.groups,
            )
            assertEquals(
                expected = setOf(BibleVersionFilterType.Downloaded),
                actual = success.selectedTypes(),
            )
            assertFalse(success.isFilterMenuVisible)
            assertTrue(success.isFiltering)
        }

    @Test
    fun `GIVEN the downloaded filter off WHEN turning it on THEN tracks it as active without a language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))

            // Then
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_FILTER_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.FILTER_TYPE to "downloaded",
                        AnalyticsParams.IS_ACTIVE to true,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN downloaded on WHEN turning it off THEN shows every version again and tracks it as inactive`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))
            trackedEvents.clear()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = listOf(ara, nvi, kjv, web, rvr),
                actual = success.groups.flatMap(BibleVersionGroupUiModel::versions),
            )
            assertFalse(success.isFiltering)
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_FILTER_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.FILTER_TYPE to "downloaded",
                        AnalyticsParams.IS_ACTIVE to false,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN no filter WHEN turning English on THEN shows only English versions and tracks its locale tag`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.ENGLISH)))

            // Then
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.ENGLISH,
                        versions = listOf(kjv, web),
                    ),
                ),
                actual = assertIs<BibleVersionsUiState.Success>(states.last()).groups,
            )
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_FILTER_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.FILTER_TYPE to "language",
                        AnalyticsParams.IS_ACTIVE to true,
                        AnalyticsParams.LANGUAGE to "en",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN no filter WHEN turning the Portuguese filter on THEN tracks the pt-BR locale tag`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL)),
            )

            // Then
            assertEquals(
                expected = "pt-BR",
                actual = trackedEvents.single().second[AnalyticsParams.LANGUAGE],
            )
        }

    @Test
    fun `GIVEN the English filter on WHEN turning the Spanish filter on THEN turns English off and tracks es`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.ENGLISH)))
            trackedEvents.clear()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.SPANISH)))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = setOf<BibleVersionFilterType>(BibleVersionFilterType.ByLanguage(Language.SPANISH)),
                actual = success.selectedTypes(),
            )
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.SPANISH,
                        versions = listOf(rvr),
                    ),
                ),
                actual = success.groups,
            )
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_FILTER_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.FILTER_TYPE to "language",
                        AnalyticsParams.IS_ACTIVE to true,
                        AnalyticsParams.LANGUAGE to "es",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN downloaded on WHEN turning English on THEN keeps both and shows the downloaded English versions`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.ENGLISH)))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = setOf(
                    BibleVersionFilterType.Downloaded,
                    BibleVersionFilterType.ByLanguage(Language.ENGLISH),
                ),
                actual = success.selectedTypes(),
            )
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.ENGLISH,
                        versions = listOf(kjv),
                    ),
                ),
                actual = success.groups,
            )
        }

    @Test
    fun `GIVEN the selected version in another language WHEN filtering by Spanish THEN hides the selected version`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.SPANISH)))

            // Then
            assertFalse(
                assertIs<BibleVersionsUiState.Success>(states.last())
                    .groups
                    .flatMap(BibleVersionGroupUiModel::versions)
                    .any { it.isSelected },
            )
        }

    @Test
    fun `GIVEN a query filters and the menu open WHEN clearing THEN shows every version unfiltered and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("king"))
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.ByLanguage(Language.ENGLISH)))
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilterMenu)
            trackedEvents.clear()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnClearFiltersClick)

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = "",
                actual = success.searchQuery,
            )
            assertEquals(
                expected = emptySet(),
                actual = success.selectedTypes(),
            )
            assertFalse(success.isFilterMenuVisible)
            assertEquals(
                expected = listOf(ara, nvi, kjv, web, rvr),
                actual = success.groups.flatMap(BibleVersionGroupUiModel::versions),
            )
            assertEquals(
                expected = listOf(AnalyticsEventNames.BIBLE_VERSION_FILTERS_CLEARED to emptyMap<String, Any>()),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a query typed WHEN a second passes THEN tracks the search with its length and the versions shown`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("ver"))

            // When
            advanceTimeBy(searchTrackDelay)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_SEARCH_USED to mapOf<String, Any>(
                        AnalyticsParams.QUERY_LENGTH to 3,
                        AnalyticsParams.COUNT to 2,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a query typed with the downloaded filter on WHEN a second passes THEN counts only the versions shown`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("ver"))
            trackedEvents.clear()

            // When
            advanceTimeBy(searchTrackDelay)
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = trackedEvents.single().second[AnalyticsParams.COUNT],
            )
        }

    @Test
    fun `GIVEN a query typed WHEN less than a second passes THEN does not track the search yet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("king"))

            // When
            advanceTimeBy(justBeforeSearchTrackDelay)
            runCurrent()

            // Then
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a burst of keystrokes WHEN a second passes THEN tracks the search once with the last query`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("k"))
            advanceTimeBy(justBeforeSearchTrackDelay)
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("ki"))
            advanceTimeBy(justBeforeSearchTrackDelay)
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("kin"))

            // When
            advanceTimeBy(searchTrackDelay)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_SEARCH_USED to mapOf<String, Any>(
                        AnalyticsParams.QUERY_LENGTH to 3,
                        AnalyticsParams.COUNT to 1,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a blank query typed WHEN a second passes THEN does not track the search`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("   "))

        // When
        advanceTimeBy(searchTrackDelay)
        runCurrent()

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a query erased within a second WHEN a second passes THEN does not track the search`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("king"))
            advanceTimeBy(justBeforeSearchTrackDelay)
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange(""))

            // When
            advanceTimeBy(searchTrackDelay)
            runCurrent()

            // Then
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a search waiting to be tracked WHEN clearing the filters THEN does not track the search`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("xyz"))
            advanceTimeBy(justBeforeSearchTrackDelay)
            viewModel.onEvent(BibleVersionUiEvent.OnClearFiltersClick)

            // When
            advanceTimeBy(searchTrackDelay)
            runCurrent()

            // Then
            assertTrue(trackedEvents.none { (name, _) -> name == AnalyticsEventNames.BIBLE_VERSION_SEARCH_USED })
        }

    @Test
    fun `GIVEN the version list WHEN typing a name with a typo THEN shows the closest version and the correction`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("Reina Balera"))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.SPANISH,
                        versions = listOf(rvr),
                    ),
                ),
                actual = success.groups,
            )
            assertEquals(
                expected = SearchCorrectionModel(
                    shownName = "Reina Valera",
                    typedQuery = "Reina Balera",
                    suggestions = emptyList(),
                ),
                actual = success.searchCorrection,
            )
        }

    @Test
    fun `GIVEN a correction shown WHEN tapping a suggestion THEN searches its name and shows that version alone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(bibles = listOf(ara, almeida))
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("Almieda"))

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnSearchSuggestionClick(almeidaSuggestion))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = "Almeida",
                actual = success.searchQuery,
            )
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.PORTUGUESE_BRAZIL,
                        versions = listOf(almeida),
                    ),
                ),
                actual = success.groups,
            )
            assertNull(success.searchCorrection)
        }

    @Test
    fun `GIVEN a tapped suggestion WHEN typing its name again THEN shows every version whose name contains it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(bibles = listOf(ara, almeida))
            viewModel.onEvent(BibleVersionUiEvent.OnSearchSuggestionClick(almeidaSuggestion))

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("Almeida"))

            // Then
            assertEquals(
                expected = listOf(ara, almeida),
                actual = assertIs<BibleVersionsUiState.Success>(states.last())
                    .groups
                    .flatMap(BibleVersionGroupUiModel::versions),
            )
        }

    @Test
    fun `GIVEN a tapped suggestion WHEN toggling a filter THEN keeps showing that version alone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(bibles = listOf(ara, almeida))
            viewModel.onEvent(BibleVersionUiEvent.OnSearchSuggestionClick(almeidaSuggestion))

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnToggleFilter(BibleVersionFilterType.Downloaded))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = listOf(almeida),
                actual = success.groups.flatMap(BibleVersionGroupUiModel::versions),
            )
            assertEquals(
                expected = "Almeida",
                actual = success.searchQuery,
            )
        }

    @Test
    fun `GIVEN a tapped suggestion WHEN clearing the filters THEN clears the search and shows every version`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(bibles = listOf(ara, almeida))
            viewModel.onEvent(BibleVersionUiEvent.OnSearchSuggestionClick(almeidaSuggestion))

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnClearFiltersClick)

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(states.last())
            assertEquals(
                expected = "",
                actual = success.searchQuery,
            )
            assertEquals(
                expected = listOf(ara, almeida),
                actual = success.groups.flatMap(BibleVersionGroupUiModel::versions),
            )
            assertNull(success.searchCorrection)
        }

    @Test
    fun `GIVEN a correction shown WHEN tapping a suggestion THEN tracks the click with its version id`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(bibles = listOf(ara, almeida))

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnSearchSuggestionClick(almeidaSuggestion))

            // Then
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_SEARCH_SUGGESTION_CLICKED to mapOf<String, Any>(
                        AnalyticsParams.VERSION_ID to "ALM",
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a search waiting to be tracked WHEN tapping a suggestion THEN does not track the typed search`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(bibles = listOf(ara, almeida))
            viewModel.onEvent(BibleVersionUiEvent.OnSearchQueryChange("Almieda"))
            advanceTimeBy(justBeforeSearchTrackDelay)
            viewModel.onEvent(BibleVersionUiEvent.OnSearchSuggestionClick(almeidaSuggestion))

            // When
            advanceTimeBy(searchTrackDelay)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(AnalyticsEventNames.BIBLE_VERSION_SEARCH_SUGGESTION_CLICKED),
                actual = trackedEvents.map { (name, _) -> name },
            )
        }

    private fun BibleVersionsUiState.Success.selectedTypes(): Set<BibleVersionFilterType> = filterOptions
        .filter(FilterOptionModel<BibleVersionFilterType>::isSelected)
        .map(FilterOptionModel<BibleVersionFilterType>::type)
        .toSet()

    private fun TestScope.prepareScenario(bibles: List<BibleModel> = listOf(ara, nvi, kjv, web, rvr)) {
        val bibleRepository = FakeBibleRepository(
            bibles = bibles,
            selectedVersionId = "ARA",
        )
        val downloaderFacade = FakeBibleVersionDownloaderFacade()
        val navigator = Navigator()
        val permissionRequester = RecordingNotificationPermissionRequester()
        trackedEvents = mutableListOf()
        states = mutableListOf()
        viewModel = BibleVersionViewModel(
            setSelectedVersion = SetSelectedVersionUseCase(bibleRepository),
            setSyncEnabled = bibleRepository::updateSyncEnabled,
            downloaderFacade = downloaderFacade,
            initializeBibleVersions = {},
            updateBibleVersion = UpdateBibleVersionUseCase(
                deleteBibleVersionDownload = DeleteBibleVersionDownloadUseCase(
                    bibleVersionDao = InMemoryBibleVersionDao(emptyList()),
                    verseDao = NoOpDeleteVerseDao(),
                    notifier = RecordingDownloadNotifier(),
                    deletedVersionRepository = FakeDeletedVersionRepository(hasDeletedVersion = false),
                ),
                downloaderFacade = downloaderFacade,
            ),
            requestDownloadNotificationPermission = RequestDownloadNotificationPermissionUseCase(
                notificationPermissionRequester = permissionRequester,
                requestNotificationPermission = permissionRequester::request,
                navigator = navigator,
            ),
            navigator = navigator,
            trackEvent = { name, params -> trackedEvents += name to params },
            uiStateFactory = BibleVersionsUiStateFactory(
                getBibleVersions = GetBibleVersionsByLanguageUseCase(
                    repository = bibleRepository,
                    getAppLanguageFlow = { flowOf(Language.PORTUGUESE_BRAZIL) },
                ),
                matcher = BibleVersionMatcher(MatchNamesUseCase()),
                observeSyncEnabled = { bibleRepository.isSyncEnabled },
                observeAuthenticatedUserId = { flowOf("user") },
                observeBibleVersionsFailure = { flowOf(null) },
            ),
        )
        backgroundScope.launch { viewModel.uiState.collect { states += it } }
    }
}
