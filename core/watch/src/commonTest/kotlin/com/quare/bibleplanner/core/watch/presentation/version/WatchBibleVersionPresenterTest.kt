package com.quare.bibleplanner.core.watch.presentation.version

import com.quare.bibleplanner.core.books.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.books.testing.bibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.fake.ScheduledSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The app is in Portuguese and this device reads in ACF. The screen's scope runs what is launched right away, as the
 * main dispatcher of a real screen does.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchBibleVersionPresenterTest {
    private val storedBibles = listOf(
        bibleModel(
            id = "RVR",
            language = Language.SPANISH,
        ),
        bibleModel(
            id = VERSION_ID,
            isSelected = true,
        ),
        bibleModel(
            id = "WEB",
            language = Language.ENGLISH,
        ),
        bibleModel(
            id = OTHER_VERSION_ID,
            downloadStatus = DownloadStatusModel.NotStarted,
        ),
    )
    private val storedGroups = listOf(
        WatchBibleVersionGroupModel(
            language = Language.PORTUGUESE_BRAZIL,
            versions = listOf(
                version(
                    id = VERSION_ID,
                    isSelected = true,
                ),
                version(OTHER_VERSION_ID),
            ),
        ),
        WatchBibleVersionGroupModel(
            language = Language.ENGLISH,
            versions = listOf(version("WEB")),
        ),
        WatchBibleVersionGroupModel(
            language = Language.SPANISH,
            versions = listOf(version("RVR")),
        ),
    )

    private val listArrivalTime = 2.seconds
    private var storedBiblesDelay = Duration.ZERO
    private lateinit var bibleRepository: FakeBibleRepository
    private lateinit var isOnline: MutableStateFlow<Boolean>
    private lateinit var isServerAnswering: MutableStateFlow<Boolean>
    private lateinit var isStorageAnswering: MutableStateFlow<Boolean>
    private var isServerFailing = false
    private var downloads = 0
    private var isStorageFailing = false
    private lateinit var scheduledSyncs: MutableList<ScheduledSync>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var screenScope: CoroutineScope
    private lateinit var presenter: WatchBibleVersionPresenter
    private lateinit var actions: List<WatchBibleVersionUiAction>

    @Test
    fun `GIVEN versions in three languages WHEN opening THEN groups them with the language of the app first`() =
        runTest {
            // Given
            prepareScenario()

            // When
            runCurrent()

            // Then
            assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
        }

    @Test
    fun `GIVEN an account that keeps a version per device WHEN opening THEN shows the sync off`() = runTest {
        // Given
        prepareScenario(isSyncEnabled = false)

        // When
        runCurrent()

        // Then
        assertEquals(loaded(isSyncEnabled = false), presenter.uiState.value)
    }

    @Test
    fun `GIVEN a list already on the watch WHEN opening offline THEN shows it`() = runTest {
        // Given
        prepareScenario(isOnline = false)

        // When
        runCurrent()

        // Then
        assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
    }

    @Test
    fun `GIVEN a list already on the watch WHEN opening the screen THEN does not download it again`() = runTest {
        // Given
        prepareScenario()

        // When
        awaitList()

        // Then
        assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
        assertEquals(0, downloads)
    }

    @Test
    fun `GIVEN the sync already on WHEN turning it on again THEN schedules no sync`() = runTest {
        // Given
        prepareScenario()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnSyncToggle(isNewValueOn = true))
        runCurrent()

        // Then
        assertTrue(scheduledSyncs.isEmpty())
    }

    @Test
    fun `GIVEN no list on the watch WHEN storing the download throws THEN shows the failure`() = runTest {
        // Given
        prepareScenario(hasList = false)
        isStorageFailing = true

        // When
        isServerAnswering.value = true
        awaitList()

        // Then
        assertEquals(WatchBibleVersionUiState.Failed, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a version nobody downloaded WHEN picking it THEN sets it and then schedules a sync`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnVersionClick(OTHER_VERSION_ID))
        runCurrent()

        // Then
        assertEquals(listOf(OTHER_VERSION_ID), bibleRepository.selectedVersionIds)
        assertEquals(listOf(otherVersionSync()), scheduledSyncs)
    }

    @Test
    fun `GIVEN the versions on screen WHEN picking another THEN tracks it once and closes`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnVersionClick(OTHER_VERSION_ID))
        runCurrent()

        // Then
        assertEquals(listOf(otherVersionEvent()), trackedEvents)
        assertEquals(listOf<WatchBibleVersionUiAction>(WatchBibleVersionUiAction.Close), actions)
    }

    @Test
    fun `GIVEN the versions on screen WHEN picking the one in use THEN only closes`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnVersionClick(VERSION_ID))
        runCurrent()

        // Then
        assertEquals(listOf<WatchBibleVersionUiAction>(WatchBibleVersionUiAction.Close), actions)
        assertEquals(VERSION_ID, bibleRepository.selectedVersionId.value)
        assertTrue(trackedEvents.isEmpty())
        assertTrue(scheduledSyncs.isEmpty())
    }

    @Test
    fun `GIVEN a pick still being stored WHEN the screen is swiped away THEN keeps it with its event and its sync`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            isStorageAnswering.value = false
            presenter.onEvent(WatchBibleVersionUiEvent.OnVersionClick(OTHER_VERSION_ID))

            // When
            screenScope.cancel()
            isStorageAnswering.value = true
            runCurrent()

            // Then
            assertEquals(OTHER_VERSION_ID, bibleRepository.selectedVersionId.value)
            assertEquals(listOf(otherVersionEvent()), trackedEvents)
            assertEquals(listOf(otherVersionSync()), scheduledSyncs)
        }

    @Test
    fun `GIVEN the sync on WHEN turning it off THEN stores it and then schedules a sync`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnSyncToggle(isNewValueOn = false))
        runCurrent()

        // Then
        assertEquals(loaded(isSyncEnabled = false), presenter.uiState.value)
        assertEquals(listOf(toggleSync(isSyncEnabled = false)), scheduledSyncs)
    }

    @Test
    fun `GIVEN the sync off WHEN turning it on THEN stores it and then schedules a sync`() = runTest {
        // Given
        prepareScenario(isSyncEnabled = false)
        runCurrent()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnSyncToggle(isNewValueOn = true))
        runCurrent()

        // Then
        assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
        assertEquals(listOf(toggleSync(isSyncEnabled = true)), scheduledSyncs)
    }

    @Test
    fun `GIVEN the versions on screen WHEN toggling the sync THEN tracks it once and stays open`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnSyncToggle(isNewValueOn = false))
        runCurrent()

        // Then
        assertEquals(listOf(syncToggledEvent()), trackedEvents)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a sync choice still being stored WHEN the screen is swiped away THEN keeps it and schedules a sync`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()
            isStorageAnswering.value = false
            presenter.onEvent(WatchBibleVersionUiEvent.OnSyncToggle(isNewValueOn = false))

            // When
            screenScope.cancel()
            isStorageAnswering.value = true
            runCurrent()

            // Then
            assertEquals(listOf(toggleSync(isSyncEnabled = false)), scheduledSyncs)
            assertEquals(listOf(syncToggledEvent()), trackedEvents)
        }

    @Test
    fun `GIVEN no list on the watch WHEN it is being downloaded THEN shows it loading`() = runTest {
        // Given
        prepareScenario(hasList = false)

        // When
        runCurrent()

        // Then
        assertEquals(WatchBibleVersionUiState.Loading, presenter.uiState.value)
    }

    @Test
    fun `GIVEN no list on the watch WHEN its download ends THEN shows the versions`() = runTest {
        // Given
        prepareScenario(hasList = false)
        runCurrent()

        // When
        isServerAnswering.value = true
        runCurrent()

        // Then
        assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
    }

    @Test
    fun `GIVEN no list on the watch WHEN its download ends before it is stored THEN keeps loading until it is`() =
        runTest {
            // Given
            prepareScenario(hasList = false)
            storedBiblesDelay = 300.milliseconds

            // When
            isServerAnswering.value = true
            runCurrent()
            val stateBefore = presenter.uiState.value
            awaitList()

            // Then
            assertEquals(WatchBibleVersionUiState.Loading, stateBefore)
            assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
        }

    @Test
    fun `GIVEN no list on the watch WHEN opening offline THEN says there is no connection`() = runTest {
        // Given
        prepareScenario(
            hasList = false,
            isOnline = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(WatchBibleVersionUiState.NoConnection, presenter.uiState.value)
    }

    @Test
    fun `GIVEN no list on the watch WHEN its download fails THEN shows the failure`() = runTest {
        // Given
        prepareScenario(
            hasList = false,
            isServerFailing = true,
        )

        // When
        isServerAnswering.value = true
        awaitList()

        // Then
        assertEquals(WatchBibleVersionUiState.Failed, presenter.uiState.value)
    }

    @Test
    fun `GIVEN the list downloading WHEN the connection drops THEN says there is no connection`() = runTest {
        // Given
        prepareScenario(hasList = false)
        runCurrent()

        // When
        isOnline.value = false
        runCurrent()

        // Then
        assertEquals(WatchBibleVersionUiState.NoConnection, presenter.uiState.value)
    }

    @Test
    fun `GIVEN no list and no connection WHEN the connection returns THEN downloads it by itself`() = runTest {
        // Given
        prepareScenario(
            hasList = false,
            isOnline = false,
        )
        isServerAnswering.value = true
        runCurrent()

        // When
        isOnline.value = true
        runCurrent()

        // Then
        assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a failed download WHEN trying again THEN shows it loading and tracks the tap once`() = runTest {
        // Given
        prepareFailedDownload()
        isServerAnswering.value = false

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(WatchBibleVersionUiState.Loading, presenter.uiState.value)
        assertEquals(2, downloads)
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                "bible_version_download_retry_clicked" to mapOf("source" to "watch_bible_version"),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a failed download WHEN trying again works THEN shows the versions`() = runTest {
        // Given
        prepareFailedDownload()
        isServerFailing = false

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(loaded(isSyncEnabled = true), presenter.uiState.value)
    }

    @Test
    fun `GIVEN a failed download WHEN trying again fails too THEN shows the failure`() = runTest {
        // Given
        prepareFailedDownload()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnRetryClick)
        awaitList()

        // Then
        assertEquals(2, downloads)
        assertEquals(WatchBibleVersionUiState.Failed, presenter.uiState.value)
    }

    @Test
    fun `GIVEN no list and no connection WHEN trying again THEN still says there is no connection`() = runTest {
        // Given
        prepareScenario(
            hasList = false,
            isOnline = false,
        )
        isServerAnswering.value = true
        runCurrent()

        // When
        presenter.onEvent(WatchBibleVersionUiEvent.OnRetryClick)
        awaitList()

        // Then
        assertEquals(WatchBibleVersionUiState.NoConnection, presenter.uiState.value)
    }

    @Test
    fun `GIVEN a second try downloading WHEN the connection drops and it fails THEN says there is no connection`() =
        runTest {
            // Given
            prepareFailedDownload()
            isServerAnswering.value = false
            presenter.onEvent(WatchBibleVersionUiEvent.OnRetryClick)
            runCurrent()

            // When
            isOnline.value = false
            runCurrent()
            isServerAnswering.value = true
            awaitList()

            // Then
            assertEquals(WatchBibleVersionUiState.NoConnection, presenter.uiState.value)
        }

    private fun loaded(isSyncEnabled: Boolean): WatchBibleVersionUiState = WatchBibleVersionUiState.Loaded(
        groups = storedGroups,
        isSyncEnabled = isSyncEnabled,
    )

    private fun version(
        id: String,
        isSelected: Boolean = false,
    ): WatchBibleVersionModel = WatchBibleVersionModel(
        id = id,
        name = "Version $id",
        isSelected = isSelected,
    )

    private fun otherVersionEvent(): Pair<String, Map<String, Any>> = "bible_version_selected" to mapOf(
        "version_id" to OTHER_VERSION_ID,
        "source" to "watch_bible_version",
    )

    private fun syncToggledEvent(): Pair<String, Map<String, Any>> = "setting_sync_toggled" to mapOf(
        "setting" to "bible_version",
        "is_enabled" to false,
        "source" to "watch_bible_version",
    )

    private fun otherVersionSync(): ScheduledSync = ScheduledSync(
        versionId = OTHER_VERSION_ID,
        isSyncEnabled = true,
    )

    private fun toggleSync(isSyncEnabled: Boolean): ScheduledSync = ScheduledSync(
        versionId = VERSION_ID,
        isSyncEnabled = isSyncEnabled,
    )

    private fun TestScope.prepareFailedDownload() {
        prepareScenario(
            hasList = false,
            isServerFailing = true,
        )
        isServerAnswering.value = true
        awaitList()
    }

    // A downloaded list reaches the screen a moment after its download ends.
    private fun TestScope.awaitList() {
        advanceTimeBy(listArrivalTime)
        runCurrent()
    }

    private suspend fun downloadList() {
        downloads++
        isServerAnswering.first { isAnswering -> isAnswering }
        if (isStorageFailing) error("The database is full")
        if (isOnline.value && !isServerFailing) {
            screenScope.launch {
                delay(storedBiblesDelay)
                bibleRepository.bibles.value = storedBibles
            }
        }
    }

    private suspend fun awaitStorage() {
        isStorageAnswering.first { isAnswering -> isAnswering }
    }

    // Without a list, the server only answers once isServerAnswering turns true.
    private fun TestScope.prepareScenario(
        hasList: Boolean = true,
        isOnline: Boolean = true,
        isServerFailing: Boolean = false,
        isSyncEnabled: Boolean = true,
    ) {
        bibleRepository = FakeBibleRepository(
            bibles = if (hasList) storedBibles else emptyList(),
            selectedVersionId = VERSION_ID,
        )
        bibleRepository.isSyncEnabled.value = isSyncEnabled
        this@WatchBibleVersionPresenterTest.isOnline = MutableStateFlow(isOnline)
        this@WatchBibleVersionPresenterTest.isServerFailing = isServerFailing
        isServerAnswering = MutableStateFlow(hasList)
        isStorageAnswering = MutableStateFlow(true)
        downloads = 0
        scheduledSyncs = mutableListOf()
        trackedEvents = mutableListOf()
        screenScope = CoroutineScope(
            backgroundScope.coroutineContext +
                SupervisorJob(backgroundScope.coroutineContext.job) +
                UnconfinedTestDispatcher(testScheduler),
        )
        presenter = WatchBibleVersionPresenter(
            coroutineScope = screenScope,
            getBibleVersionsByLanguage = GetBibleVersionsByLanguageUseCase(
                repository = bibleRepository,
                getAppLanguageFlow = { flowOf(Language.PORTUGUESE_BRAZIL) },
            ),
            observeSyncEnabled = bibleRepository::observeSyncEnabled,
            setSyncEnabled = { isEnabled ->
                awaitStorage()
                bibleRepository.updateSyncEnabled(isEnabled)
            },
            setSelectedVersion = { versionId ->
                awaitStorage()
                bibleRepository.updateSelectedVersionId(versionId)
            },
            initializeBibleVersions = ::downloadList,
            scheduleWatchSync = {
                scheduledSyncs += ScheduledSync(
                    versionId = bibleRepository.selectedVersionId.value,
                    isSyncEnabled = bibleRepository.isSyncEnabled.value,
                )
            },
            networkConnectivityObserver = { this@WatchBibleVersionPresenterTest.isOnline },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        actions = mutableListOf<WatchBibleVersionUiAction>().also { collected ->
            backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }

    private companion object {
        const val VERSION_ID = "ACF"
        const val OTHER_VERSION_ID = "NVI"
    }
}
