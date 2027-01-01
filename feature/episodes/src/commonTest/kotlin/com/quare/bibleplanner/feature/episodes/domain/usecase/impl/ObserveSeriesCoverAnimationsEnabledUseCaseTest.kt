package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveSeriesCoverAnimationsEnabledUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var emissions: MutableList<Boolean>

    @Test
    fun `GIVEN the switch off WHEN observing THEN only says false`() = runTest(testDispatcher) {
        // Given
        prepareScenario(animationsEnabled = MutableStateFlow(false))

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(listOf(false), observed)
    }

    @Test
    fun `GIVEN the switch on WHEN observing THEN says true`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val latest = emissions.last()

        // Then
        assertEquals(true, latest)
    }

    @Test
    fun `GIVEN the switch off WHEN it turns on and off THEN follows it`() = runTest(testDispatcher) {
        // Given
        val animationsEnabled = MutableStateFlow(false)
        prepareScenario(animationsEnabled = animationsEnabled)

        // When
        animationsEnabled.value = true
        animationsEnabled.value = false

        // Then
        assertEquals(listOf(false, true, false), emissions)
    }

    @Test
    fun `GIVEN a switch not answering WHEN it answers on THEN goes from false to true`() = runTest(testDispatcher) {
        // Given
        val animationsEnabled = MutableSharedFlow<Boolean>()
        prepareScenario(animationsEnabled = animationsEnabled)
        val emissionsBeforeAnswer = emissions.toList()

        // When
        animationsEnabled.emit(true)

        // Then
        assertEquals(listOf(false), emissionsBeforeAnswer)
        assertEquals(listOf(false, true), emissions)
    }

    @Test
    fun `GIVEN a switch that can not be read WHEN observing THEN only says false`() = runTest(testDispatcher) {
        // Given
        prepareScenario(animationsEnabled = flow { error("no switch") })

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(listOf(false), observed)
    }

    @Test
    fun `GIVEN covers allowed to move WHEN reading the switch fails THEN goes back to false`() =
        runTest(testDispatcher) {
            // Given
            val failure = CompletableDeferred<Unit>()
            prepareScenario(animationsEnabled = createTrueUntilFailure(failure))

            // When
            failure.complete(Unit)

            // Then
            assertEquals(listOf(false, true, false), emissions)
        }

    @Test
    fun `GIVEN covers allowed to move WHEN the switch repeats itself THEN emits nothing new`() =
        runTest(testDispatcher) {
            // Given
            val animationsEnabled = MutableSharedFlow<Boolean>(replay = 1)
            animationsEnabled.emit(true)
            prepareScenario(
                animationsEnabled = animationsEnabled,
            )

            // When
            animationsEnabled.emit(true)

            // Then
            assertEquals(listOf(false, true), emissions)
        }

    private fun createTrueUntilFailure(failure: CompletableDeferred<Unit>): Flow<Boolean> = flow {
        emit(true)
        failure.await()
        error("can not be read any more")
    }

    private fun TestScope.prepareScenario(animationsEnabled: Flow<Boolean> = MutableStateFlow(true)) {
        val useCase = ObserveSeriesCoverAnimationsEnabledUseCase(
            observeCoverAnimationsEnabled = { animationsEnabled },
        )
        emissions = mutableListOf()
        backgroundScope.launch { useCase().collect(emissions::add) }
    }
}
