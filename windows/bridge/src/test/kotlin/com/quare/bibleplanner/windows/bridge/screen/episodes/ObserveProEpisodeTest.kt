package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveProEpisodeTest {
    private val longestWait = 2.seconds
    private lateinit var states: List<ProEpisodeState>

    @Test
    fun `GIVEN someone known to be Pro WHEN observing THEN says so once and right away`() = runTest {
        // Given
        prepareScenario(isPro = MutableStateFlow(true))

        // When
        runCurrent()

        // Then
        assertEquals(listOf(ProEpisodeState(isPro = true)), states)
    }

    @Test
    fun `GIVEN someone known not to be Pro WHEN observing THEN says so once and right away`() = runTest {
        // Given
        prepareScenario(isPro = MutableStateFlow(false))

        // When
        runCurrent()

        // Then
        assertEquals(listOf(ProEpisodeState(isPro = false)), states)
    }

    @Test
    fun `GIVEN an answer that never comes WHEN less than two seconds pass THEN nothing is said yet`() = runTest {
        // Given
        prepareScenario(isPro = MutableSharedFlow())

        // When
        advanceTimeBy(longestWait)

        // Then
        assertEquals(emptyList(), states)
    }

    @Test
    fun `GIVEN an answer that never comes WHEN two seconds pass THEN says not Pro`() = runTest {
        // Given
        prepareScenario(isPro = MutableSharedFlow())

        // When
        advanceTimeBy(longestWait)
        runCurrent()

        // Then
        assertEquals(listOf(ProEpisodeState(isPro = false)), states)
    }

    @Test
    fun `GIVEN the wait is over WHEN the person turns out to be Pro THEN says Pro`() = runTest {
        // Given
        val isPro = MutableSharedFlow<Boolean>()
        prepareScenario(isPro = isPro)
        advanceTimeBy(longestWait)
        runCurrent()

        // When
        isPro.emit(true)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                ProEpisodeState(isPro = false),
                ProEpisodeState(isPro = true),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN the wait is over WHEN the same answer comes again THEN it is not repeated`() = runTest {
        // Given
        val isPro = MutableSharedFlow<Boolean>()
        prepareScenario(isPro = isPro)
        advanceTimeBy(longestWait)
        runCurrent()

        // When
        repeat(2) { isPro.emit(false) }
        runCurrent()

        // Then
        assertEquals(listOf(ProEpisodeState(isPro = false)), states)
    }

    private fun TestScope.prepareScenario(isPro: Flow<Boolean>) {
        val observeProEpisode = ObserveProEpisode(ObserveIsProUser { isPro })
        states = mutableListOf<ProEpisodeState>().also { collected ->
            backgroundScope.launch { observeProEpisode().collect { state -> collected += state } }
        }
    }
}
