package com.quare.bibleplanner.feature.profile.presentation.model

import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.fixture.profileUiState
import com.quare.bibleplanner.feature.profile.fixture.sampleUserProfile
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
