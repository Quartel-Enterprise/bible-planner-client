package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateDownloadState
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class InstallUpdateInBackgroundUseCaseTest {
    private val hasLeftApp = MutableStateFlow(false)
    private val downloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    private var isListening = false
    private var installCount = 0
    private lateinit var useCase: InstallUpdateInBackgroundUseCase

    @Test
    fun `GIVEN the download ended in the app WHEN the person stays in it THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()

        // When
        changeDownloadState(UpdateDownloadState.Downloaded)

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN the download ended in the app WHEN the person leaves THEN installs once`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloaded)

        // When
        leaveApp()

        // Then
        assertEquals(1, installCount)
    }

    @Test
    fun `GIVEN the person left during the download WHEN it ends THEN installs once`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloading(progress = 40))
        leaveApp()

        // When
        changeDownloadState(UpdateDownloadState.Downloaded)

        // Then
        assertEquals(1, installCount)
    }

    @Test
    fun `GIVEN the person came back before the download ended WHEN it ends THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloading(progress = 40))
        leaveApp()
        returnToApp()

        // When
        changeDownloadState(UpdateDownloadState.Downloaded)

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN a download in progress WHEN the person leaves and it advances THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloading(progress = 40))

        // When
        leaveApp()
        changeDownloadState(UpdateDownloadState.Downloading(progress = 100))

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN a failed download WHEN the person leaves THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Failed)

        // When
        leaveApp()

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN no downloaded update WHEN the person leaves and returns repeatedly THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()

        // When
        repeat(3) {
            leaveApp()
            returnToApp()
        }

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN a downloaded update and audio in progress WHEN the person leaves THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloaded)
        isListening = true

        // When
        leaveApp()

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN the person is out with audio in progress WHEN the download ends THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloading(progress = 40))
        isListening = true
        leaveApp()

        // When
        changeDownloadState(UpdateDownloadState.Downloaded)

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN an install skipped by audio WHEN the audio stops while still out THEN does not install`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloaded)
        isListening = true
        leaveApp()

        // When
        isListening = false
        runCurrent()

        // Then
        assertEquals(0, installCount)
    }

    @Test
    fun `GIVEN an install skipped by audio that stopped WHEN the person leaves again THEN installs`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloaded)
        isListening = true
        leaveApp()
        isListening = false
        returnToApp()

        // When
        leaveApp()

        // Then
        assertEquals(1, installCount)
    }

    @Test
    fun `GIVEN an install that did not go through WHEN the person returns THEN does not install in the app`() =
        runTest {
            // Given
            prepareScenario()
            startObserving()
            changeDownloadState(UpdateDownloadState.Downloaded)
            leaveApp()

            // When
            returnToApp()

            // Then
            assertEquals(1, installCount)
        }

    @Test
    fun `GIVEN an install that did not go through WHEN the person leaves again THEN tries again`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloaded)
        leaveApp()
        returnToApp()

        // When
        leaveApp()

        // Then
        assertEquals(2, installCount)
    }

    @Test
    fun `GIVEN a second screen that asked for it too WHEN the person leaves THEN installs once`() = runTest {
        // Given
        prepareScenario()
        startObserving()
        startObserving()
        changeDownloadState(UpdateDownloadState.Downloaded)

        // When
        leaveApp()

        // Then
        assertEquals(1, installCount)
    }

    private fun TestScope.startObserving() {
        useCase()
        runCurrent()
    }

    private fun TestScope.leaveApp() {
        hasLeftApp.value = true
        runCurrent()
    }

    private fun TestScope.returnToApp() {
        hasLeftApp.value = false
        runCurrent()
    }

    private fun TestScope.changeDownloadState(state: UpdateDownloadState) {
        downloadState.value = state
        runCurrent()
    }

    private fun TestScope.prepareScenario() {
        useCase = InstallUpdateInBackgroundUseCase(
            observeHasLeftApp = { hasLeftApp },
            observeUpdateDownloadState = { downloadState },
            isBackgroundWorkInProgress = { isListening },
            installDownloadedUpdate = { installCount++ },
            applicationScope = ApplicationScope(backgroundScope),
        )
    }
}
