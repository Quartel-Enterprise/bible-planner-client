package com.quare.bibleplanner.core.mobileapp.domain.usecase.impl

import com.quare.bibleplanner.core.mobileapp.fake.FakeMobileAppCalloutRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class DismissMobileAppCalloutUseCaseTest {
    private lateinit var repository: FakeMobileAppCalloutRepository
    private lateinit var useCase: DismissMobileAppCalloutUseCase

    @BeforeTest
    fun setUp() {
        repository = FakeMobileAppCalloutRepository(isDismissed = false)
        useCase = DismissMobileAppCalloutUseCase(repository = repository)
    }

    @Test
    fun `GIVEN a callout not dismissed WHEN dismissing THEN dismisses it once through the repository`() = runTest {
        // When
        useCase()

        // Then
        assertEquals(1, repository.dismissCalls)
        assertTrue(repository.isDismissed.value)
    }
}
