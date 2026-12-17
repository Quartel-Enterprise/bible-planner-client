package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeVoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ApplyKeptEpisodeVoteUseCaseTest {
    private lateinit var repository: FakeEpisodeVoteRepository
    private lateinit var userId: MutableStateFlow<String?>

    @Test
    fun `GIVEN no account WHEN the app starts THEN applies no kept vote`() = runTest {
        // Given
        prepareScenario(signedInUserId = null)

        // When
        runCurrent()

        // Then
        assertEquals(0, repository.appliedKeptVoteCount)
    }

    @Test
    fun `GIVEN no account WHEN an account signs in THEN applies the kept vote`() = runTest {
        // Given
        prepareScenario(signedInUserId = null)

        // When
        userId.value = USER_ONE
        runCurrent()

        // Then
        assertEquals(1, repository.appliedKeptVoteCount)
    }

    @Test
    fun `GIVEN an account WHEN it signs out THEN applies no kept vote again`() = runTest {
        // Given
        prepareScenario(signedInUserId = USER_ONE)
        runCurrent()

        // When
        userId.value = null
        runCurrent()

        // Then
        assertEquals(1, repository.appliedKeptVoteCount)
    }

    @Test
    fun `GIVEN applying the kept vote throws WHEN another account signs in later THEN applies it again`() = runTest {
        // Given
        prepareScenario(signedInUserId = null)
        repository.applyKeptVoteError = IllegalStateException("refused")
        userId.value = USER_ONE
        runCurrent()
        userId.value = null
        runCurrent()

        // When
        userId.value = USER_TWO
        runCurrent()

        // Then
        assertEquals(2, repository.appliedKeptVoteCount)
    }

    private fun TestScope.prepareScenario(signedInUserId: String?) {
        userId = MutableStateFlow(signedInUserId)
        val currentUserId = userId
        repository = FakeEpisodeVoteRepository()
        val useCase = ApplyKeptEpisodeVoteUseCase(
            observeAuthenticatedUserId = { currentUserId },
            repository = repository,
        )
        backgroundScope.launch { useCase() }
    }

    private companion object {
        const val USER_ONE = "user-1"
        const val USER_TWO = "user-2"
    }
}
