package com.quare.bibleplanner.core.mobileapp.domain.usecase.impl

import com.quare.bibleplanner.core.mobileapp.fake.FakeMobileAppCalloutRepository
import com.quare.bibleplanner.core.provider.platform.Platform
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ObserveMobileAppCalloutVisibleUseCaseTest {
    private lateinit var repository: FakeMobileAppCalloutRepository
    private lateinit var useCase: ObserveMobileAppCalloutVisibleUseCase

    @Test
    fun `GIVEN the web and no dismissal WHEN observing THEN the callout is visible`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Web,
            isDismissed = false,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertTrue(isVisible)
    }

    @Test
    fun `GIVEN a Mac and no dismissal WHEN observing THEN the callout is visible`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Desktop.MacOs,
            isDismissed = false,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertTrue(isVisible)
    }

    @Test
    fun `GIVEN Linux and no dismissal WHEN observing THEN the callout is visible`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Desktop.Linux,
            isDismissed = false,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertTrue(isVisible)
    }

    @Test
    fun `GIVEN Windows and no dismissal WHEN observing THEN the callout is visible`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Desktop.Windows,
            isDismissed = false,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertTrue(isVisible)
    }

    @Test
    fun `GIVEN the web and a dismissed callout WHEN observing THEN the callout is hidden`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Web,
            isDismissed = true,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertFalse(isVisible)
    }

    @Test
    fun `GIVEN a Mac and a dismissed callout WHEN observing THEN the callout is hidden`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Desktop.MacOs,
            isDismissed = true,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertFalse(isVisible)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `GIVEN a visible callout being observed WHEN the user dismisses it THEN the callout hides`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Web,
            isDismissed = false,
        )
        val emissions = mutableListOf<Boolean>()
        backgroundScope.launch { useCase().collect(emissions::add) }
        runCurrent()

        // When
        repository.dismiss()
        runCurrent()

        // Then
        assertEquals(listOf(true, false), emissions)
    }

    @Test
    fun `GIVEN Android and no dismissal WHEN observing THEN the callout is hidden`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Android,
            isDismissed = false,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertFalse(isVisible)
    }

    @Test
    fun `GIVEN an iPhone and no dismissal WHEN observing THEN the callout is hidden`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Ios,
            isDismissed = false,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertFalse(isVisible)
    }

    @Test
    fun `GIVEN Android and a dismissed callout WHEN observing THEN the callout is hidden`() = runTest {
        // Given
        prepareScenario(
            platform = Platform.Android,
            isDismissed = true,
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertFalse(isVisible)
    }

    private fun prepareScenario(
        platform: Platform,
        isDismissed: Boolean,
    ) {
        repository = FakeMobileAppCalloutRepository(isDismissed = isDismissed)
        useCase = ObserveMobileAppCalloutVisibleUseCase(
            repository = repository,
            platform = platform,
        )
    }
}
