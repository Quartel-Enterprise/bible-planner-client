package com.quare.bibleplanner.core.chapterstudy.domain.usecase.impl

import com.quare.bibleplanner.core.chapterstudy.fake.FakeStudyPaneRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class SetStudyPaneOpenUseCaseTest {
    private lateinit var repository: FakeStudyPaneRepository
    private lateinit var useCase: SetStudyPaneOpenUseCase

    @BeforeTest
    fun setUp() {
        repository = FakeStudyPaneRepository(initialIsOpen = false)
        useCase = SetStudyPaneOpenUseCase(repository)
    }

    @Test
    fun `GIVEN a closed pane WHEN opening it THEN the open pane is kept`() = runTest {
        // When
        useCase(true)

        // Then
        assertTrue(repository.isOpen.value)
    }

    @Test
    fun `GIVEN a disk that refuses the write WHEN opening the pane THEN nothing is thrown`() = runTest {
        // Given
        repository.writeError = IllegalStateException("disk full")

        // When
        useCase(true)

        // Then
        assertFalse(repository.isOpen.value)
    }
}
