package com.quare.bibleplanner.feature.login.presentation.factory

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginUiStateFactoryTest {
    private lateinit var factory: LoginUiStateFactory

    @Test
    fun `GIVEN an apple platform WHEN creating the state THEN lists apple before google`() {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        val state = factory.create()

        // Then
        assertEquals(
            LoginUiState(
                enabledProviders = listOf(LoginProvider.APPLE, LoginProvider.GOOGLE),
                loadingProvider = null,
                testAccounts = emptyList(),
                loadingTestAccount = null,
                error = null,
                showGoogleSignInUnavailableDialog = false,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a non apple platform WHEN creating the state THEN lists google before apple`() {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val state = factory.create()

        // Then
        assertEquals(listOf(LoginProvider.GOOGLE, LoginProvider.APPLE), state.enabledProviders)
    }

    @Test
    fun `GIVEN a build with the test sign-in WHEN creating the state THEN lists the free account before the Pro one`() {
        // Given
        prepareScenario(
            platform = Platform.Android,
            isTestSignInAvailable = true,
        )

        // When
        val state = factory.create()

        // Then
        assertEquals(listOf(TestAccount.FREE, TestAccount.PRO), state.testAccounts)
    }

    @Test
    fun `GIVEN an apple build with the test sign-in WHEN creating the state THEN lists the same test accounts`() {
        // Given
        prepareScenario(
            platform = Platform.Ios,
            isTestSignInAvailable = true,
        )

        // When
        val state = factory.create()

        // Then
        assertEquals(listOf(TestAccount.FREE, TestAccount.PRO), state.testAccounts)
    }

    @Test
    fun `GIVEN a build without the test sign-in WHEN creating the state THEN lists no test account`() {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val state = factory.create()

        // Then
        assertEquals(emptyList(), state.testAccounts)
    }

    private fun prepareScenario(
        platform: Platform,
        isTestSignInAvailable: Boolean = false,
    ) {
        factory = LoginUiStateFactory(
            platform = platform,
            isTestSignInAvailable = { isTestSignInAvailable },
        )
    }
}
