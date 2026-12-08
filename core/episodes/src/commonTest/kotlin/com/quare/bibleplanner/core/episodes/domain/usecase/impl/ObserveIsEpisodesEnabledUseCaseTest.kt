package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveIsEpisodesEnabledUseCaseTest {
    private lateinit var useCase: ObserveIsEpisodesEnabledUseCase
    private lateinit var remoteConfig: FakeObserveBooleanRemoteConfig

    @Test
    fun `GIVEN the flag in Remote Config WHEN observing THEN reads episodes_enabled defaulting to off`() = runTest {
        // Given
        prepareScenario(values = listOf(true))

        // When
        val values = useCase().toList()

        // Then
        assertEquals(listOf(true), values)
        assertEquals(listOf("episodes_enabled" to false), remoteConfig.requests)
    }

    @Test
    fun `GIVEN the flag off WHEN observing THEN episodes are off`() = runTest {
        // Given
        prepareScenario(values = listOf(false))

        // When
        val values = useCase().toList()

        // Then
        assertEquals(listOf(false), values)
    }

    @Test
    fun `GIVEN the same value repeated WHEN observing THEN emits only the changes`() = runTest {
        // Given
        prepareScenario(
            values = listOf(
                false,
                false,
                true,
                true,
                false,
            ),
        )

        // When
        val values = useCase().toList()

        // Then
        assertEquals(
            listOf(
                false,
                true,
                false,
            ),
            values,
        )
    }

    private fun prepareScenario(values: List<Boolean>) {
        remoteConfig = FakeObserveBooleanRemoteConfig(values)
        useCase = ObserveIsEpisodesEnabledUseCase(observeBooleanRemoteConfig = remoteConfig)
    }
}

private class FakeObserveBooleanRemoteConfig(
    private val values: List<Boolean>,
) : ObserveBooleanRemoteConfig {
    val requests = mutableListOf<Pair<String, Boolean>>()

    override fun invoke(
        key: String,
        default: Boolean,
    ): Flow<Boolean> {
        requests += key to default
        return flowOf(*values.toTypedArray())
    }
}
