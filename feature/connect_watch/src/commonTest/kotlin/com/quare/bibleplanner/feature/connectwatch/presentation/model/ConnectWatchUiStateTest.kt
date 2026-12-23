package com.quare.bibleplanner.feature.connectwatch.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectWatchUiStateTest {
    @Test
    fun `GIVEN a full code WHEN asking each status if Connect is enabled THEN only typing and the refusals allow it`() {
        // Given
        val states = ConnectWatchStatus.entries.map { status ->
            ConnectWatchUiState(
                code = "K7M2QD",
                status = status,
            )
        }

        // When
        val enabledStatuses = states.filter(ConnectWatchUiState::isConnectEnabled).map(ConnectWatchUiState::status)

        // Then
        assertEquals(
            expected = setOf(
                ConnectWatchStatus.TYPING,
                ConnectWatchStatus.INVALID_CODE,
                ConnectWatchStatus.TOO_MANY_ATTEMPTS,
                ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL,
                ConnectWatchStatus.FAILED,
            ),
            actual = enabledStatuses.toSet(),
        )
    }

    @Test
    fun `GIVEN fewer than six characters WHEN asking each status if Connect is enabled THEN none allows it`() {
        // Given
        val states = listOf("", "K", "K7M2Q").flatMap { code ->
            ConnectWatchStatus.entries.map { status ->
                ConnectWatchUiState(
                    code = code,
                    status = status,
                )
            }
        }

        // When
        val enabledStates = states.filter(ConnectWatchUiState::isConnectEnabled)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = enabledStates,
        )
    }
}
