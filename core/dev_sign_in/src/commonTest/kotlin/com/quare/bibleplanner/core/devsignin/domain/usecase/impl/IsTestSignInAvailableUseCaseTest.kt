package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsTestSignInAvailableUseCaseTest {
    private lateinit var useCase: IsTestSignInAvailableUseCase

    @Test
    fun `GIVEN a debug build with the secret WHEN asking THEN the test sign-in is available`() {
        // Given
        prepareScenario(
            isDebugBuild = true,
            secret = SECRET,
        )

        // When
        val isAvailable = useCase()

        // Then
        assertTrue(isAvailable)
    }

    @Test
    fun `GIVEN a release build with the secret WHEN asking THEN the test sign-in is not available`() {
        // Given
        prepareScenario(
            isDebugBuild = false,
            secret = SECRET,
        )

        // When
        val isAvailable = useCase()

        // Then
        assertFalse(isAvailable)
    }

    @Test
    fun `GIVEN a debug build with an empty secret WHEN asking THEN the test sign-in is not available`() {
        // Given
        prepareScenario(
            isDebugBuild = true,
            secret = "",
        )

        // When
        val isAvailable = useCase()

        // Then
        assertFalse(isAvailable)
    }

    @Test
    fun `GIVEN a debug build with a secret of spaces WHEN asking THEN the test sign-in is not available`() {
        // Given
        prepareScenario(
            isDebugBuild = true,
            secret = " \t\n",
        )

        // When
        val isAvailable = useCase()

        // Then
        assertFalse(isAvailable)
    }

    @Test
    fun `GIVEN a release build without the secret WHEN asking THEN the test sign-in is not available`() {
        // Given
        prepareScenario(
            isDebugBuild = false,
            secret = "",
        )

        // When
        val isAvailable = useCase()

        // Then
        assertFalse(isAvailable)
    }

    private fun prepareScenario(
        isDebugBuild: Boolean,
        secret: String,
    ) {
        useCase = IsTestSignInAvailableUseCase(
            isDebugBuild = { isDebugBuild },
            secretProvider = { secret },
        )
    }

    private companion object {
        const val SECRET = "dev-secret"
    }
}
