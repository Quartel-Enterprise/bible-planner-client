package com.quare.bibleplanner.feature.syncstatus.presentation.viewmodel

import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.feature.syncstatus.presentation.model.SyncStatusPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncStatusViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val showDelay = 1.seconds
    private val allSetDuration = 2.seconds
    private val failedDuration = 5.seconds
    private val justBefore = 1.milliseconds
    private val longAfter = 1.seconds

    private lateinit var viewModel: SyncStatusViewModel
    private lateinit var memory: SyncStatusMemory
    private lateinit var status: MutableStateFlow<InitialSyncStatus>
    private lateinit var phases: MutableList<SyncStatusPhase>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN no sync running WHEN the ViewModel starts THEN the note is hidden`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val phase = viewModel.uiState.value.phase

        // Then
        assertEquals(SyncStatusPhase.HIDDEN, phase)
    }

    @Test
    fun `GIVEN the first sync started WHEN less than a second passes THEN the note stays hidden`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(showDelay - justBefore)

            // Then
            assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN the first sync started WHEN it lasts a second THEN shows the bringing data note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(showDelay)

            // Then
            assertEquals(SyncStatusPhase.BRINGING_DATA, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a quick first sync WHEN it completes before a second THEN never shows any note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(showDelay - justBefore)

            // When
            status.value = InitialSyncStatus.COMPLETED
            advance(showDelay + allSetDuration + longAfter)

            // Then
            assertEquals(listOf(SyncStatusPhase.HIDDEN), phases)
        }

    @Test
    fun `GIVEN the bringing data note showing WHEN the sync completes THEN says all set`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()

        // When
        status.value = InitialSyncStatus.COMPLETED

        // Then
        assertEquals(SyncStatusPhase.ALL_SET, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN all set showing WHEN almost two seconds pass THEN still says all set`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()
        status.value = InitialSyncStatus.COMPLETED

        // When
        advance(allSetDuration - justBefore)

        // Then
        assertEquals(SyncStatusPhase.ALL_SET, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN all set showing WHEN two seconds pass THEN hides the note`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()
        status.value = InitialSyncStatus.COMPLETED

        // When
        advance(allSetDuration)

        // Then
        assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN the bringing data note showing WHEN the sync fails THEN shows the failure note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            showBringingDataNote()

            // When
            status.value = InitialSyncStatus.FAILED

            // Then
            assertEquals(SyncStatusPhase.FAILED, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a sync that failed before the note showed WHEN it fails THEN shows the failure note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(showDelay - justBefore)

            // When
            status.value = InitialSyncStatus.FAILED

            // Then
            assertEquals(SyncStatusPhase.FAILED, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN the failure note showing WHEN almost five seconds pass THEN still shows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()
        status.value = InitialSyncStatus.FAILED

        // When
        advance(failedDuration - justBefore)

        // Then
        assertEquals(SyncStatusPhase.FAILED, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN the failure note showing WHEN five seconds pass THEN hides it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()
        status.value = InitialSyncStatus.FAILED

        // When
        advance(failedDuration)

        // Then
        assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN a failure already reported WHEN a retry fails again THEN does not show the failure note again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            reportFailure()
            status.value = InitialSyncStatus.BRINGING_DATA
            phases.clear()

            // When
            status.value = InitialSyncStatus.FAILED
            advance(failedDuration + longAfter)

            // Then
            assertFalse(SyncStatusPhase.FAILED in phases)
            assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a failure note cut short by a queued retry WHEN the retry fails too THEN shows the failure note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            status.value = InitialSyncStatus.BRINGING_DATA
            status.value = InitialSyncStatus.FAILED
            runCurrent()
            status.value = InitialSyncStatus.BRINGING_DATA
            runCurrent()

            // When
            status.value = InitialSyncStatus.FAILED
            runCurrent()

            // Then
            assertEquals(SyncStatusPhase.FAILED, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a failure already reported WHEN a new ViewModel starts on it THEN does not show it again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            reportFailure()

            // When
            val recreated = SyncStatusViewModel(
                observeInitialSyncStatus = { status },
                memory = memory,
            )
            advance(failedDuration + longAfter)

            // Then
            assertEquals(SyncStatusPhase.HIDDEN, recreated.uiState.value.phase)
        }

    @Test
    fun `GIVEN a retry showing the bringing data note WHEN it fails again THEN hides the note at once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            reportFailure()
            showBringingDataNote()

            // When
            status.value = InitialSyncStatus.FAILED

            // Then
            assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a failure already reported WHEN a retry starts THEN waits a second before showing the note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            reportFailure()

            // When
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(showDelay - justBefore)

            // Then
            assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a failure already reported WHEN a retry lasts a second THEN shows the bringing data note again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            reportFailure()

            // When
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(showDelay)

            // Then
            assertEquals(SyncStatusPhase.BRINGING_DATA, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a failure reported and a sign out WHEN the next sign-in fails THEN shows the failure note again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            reportFailure()
            status.value = InitialSyncStatus.IDLE
            status.value = InitialSyncStatus.BRINGING_DATA

            // When
            status.value = InitialSyncStatus.FAILED

            // Then
            assertEquals(SyncStatusPhase.FAILED, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN the bringing data note showing WHEN signing out THEN hides it at once`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()

        // When
        status.value = InitialSyncStatus.IDLE

        // Then
        assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN a sync waiting to show the note WHEN signing out THEN never shows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        status.value = InitialSyncStatus.BRINGING_DATA
        advance(showDelay - justBefore)

        // When
        status.value = InitialSyncStatus.IDLE
        advance(showDelay + longAfter)

        // Then
        assertEquals(listOf(SyncStatusPhase.HIDDEN), phases)
    }

    @Test
    fun `GIVEN all set showing WHEN signing out THEN hides it at once`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()
        status.value = InitialSyncStatus.COMPLETED

        // When
        status.value = InitialSyncStatus.IDLE

        // Then
        assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN the failure note showing WHEN signing out THEN hides it at once`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        showBringingDataNote()
        status.value = InitialSyncStatus.FAILED

        // When
        status.value = InitialSyncStatus.IDLE

        // Then
        assertEquals(SyncStatusPhase.HIDDEN, viewModel.uiState.value.phase)
    }

    @Test
    fun `GIVEN the failure note showing WHEN a retry starts THEN the bringing data note replaces it for good`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            showBringingDataNote()
            status.value = InitialSyncStatus.FAILED
            advance(failedDuration - longAfter)

            // When
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(failedDuration + showDelay)

            // Then
            assertEquals(SyncStatusPhase.BRINGING_DATA, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN a failure before any progress WHEN a retry lasts a second THEN shows the bringing data note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            status.value = InitialSyncStatus.BRINGING_DATA
            status.value = InitialSyncStatus.FAILED
            advance(justBefore)

            // When
            status.value = InitialSyncStatus.BRINGING_DATA
            advance(showDelay)

            // Then
            assertEquals(SyncStatusPhase.BRINGING_DATA, viewModel.uiState.value.phase)
        }

    @Test
    fun `GIVEN the first sync already completed WHEN the ViewModel starts THEN never shows any note`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(initialStatus = InitialSyncStatus.COMPLETED)

            // When
            advance(allSetDuration + longAfter)

            // Then
            assertEquals(listOf(SyncStatusPhase.HIDDEN), phases)
        }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private fun TestScope.showBringingDataNote() {
        status.value = InitialSyncStatus.BRINGING_DATA
        advance(showDelay)
    }

    private fun TestScope.reportFailure() {
        status.value = InitialSyncStatus.BRINGING_DATA
        status.value = InitialSyncStatus.FAILED
        advance(failedDuration)
    }

    private fun TestScope.prepareScenario(initialStatus: InitialSyncStatus = InitialSyncStatus.IDLE) {
        status = MutableStateFlow(initialStatus)
        memory = SyncStatusMemory()
        viewModel = SyncStatusViewModel(
            observeInitialSyncStatus = { status },
            memory = memory,
        )
        phases = mutableListOf()
        backgroundScope.launch { viewModel.uiState.collect { phases += it.phase } }
    }
}
