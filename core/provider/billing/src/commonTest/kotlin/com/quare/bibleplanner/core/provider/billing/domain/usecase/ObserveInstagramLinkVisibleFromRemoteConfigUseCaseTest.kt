package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveBooleanRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveInstagramLinkVisibleFromRemoteConfigUseCaseTest {
    @Test
    fun `GIVEN the show_instagram flag WHEN observing THEN follows the flag`() = runTest {
        // Given
        val askedKeys = mutableListOf<String>()
        val useCase = ObserveInstagramLinkVisibleFromRemoteConfigUseCase(
            observeBooleanRemoteConfig = object : ObserveBooleanRemoteConfig {
                override fun invoke(
                    key: String,
                    default: Boolean,
                ): Flow<Boolean> {
                    askedKeys += key
                    return flowOf(true)
                }
            },
        )

        // When
        val isVisible = useCase().first()

        // Then
        assertEquals(
            expected = true to listOf("show_instagram"),
            actual = isVisible to askedKeys,
        )
    }
}
