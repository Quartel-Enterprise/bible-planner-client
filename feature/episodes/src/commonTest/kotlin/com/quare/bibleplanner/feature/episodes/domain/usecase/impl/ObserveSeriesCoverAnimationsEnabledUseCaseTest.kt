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
    fun `GIVEN the flag off and the switch on WHEN observing THEN only says false`() = runTest(testDispatcher) {
        // Given
        prepareScenario(coversEnabled = MutableStateFlow(false))

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(listOf(false), observed)
    }

    @Test
    fun `GIVEN the flag on and the switch off WHEN observing THEN only says false`() = runTest(testDispatcher) {
        // Given
        prepareScenario(animationsEnabled = MutableStateFlow(false))

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(listOf(false), observed)
    }

    @Test
    fun `GIVEN the flag and the switch on WHEN observing THEN says true`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val latest = emissions.last()

        // Then
        assertEquals(true, latest)
    }

    @Test
    fun `GIVEN the flag on WHEN the switch turns on and off THEN follows it`() = runTest(testDispatcher) {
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
    fun `GIVEN the switch on WHEN the flag turns on and off THEN follows it`() = runTest(testDispatcher) {
        // Given
        val coversEnabled = MutableStateFlow(false)
        prepareScenario(coversEnabled = coversEnabled)

        // When
        coversEnabled.value = true
        coversEnabled.value = false

        // Then
        assertEquals(listOf(false, true, false), emissions)
    }

    @Test
    fun `GIVEN a flag still fetching WHEN it answers on THEN goes from false to true`() = runTest(testDispatcher) {
        // Given
        val coversEnabled = MutableSharedFlow<Boolean>()
        prepareScenario(coversEnabled = coversEnabled)
        val emissionsBeforeAnswer = emissions.toList()

        // When
        coversEnabled.emit(true)

        // Then
        assertEquals(listOf(false), emissionsBeforeAnswer)
        assertEquals(listOf(false, true), emissions)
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
    fun `GIVEN a flag that can not be read WHEN observing THEN only says false`() = runTest(testDispatcher) {
        // Given
        prepareScenario(coversEnabled = flow { error("no flag") })

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(listOf(false), observed)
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
    fun `GIVEN covers allowed to move WHEN reading the flag fails THEN goes back to false`() = runTest(testDispatcher) {
        // Given
        val failure = CompletableDeferred<Unit>()
        prepareScenario(coversEnabled = createTrueUntilFailure(failure))

        // When
        failure.complete(Unit)

        // Then
        assertEquals(listOf(false, true, false), emissions)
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
    fun `GIVEN a switch that failed once WHEN the flag turns off and on THEN reads the switch again`() =
        runTest(testDispatcher) {
            // Given
            val coversEnabled = MutableStateFlow(true)
            var readCount = 0
            prepareScenario(
                coversEnabled = coversEnabled,
                animationsEnabled = flow {
                    readCount++
                    check(readCount > 1) { "no switch yet" }
                    emit(true)
                },
            )

            // When
            coversEnabled.value = false
            coversEnabled.value = true

            // Then
            assertEquals(listOf(false, true), emissions)
        }

    @Test
    fun `GIVEN covers allowed to move WHEN the flag and the switch repeat themselves THEN emits nothing new`() =
        runTest(testDispatcher) {
            // Given
            val coversEnabled = MutableSharedFlow<Boolean>(replay = 1)
            val animationsEnabled = MutableSharedFlow<Boolean>(replay = 1)
            coversEnabled.emit(true)
            animationsEnabled.emit(true)
            prepareScenario(
                coversEnabled = coversEnabled,
                animationsEnabled = animationsEnabled,
            )

            // When
            animationsEnabled.emit(true)
            coversEnabled.emit(true)

            // Then
            assertEquals(listOf(false, true), emissions)
        }

    private fun createTrueUntilFailure(failure: CompletableDeferred<Unit>): Flow<Boolean> = flow {
        emit(true)
        failure.await()
        error("can not be read any more")
    }

    private fun TestScope.prepareScenario(
        coversEnabled: Flow<Boolean> = MutableStateFlow(true),
        animationsEnabled: Flow<Boolean> = MutableStateFlow(true),
    ) {
        val useCase = ObserveSeriesCoverAnimationsEnabledUseCase(
            observeCoversEnabled = { coversEnabled },
            observeCoverAnimationsEnabled = { animationsEnabled },
        )
        emissions = mutableListOf()
        backgroundScope.launch { useCase().collect(emissions::add) }
    }
}
