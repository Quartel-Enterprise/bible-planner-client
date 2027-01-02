package com.quare.bibleplanner.windows.bridge.screen.downloads

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class WindowsDownloadsTest {
    private val downloads = WindowsDownloads()

    @Test
    fun `GIVEN no download WHEN reading the state THEN there is no progress`() = runTest {
        // Given
        val state = downloads.state

        // When
        val progress = state.first().progress

        // Then
        assertNull(progress)
    }

    @Test
    fun `GIVEN a download under way WHEN another starts THEN the progress is their average`() = runTest {
        // Given
        downloads.start(
            id = "a",
            progress = 0.75f,
        )

        // When
        downloads.start(
            id = "b",
            progress = 0.25f,
        )

        // Then
        assertEquals(0.5f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN two downloads WHEN one moves THEN the average moves with it`() = runTest {
        // Given
        downloads.start(
            id = "a",
            progress = 0f,
        )
        downloads.start(
            id = "b",
            progress = 0.5f,
        )

        // When
        downloads.move(
            id = "a",
            progress = 1f,
        )

        // Then
        assertEquals(0.75f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN two downloads WHEN one stops THEN the progress is of the other alone`() = runTest {
        // Given
        downloads.start(
            id = "a",
            progress = 0.75f,
        )
        downloads.start(
            id = "b",
            progress = 0.25f,
        )

        // When
        downloads.stop("a")

        // Then
        assertEquals(0.25f, downloads.state.first().progress)
    }

    @Test
    fun `GIVEN a download that ended WHEN a late progress of it arrives THEN it stays ended`() = runTest {
        // Given
        downloads.start(
            id = "a",
            progress = 0.5f,
        )
        downloads.stop("a")

        // When
        downloads.move(
            id = "a",
            progress = 0.75f,
        )

        // Then
        assertNull(downloads.state.first().progress)
    }

    @Test
    fun `GIVEN a download that never started WHEN a progress of it arrives THEN there is no progress`() = runTest {
        // Given
        val id = "a"

        // When
        downloads.move(
            id = id,
            progress = 0.5f,
        )

        // Then
        assertNull(downloads.state.first().progress)
    }

    @Test
    fun `GIVEN someone watching WHEN the same average comes again THEN the state is not repeated`() = runTest {
        // Given
        val states = mutableListOf<DownloadsState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { downloads.state.toList(states) }
        downloads.start(
            id = "a",
            progress = 0.5f,
        )

        // When
        downloads.start(
            id = "b",
            progress = 0.5f,
        )

        // Then
        assertEquals(
            listOf(
                DownloadsState(progress = null),
                DownloadsState(progress = 0.5f),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN actions told before the app listens WHEN listening THEN gets them all in order`() = runTest {
        // Given
        val told = List(200) { index -> DownloadsAction.Dismiss(id = "version-$index") }
        told.forEach(downloads::tell)

        // When
        val received = downloads.actions.take(told.size).toList()

        // Then
        assertEquals<List<DownloadsAction>>(told, received)
    }

    @Test
    fun `GIVEN the app listening WHEN telling more actions THEN they follow the one that waited`() = runTest {
        // Given
        val received = mutableListOf<DownloadsAction>()
        downloads.tell(DownloadsAction.Dismiss(id = "a"))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { downloads.actions.toList(received) }

        // When
        downloads.tell(DownloadsAction.DismissEpisodes)
        downloads.tell(DownloadsAction.Dismiss(id = "b"))

        // Then
        assertEquals(
            listOf(
                DownloadsAction.Dismiss(id = "a"),
                DownloadsAction.DismissEpisodes,
                DownloadsAction.Dismiss(id = "b"),
            ),
            received,
        )
    }
}
