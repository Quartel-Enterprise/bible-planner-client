package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class HandleDownloadsEventTest {
    private val navigator = Navigator()
    private val backStack = AppBackStack()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private val handleDownloadsEvent = HandleDownloadsEvent(
        navigator = navigator,
        trackEvent = { name, params -> trackedEvents += name to params },
    )

    @Test
    fun `GIVEN a version that downloaded WHEN its notification is clicked THEN opens the versions`() = runTest {
        // Given
        backStack.restore(listOf(MainNavRoute))

        // When
        handleDownloadsEvent(DownloadsEvent.OpenVersions(isSuccess = true))

        // Then
        backStack.execute(navigator.commands.first())
        assertEquals(listOf(MainNavRoute, BibleVersionSelectorRoute), backStack.entries.value)
        assertEquals(listOf(openedEvent("version_download_complete")), trackedEvents)
    }

    @Test
    fun `GIVEN a version that failed WHEN its notification is clicked THEN opens the versions`() = runTest {
        // Given
        backStack.restore(listOf(MainNavRoute))

        // When
        handleDownloadsEvent(DownloadsEvent.OpenVersions(isSuccess = false))

        // Then
        backStack.execute(navigator.commands.first())
        assertEquals(listOf(MainNavRoute, BibleVersionSelectorRoute), backStack.entries.value)
        assertEquals(listOf(openedEvent("version_download_error")), trackedEvents)
    }

    @Test
    fun `GIVEN an episode that ended WHEN its notification is clicked THEN opens the series of its book`() = runTest {
        // Given
        backStack.restore(listOf(MainNavRoute))

        // When
        handleDownloadsEvent(DownloadsEvent.OpenSeries(bookId = BookId.GEN))

        // Then
        backStack.execute(navigator.commands.first())
        assertEquals(listOf(MainNavRoute, EpisodeSeriesNavRoute("GEN")), backStack.entries.value)
        assertEquals(listOf(openedEvent("episode_download")), trackedEvents)
    }

    @Test
    fun `GIVEN the series covered by another screen WHEN its notification is clicked THEN goes back to it`() = runTest {
        // Given
        backStack.restore(listOf(MainNavRoute, EpisodeSeriesNavRoute("GEN"), DeleteAllProgressNavRoute))

        // When
        handleDownloadsEvent(DownloadsEvent.OpenSeries(bookId = BookId.GEN))

        // Then
        backStack.execute(navigator.commands.first())
        assertEquals(listOf(MainNavRoute, EpisodeSeriesNavRoute("GEN")), backStack.entries.value)
    }

    private fun openedEvent(type: String): Pair<String, Map<String, Any>> =
        "notification_opened" to mapOf("type" to type)
}
