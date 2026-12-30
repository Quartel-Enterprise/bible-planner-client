package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class RequestUpdatePromptIfNeededUseCaseTest {
    private val availableUpdate = UpdateAvailability.Available(versionName = "2.0.0")
    private var shownAvailability: UpdateAvailability.Pending? = null
    private var shownSource: String? = null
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

    private fun onShowUpdatePrompt(
        availability: UpdateAvailability.Pending,
        source: String,
    ) {
        shownAvailability = availability
        shownSource = source
    }

    private fun prepareScenario(
        availability: UpdateAvailability,
        isPromptDue: Boolean,
    ) {
        useCase = RequestUpdatePromptIfNeededUseCase(
            checkForUpdate = { availability },
            isUpdatePromptDue = { isPromptDue },
            showUpdatePrompt = ::onShowUpdatePrompt,
        )
    }
}
