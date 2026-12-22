package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.fake.FakeStudyPaneRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

internal class ObserveStudyPaneOpenUseCaseTest {
    private lateinit var useCase: ObserveStudyPaneOpenUseCase

    @BeforeTest
    fun setUp() {
        useCase = ObserveStudyPaneOpenUseCase(FakeStudyPaneRepository(initialIsOpen = true))
    }

    @Test
    fun `GIVEN a pane kept open WHEN observing THEN it is open`() = runTest {
        // When
        val isOpen = useCase().first()

        // Then
        assertTrue(isOpen)
    }
}
