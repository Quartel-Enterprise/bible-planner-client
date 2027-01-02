package com.quare.bibleplanner.feature.bibleversion.presentation

import com.quare.bibleplanner.core.books.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersionUseCase
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.books.testing.FakeBibleVersionDownloaderFacade
import com.quare.bibleplanner.core.books.testing.FakeDeletedVersionRepository
import com.quare.bibleplanner.core.books.testing.bibleModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestDownloadNotificationPermissionUseCase
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BibleVersionViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val selectedVersion = bibleModel(
        id = SELECTED_ID,
        isSelected = true,
    )
    private val otherVersion = bibleModel(id = OTHER_ID)
    private lateinit var viewModel: BibleVersionViewModel
    private lateinit var downloaderFacade: FakeBibleVersionDownloaderFacade
    private lateinit var bibleRepository: FakeBibleRepository
    private lateinit var permissionRequester: RecordingNotificationPermissionRequester
    private lateinit var bibleVersionDao: InMemoryBibleVersionDao
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var states: MutableList<BibleVersionsUiState>
    private lateinit var authenticatedUserId: MutableStateFlow<String?>
    private lateinit var syncChoices: MutableList<Boolean>
    private var initializeCalls = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN two versions of the same language WHEN reading the state THEN shows the versions grouped by language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val state = states.last()

            // Then
            assertEquals(
                expected = BibleVersionsUiState.Success(
                    groups = listOf(
                        BibleVersionGroupUiModel(
                            language = Language.PORTUGUESE_BRAZIL,
                            versions = listOf(selectedVersion, otherVersion),
                        ),
                    ),
                    searchQuery = "",
                    searchCorrection = null,
                    filterOptions = listOf(
                        FilterOptionModel(
                            type = BibleVersionFilterType.Downloaded,
                            isSelected = false,
                        ),
                        FilterOptionModel(
                            type = BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL),
                            isSelected = false,
                        ),
                    ),
                    isFilterMenuVisible = false,
                    isSyncEnabled = true,
                    isLoggedIn = true,
                ),
                actual = state,
            )
        }

    @Test
    fun `GIVEN a version WHEN downloading THEN starts the download tracks it and asks for notification permission`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnDownload(OTHER_ID))

            // Then
            assertEquals(
                expected = listOf("download $OTHER_ID"),
                actual = downloaderFacade.calls,
            )
            assertEquals(
                expected = AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_STARTED to mapOf<String, Any>(
                    AnalyticsParams.VERSION_ID to OTHER_ID,
                    AnalyticsParams.IS_RESUME to false,
                ),
                actual = trackedEvents.first(),
            )
            assertEquals(
                expected = 1,
                actual = permissionRequester.requestCount,
            )
        }

    @Test
    fun `GIVEN the version list WHEN pausing THEN pauses the download`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(BibleVersionUiEvent.OnPause(OTHER_ID))

        // Then
        assertEquals(
            expected = listOf("pause $OTHER_ID"),
            actual = downloaderFacade.calls,
        )
    }

    @Test
    fun `GIVEN a version WHEN resuming THEN downloads again as a resume and asks for the notification permission`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnResume(OTHER_ID))

            // Then
            assertEquals(
                expected = listOf("download $OTHER_ID"),
                actual = downloaderFacade.calls,
            )
            assertEquals(
                expected = true,
                actual = trackedEvents.first().second[AnalyticsParams.IS_RESUME],
            )
            assertEquals(
                expected = 1,
                actual = permissionRequester.requestCount,
            )
        }

    @Test
    fun `GIVEN a downloaded version WHEN updating THEN marks it as downloading and downloads it again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnUpdate(OTHER_ID))

            // Then
            assertEquals(
                expected = DownloadStatus.IN_PROGRESS,
                actual = bibleVersionDao.versions[OTHER_ID]?.status,
            )
            assertEquals(
                expected = listOf("download $OTHER_ID"),
                actual = downloaderFacade.calls,
            )
            assertEquals(
                expected = 1,
                actual = permissionRequester.requestCount,
            )
        }

    @Test
    fun `GIVEN the version list WHEN deleting THEN opens the delete version confirmation`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(BibleVersionUiEvent.OnDelete(OTHER_ID))

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Navigate(DeleteVersionNavRoute(OTHER_ID))),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN another version not selected WHEN selecting it THEN selects it and tracks the selection`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnSelect(OTHER_ID))

            // Then
            assertEquals(
                expected = listOf(OTHER_ID),
                actual = bibleRepository.selectedVersionIds,
            )
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_SELECTED to mapOf<String, Any>(
                        AnalyticsParams.VERSION_ID to OTHER_ID,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN a selected version WHEN selecting it again THEN does not track it again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(BibleVersionUiEvent.OnSelect(SELECTED_ID))

        // Then
        assertEquals(
            expected = listOf(SELECTED_ID),
            actual = bibleRepository.selectedVersionIds,
        )
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a version waiting WHEN selecting the current one THEN keeps it for the account and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            bibleRepository.syncedVersionId.value = OTHER_ID

            // When
            viewModel.onEvent(BibleVersionUiEvent.OnSelect(SELECTED_ID))

            // Then
            assertEquals(
                expected = listOf(SELECTED_ID),
                actual = bibleRepository.selectedVersionIds,
            )
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.BIBLE_VERSION_SELECTED to mapOf<String, Any>(
                        AnalyticsParams.VERSION_ID to SELECTED_ID,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN the version list WHEN dismissing THEN goes back`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(BibleVersionUiEvent.OnDismiss)

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN the version list WHEN retrying THEN loads the bible versions again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(BibleVersionUiEvent.TryToDownloadBibleVersionsAgain)

        // Then
        assertEquals(
            expected = 1,
            actual = initializeCalls,
        )
    }

    @Test
    fun `GIVEN two versions WHEN watching the state THEN delivers the versions grouped by language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedStates = mutableListOf<BibleVersionsUiState>()

            // When
            viewModel.stateWatcher.observe { watchedStates += it }

            // Then
            assertEquals(
                expected = BibleVersionsUiState.Success(
                    groups = listOf(
                        BibleVersionGroupUiModel(
                            language = Language.PORTUGUESE_BRAZIL,
                            versions = listOf(selectedVersion, otherVersion),
                        ),
                    ),
                    searchQuery = "",
                    searchCorrection = null,
                    filterOptions = listOf(
                        FilterOptionModel(
                            type = BibleVersionFilterType.Downloaded,
                            isSelected = false,
                        ),
                        FilterOptionModel(
                            type = BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL),
                            isSelected = false,
                        ),
                    ),
                    isFilterMenuVisible = false,
                    isSyncEnabled = true,
                    isLoggedIn = true,
                ),
                actual = watchedStates.last(),
            )
        }

    @Test
    fun `GIVEN the sync on WHEN turning it off THEN stores the choice shows it and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isSyncEnabled = true)

            // When
            viewModel.onEvent(BibleVersionUiEvent.SyncToggleClicked(isNewValueOn = false))

            // Then
            assertEquals(
                expected = listOf(false),
                actual = syncChoices,
            )
            assertFalse(assertIs<BibleVersionsUiState.Success>(states.last()).isSyncEnabled)
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.SETTING_SYNC_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.SETTING to "bible_version",
                        AnalyticsParams.IS_ENABLED to false,
                    ),
                ),
                actual = trackedEvents,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the sync off WHEN turning it on THEN stores the choice shows it and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isSyncEnabled = false)

            // When
            viewModel.onEvent(BibleVersionUiEvent.SyncToggleClicked(isNewValueOn = true))

            // Then
            assertEquals(
                expected = listOf(true),
                actual = syncChoices,
            )
            assertTrue(assertIs<BibleVersionsUiState.Success>(states.last()).isSyncEnabled)
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.SETTING_SYNC_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.SETTING to "bible_version",
                        AnalyticsParams.IS_ENABLED to true,
                    ),
                ),
                actual = trackedEvents,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a logged out user WHEN tapping the blocked sync THEN opens the login warning and stores nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isLoggedIn = false)

            // When
            viewModel.onEvent(BibleVersionUiEvent.SyncToggleBlockedClicked)

            // Then
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        LoginWarningNavRoute(LoginWarningReason.Preferences.BibleVersion.key),
                    ),
                ),
                actual = commands,
            )
            assertEquals(
                expected = listOf(
                    AnalyticsEventNames.SYNC_TOGGLE_BLOCKED_CLICKED to mapOf<String, Any>(
                        AnalyticsParams.SOURCE to "bible_version",
                    ),
                ),
                actual = trackedEvents,
            )
            assertTrue(syncChoices.isEmpty())
        }

    @Test
    fun `GIVEN the screen open logged out WHEN logging in THEN the state follows the account`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(isLoggedIn = false)

            // When
            authenticatedUserId.value = USER_ID

            // Then
            assertEquals(
                expected = listOf(false, true),
                actual = states.filterIsInstance<BibleVersionsUiState.Success>().map { it.isLoggedIn },
            )
        }

    private fun TestScope.prepareScenario(
        isSyncEnabled: Boolean = true,
        isLoggedIn: Boolean = true,
    ) {
        authenticatedUserId = MutableStateFlow(USER_ID.takeIf { isLoggedIn })
        downloaderFacade = FakeBibleVersionDownloaderFacade()
        bibleRepository = FakeBibleRepository(
            bibles = listOf(selectedVersion, otherVersion),
            selectedVersionId = "ACF",
        )
        bibleRepository.isSyncEnabled.value = isSyncEnabled
        permissionRequester = RecordingNotificationPermissionRequester()
        bibleVersionDao = InMemoryBibleVersionDao(
            listOf(
                BibleVersionEntity(
                    id = OTHER_ID,
                    status = DownloadStatus.DONE,
                    totalChapters = 1189,
                    contentVersion = "",
                ),
            ),
        )
        syncChoices = mutableListOf()
        trackedEvents = mutableListOf()
        commands = mutableListOf()
        states = mutableListOf()
        initializeCalls = 0
        val navigator = Navigator()
        val trackEvent: (String, Map<String, Any>) -> Unit = { name, params -> trackedEvents += name to params }
        viewModel = BibleVersionViewModel(
            setSelectedVersion = SetSelectedVersionUseCase(bibleRepository),
            setSyncEnabled = { isEnabled ->
                syncChoices += isEnabled
                bibleRepository.updateSyncEnabled(isEnabled)
            },
            downloaderFacade = downloaderFacade,
            initializeBibleVersions = { initializeCalls++ },
            updateBibleVersion = UpdateBibleVersionUseCase(
                deleteBibleVersionDownload = DeleteBibleVersionDownloadUseCase(
                    bibleVersionDao = bibleVersionDao,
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
            trackEvent = trackEvent,
            uiStateFactory = BibleVersionsUiStateFactory(
                getBibleVersions = GetBibleVersionsByLanguageUseCase(
                    repository = bibleRepository,
                    getAppLanguageFlow = { flowOf(Language.PORTUGUESE_BRAZIL) },
                ),
                matcher = BibleVersionMatcher(MatchNamesUseCase()),
                observeSyncEnabled = { bibleRepository.isSyncEnabled },
                observeAuthenticatedUserId = { authenticatedUserId },
                observeBibleVersionsFailure = { flowOf(null) },
            ),
        )
        backgroundScope.launch { navigator.commands.collect { commands += it } }
        backgroundScope.launch { viewModel.uiState.collect { states += it } }
    }

    private companion object {
        const val SELECTED_ID = "ACF"
        const val OTHER_ID = "NVI"
        const val USER_ID = "user"
    }
}
