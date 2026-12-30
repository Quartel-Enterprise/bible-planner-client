package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class RequestUpdatePromptIfNeededUseCaseTest {
    private val availableUpdate = UpdateAvailability.Available(versionName = "2.0.0")
    private var shownAvailability: UpdateAvailability.Pending? = null
    private var shownSource: String? = null
    private var promptCount = 0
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
    fun `GIVEN a request that ended WHEN requesting again THEN checks again`() = runTest {
        // Given
        prepareScenario(
            availability = availableUpdate,
            isPromptDue = true,
        )
        useCase()

        // When
        useCase()

        // Then
        assertEquals(2, promptCount)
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
        useCase = RequestUpdatePromptIfNeededUseCase(
            checkForUpdate = checkForUpdate,
            isUpdatePromptDue = { isPromptDue },
            showUpdatePrompt = ::onShowUpdatePrompt,
        )
    }
}
