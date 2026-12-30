package com.quare.bibleplanner.feature.profile.presentation.model

import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.fixture.profileUiState
import com.quare.bibleplanner.feature.profile.fixture.sampleUserProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ProfileUiStateTest {
    @Test
    fun `GIVEN a signed in account WHEN asking for the connect watch row THEN it is visible`() {
        // Given
        val uiState = profileUiState(AccountStatusModel.LoggedIn(sampleUserProfile))

        // When
        val isVisible = uiState.isConnectWatchRowVisible

        // Then
        assertTrue(isVisible)
    }

    @Test
    fun `GIVEN an account loading or signed out or in error WHEN asking for the connect watch row THEN it is hidden`() {
        // Given
        val uiStates = listOf(
            AccountStatusModel.Loading,
            AccountStatusModel.LoggedOut,
            AccountStatusModel.Error,
        ).map(::profileUiState)

        // When
        val visibleRows = uiStates.filter(ProfileUiState::isConnectWatchRowVisible)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = visibleRows,
        )
    }

    @Test
    fun `GIVEN test accounts and a signed in account WHEN asking for the debug row THEN it is visible`() {
        // Given
        val uiState = profileUiState(
            accountStatusModel = AccountStatusModel.LoggedIn(sampleUserProfile),
            isTestSignInAvailable = true,
        )

        // When
        val isVisible = uiState.isTesterToolsRowVisible

        // Then
        assertTrue(isVisible)
    }

    @Test
    fun `GIVEN test accounts and no signed in account WHEN asking for the debug row THEN it is hidden`() {
        // Given
        val uiStates = listOf(
            AccountStatusModel.Loading,
            AccountStatusModel.LoggedOut,
            AccountStatusModel.Error,
        ).map { accountStatusModel ->
            profileUiState(
                accountStatusModel = accountStatusModel,
                isTestSignInAvailable = true,
            )
        }

        // When
        val visibleRows = uiStates.filter(ProfileUiState::isTesterToolsRowVisible)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = visibleRows,
        )
    }

    @Test
    fun `GIVEN no test accounts and a signed in account WHEN asking for the debug row THEN it is hidden`() {
        // Given
        val uiState = profileUiState(AccountStatusModel.LoggedIn(sampleUserProfile))

        // When
        val isVisible = uiState.isTesterToolsRowVisible

        // Then
        assertFalse(isVisible)
    }
}
