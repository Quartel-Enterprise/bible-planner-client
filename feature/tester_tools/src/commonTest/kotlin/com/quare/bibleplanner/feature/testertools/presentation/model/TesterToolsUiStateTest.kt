package com.quare.bibleplanner.feature.testertools.presentation.model

import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class TesterToolsUiStateTest {
    private val untouched = TesterQuotaUsageModel(
        quota = TesterQuota.DAY_STUDY,
        used = 0,
        limit = 3,
    )
    private val partlyUsed = TesterQuotaUsageModel(
        quota = TesterQuota.CHAT,
        used = 4,
        limit = 10,
    )
    private val spent = TesterQuotaUsageModel(
        quota = TesterQuota.CHAPTER_LISTENING,
        used = 5,
        limit = 5,
    )
    private val turnedOff = TesterQuotaUsageModel(
        quota = TesterQuota.REWARDED_STUDY,
        used = 0,
        limit = 0,
    )
    private lateinit var state: TesterToolsUiState

    @Test
    fun `GIVEN a free account with the allowances ready WHEN asking about the actions THEN they are enabled`() {
        // Given
        prepareScenario()

        // When
        val areEnabled = state.areActionsEnabled

        // Then
        assertTrue(areEnabled)
    }

    @Test
    fun `GIVEN a Pro account with the allowances ready WHEN asking about the actions THEN every one is disabled`() {
        // Given
        prepareScenario(isProAccount = true)

        // When
        val answers = listOf(
            state.areActionsEnabled,
            state.isResetAllEnabled,
            state.isResetEnabled(partlyUsed),
            state.isExhaustEnabled(partlyUsed),
        )

        // Then
        assertEquals(
            expected = List(4) { false },
            actual = answers,
        )
    }

    @Test
    fun `GIVEN a free account in any status but ready WHEN asking about the actions THEN every one is disabled`() {
        // Given
        val states = (TesterToolsStatus.entries - TesterToolsStatus.READY).map { status ->
            TesterToolsUiState(
                status = status,
                isProAccount = false,
                quotas = listOf(partlyUsed),
            )
        }

        // When
        val answers = states.flatMap { state ->
            listOf(
                state.areActionsEnabled,
                state.isResetAllEnabled,
                state.isResetEnabled(partlyUsed),
                state.isExhaustEnabled(partlyUsed),
            )
        }

        // Then
        assertEquals(
            expected = List(20) { false },
            actual = answers,
        )
    }

    @Test
    fun `GIVEN an allowance with something used WHEN asking about its reset THEN it is enabled`() {
        // Given
        prepareScenario()

        // When
        val answers = listOf(state.isResetEnabled(partlyUsed), state.isResetEnabled(spent))

        // Then
        assertEquals(
            expected = listOf(true, true),
            actual = answers,
        )
    }

    @Test
    fun `GIVEN an allowance with nothing used WHEN asking about its reset THEN it is disabled`() {
        // Given
        prepareScenario()

        // When
        val answers = listOf(state.isResetEnabled(untouched), state.isResetEnabled(turnedOff))

        // Then
        assertEquals(
            expected = listOf(false, false),
            actual = answers,
        )
    }

    @Test
    fun `GIVEN an allowance not yet spent WHEN asking about spending it THEN it is enabled`() {
        // Given
        prepareScenario()

        // When
        val answers = listOf(state.isExhaustEnabled(untouched), state.isExhaustEnabled(partlyUsed))

        // Then
        assertEquals(
            expected = listOf(true, true),
            actual = answers,
        )
    }

    @Test
    fun `GIVEN an allowance spent or turned off WHEN asking about spending it THEN it is disabled`() {
        // Given
        prepareScenario()

        // When
        val answers = listOf(state.isExhaustEnabled(spent), state.isExhaustEnabled(turnedOff))

        // Then
        assertEquals(
            expected = listOf(false, false),
            actual = answers,
        )
    }

    @Test
    fun `GIVEN one allowance with something used WHEN asking about resetting all THEN it is enabled`() {
        // Given
        prepareScenario(quotas = listOf(untouched, partlyUsed, turnedOff))

        // When
        val isEnabled = state.isResetAllEnabled

        // Then
        assertTrue(isEnabled)
    }

    @Test
    fun `GIVEN nothing used in any allowance WHEN asking about resetting all THEN it is disabled`() {
        // Given
        prepareScenario(quotas = listOf(untouched, turnedOff))

        // When
        val isEnabled = state.isResetAllEnabled

        // Then
        assertFalse(isEnabled)
    }

    @Test
    fun `GIVEN no allowance WHEN asking about resetting all THEN it is disabled`() {
        // Given
        prepareScenario(quotas = emptyList())

        // When
        val isEnabled = state.isResetAllEnabled

        // Then
        assertFalse(isEnabled)
    }

    private fun prepareScenario(
        status: TesterToolsStatus = TesterToolsStatus.READY,
        isProAccount: Boolean = false,
        quotas: List<TesterQuotaUsageModel> = listOf(untouched, partlyUsed, spent, turnedOff),
    ) {
        state = TesterToolsUiState(
            status = status,
            isProAccount = isProAccount,
            quotas = quotas,
        )
    }
}
