package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult
import com.quare.bibleplanner.core.watchlink.fake.FakeWatchLinkRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class StartWatchLinkUseCaseTest {
    private lateinit var useCase: StartWatchLinkUseCase

    @Test
    fun `GIVEN the server gives a link WHEN starting THEN the watch gets the code to show`() = runTest {
        // Given
        val started = WatchLinkStartResult.Started(
            WatchLinkModel(
                code = "K7M2QD",
                pollToken = "poll-token",
                expiresIn = 5.minutes,
                pollInterval = 3.seconds,
            ),
        )
        prepareScenario(startResult = started)

        // When
        val result = useCase()

        // Then
        assertEquals(
            expected = started,
            actual = result,
        )
    }

    @Test
    fun `GIVEN no connection WHEN starting THEN says there is no connection`() = runTest {
        // Given
        prepareScenario(startResult = WatchLinkStartResult.NoConnection)

        // When
        val result = useCase()

        // Then
        assertEquals(
            expected = WatchLinkStartResult.NoConnection,
            actual = result,
        )
    }

    private fun prepareScenario(startResult: WatchLinkStartResult) {
        useCase = StartWatchLinkUseCase(FakeWatchLinkRepository(startResult = startResult))
    }
}
