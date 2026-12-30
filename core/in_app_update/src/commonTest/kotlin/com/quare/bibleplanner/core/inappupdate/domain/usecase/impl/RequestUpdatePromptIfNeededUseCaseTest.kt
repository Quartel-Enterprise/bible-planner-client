package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.date.HasCooldownElapsedUseCase
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class RequestUpdatePromptIfNeededUseCaseTest {
    private val checkInterval = 1.hours
    private val availableUpdate = UpdateAvailability.Available(versionName = "2.0.0")
    private var shownAvailability: UpdateAvailability.Pending? = null
    private var shownSource: String? = null
    private var promptCount = 0
    private var checkCount = 0
    private var now = 1_700_000_000_000L
    private val appForegroundStateHolder = AppForegroundStateHolder()
    private lateinit var useCase: RequestUpdatePromptIfNeededUseCase

    @Test
    fun `GIVEN an available update whose prompt is due WHEN requesting THEN shows it with the startup source`() =
        runTest {
            // Given
            prepareScenario(
                availability = availableUpdate,
                isPromptDue = true,
            )

            // When
            useCase()

            // Then
            assertEquals(availableUpdate, shownAvailability)
            assertEquals(UpdatePromptSource.STARTUP, shownSource)
        }

    @Test
    fun `GIVEN an available update whose prompt is not due WHEN requesting THEN shows nothing`() = runTest {
        // Given
        prepareScenario(
            availability = availableUpdate,
            isPromptDue = false,
        )

        // When
        useCase()

        // Then
        assertNull(shownAvailability)
    }

    @Test
    fun `GIVEN a downloaded update WHEN requesting THEN leaves it to be installed in the background`() = runTest {
        // Given
        prepareScenario(
            availability = UpdateAvailability.Downloaded,
            isPromptDue = true,
        )

        // When
        useCase()

        // Then
        assertNull(shownAvailability)
    }

    @Test
    fun `GIVEN no available update WHEN requesting THEN shows nothing`() = runTest {
        // Given
        prepareScenario(
            availability = UpdateAvailability.NotAvailable,
            isPromptDue = true,
        )

        // When
        useCase()

        // Then
        assertNull(shownAvailability)
    }

    @Test
    fun `GIVEN a check still under way WHEN requesting again THEN shows the prompt once`() = runTest {
        // Given
        val pendingCheck = CompletableDeferred<UpdateAvailability>()
        prepareScenario(
            checkForUpdate = { pendingCheck.await() },
            isPromptDue = true,
        )
        val firstRequest = launch { useCase() }
        runCurrent()

        // When
        val secondRequest = launch { useCase() }
        pendingCheck.complete(availableUpdate)
        joinAll(firstRequest, secondRequest)

        // Then
        assertEquals(1, promptCount)
    }

    @Test
    fun `GIVEN a request that ended WHEN requesting again an hour later THEN checks again`() = runTest {
        // Given
        prepareScenario(
            availability = availableUpdate,
            isPromptDue = true,
        )
        useCase()
        now += checkInterval.inWholeMilliseconds

        // When
        useCase()

        // Then
        assertEquals(2, promptCount)
    }

    @Test
    fun `GIVEN a check within the hour WHEN requesting again THEN does not ask the store`() = runTest {
        // Given
        prepareScenario(
            availability = availableUpdate,
            isPromptDue = true,
        )
        useCase()
        now += (checkInterval - 1.milliseconds).inWholeMilliseconds

        // When
        useCase()

        // Then
        assertEquals(1, checkCount)
        assertEquals(1, promptCount)
    }

    @Test
    fun `GIVEN no available update within the hour WHEN requesting again THEN does not ask the store`() = runTest {
        // Given
        prepareScenario(
            availability = UpdateAvailability.NotAvailable,
            isPromptDue = true,
        )
        useCase()

        // When
        useCase()

        // Then
        assertEquals(1, checkCount)
    }

    @Test
    fun `GIVEN a downloaded update within the hour WHEN requesting again THEN does not ask the store`() = runTest {
        // Given
        prepareScenario(
            availability = UpdateAvailability.Downloaded,
            isPromptDue = true,
        )
        useCase()

        // When
        useCase()

        // Then
        assertEquals(1, checkCount)
    }

    @Test
    fun `GIVEN a check that failed WHEN requesting again right away THEN asks the store and shows the prompt`() =
        runTest {
            // Given
            var availability: UpdateAvailability = UpdateAvailability.CheckFailed
            prepareScenario(
                checkForUpdate = { availability },
                isPromptDue = true,
            )
            useCase()
            availability = availableUpdate

            // When
            useCase()

            // Then
            assertEquals(2, checkCount)
            assertEquals(1, promptCount)
        }

    @Test
    fun `GIVEN a person who left the app WHEN the store answers THEN shows nothing`() = runTest {
        // Given
        val pendingCheck = CompletableDeferred<UpdateAvailability>()
        prepareScenario(
            checkForUpdate = { pendingCheck.await() },
            isPromptDue = true,
        )
        val request = launch { useCase() }
        runCurrent()
        appForegroundStateHolder.onBackgrounded()

        // When
        pendingCheck.complete(availableUpdate)
        request.join()

        // Then
        assertEquals(0, promptCount)
    }

    @Test
    fun `GIVEN an answer the person left before WHEN requesting on return THEN asks the store and shows the prompt`() =
        runTest {
            // Given
            val pendingCheck = CompletableDeferred<UpdateAvailability>()
            prepareScenario(
                checkForUpdate = { pendingCheck.await() },
                isPromptDue = true,
            )
            val firstRequest = launch { useCase() }
            runCurrent()
            appForegroundStateHolder.onBackgrounded()
            pendingCheck.complete(availableUpdate)
            firstRequest.join()
            appForegroundStateHolder.onForegrounded()

            // When
            useCase()

            // Then
            assertEquals(2, checkCount)
            assertEquals(1, promptCount)
        }

    @Test
    fun `GIVEN a person back before the store answered WHEN it answers THEN shows the prompt once`() = runTest {
        // Given
        val pendingCheck = CompletableDeferred<UpdateAvailability>()
        prepareScenario(
            checkForUpdate = { pendingCheck.await() },
            isPromptDue = true,
        )
        val firstRequest = launch { useCase() }
        runCurrent()
        appForegroundStateHolder.onBackgrounded()
        appForegroundStateHolder.onForegrounded()
        val requestOnReturn = launch { useCase() }
        runCurrent()

        // When
        pendingCheck.complete(availableUpdate)
        joinAll(firstRequest, requestOnReturn)

        // Then
        assertEquals(1, promptCount)
    }

    @Test
    fun `GIVEN a device clock set back after a check WHEN requesting again THEN asks the store`() = runTest {
        // Given
        prepareScenario(
            availability = UpdateAvailability.NotAvailable,
            isPromptDue = true,
        )
        useCase()
        now -= 1.days.inWholeMilliseconds

        // When
        useCase()

        // Then
        assertEquals(2, checkCount)
    }

    private fun onShowUpdatePrompt(
        availability: UpdateAvailability.Pending,
        source: String,
    ) {
        promptCount++
        shownAvailability = availability
        shownSource = source
    }

    private fun prepareScenario(
        availability: UpdateAvailability,
        isPromptDue: Boolean,
    ) {
        prepareScenario(
            checkForUpdate = { availability },
            isPromptDue = isPromptDue,
        )
    }

    private fun prepareScenario(
        checkForUpdate: CheckForUpdate,
        isPromptDue: Boolean,
    ) {
        appForegroundStateHolder.onForegrounded()
        useCase = RequestUpdatePromptIfNeededUseCase(
            checkForUpdate = {
                checkCount++
                checkForUpdate()
            },
            isUpdatePromptDue = { isPromptDue },
            showUpdatePrompt = ::onShowUpdatePrompt,
            appForegroundStateHolder = appForegroundStateHolder,
            currentTimestampProvider = { now },
            hasCooldownElapsed = HasCooldownElapsedUseCase { now },
        )
    }
}
