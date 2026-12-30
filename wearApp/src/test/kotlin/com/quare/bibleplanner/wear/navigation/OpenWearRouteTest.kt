package com.quare.bibleplanner.wear.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.wear.planDay
import com.quare.bibleplanner.wear.playingChapter
import com.quare.bibleplanner.wear.playingEpisode
import kotlin.test.Test
import kotlin.test.assertEquals

internal class OpenWearRouteTest {
    private val listening = planDay().toListeningRoute(rowIndex = null)
    private val passage = WearRoute.Chapter(
        bookId = BookId.GEN,
        chapterNumber = 3,
    )

    @Test
    fun `GIVEN only the home open WHEN going back to a chapter THEN opens its player`() {
        // Given
        val opened = listOf(WearRoute.Home)

        // When
        val backStack = openPlayer(
            backStack = opened,
            nowPlaying = playingChapter(),
        )

        // Then
        assertEquals(listOf(WearRoute.Home, listening), backStack)
    }

    @Test
    fun `GIVEN only the home open WHEN going back to an episode THEN opens it without resuming`() {
        // Given
        val opened = listOf(WearRoute.Home)

        // When
        val backStack = openPlayer(
            backStack = opened,
            nowPlaying = playingEpisode(),
        )

        // Then
        assertEquals(
            listOf(
                WearRoute.Home,
                episode(
                    number = 2,
                    shouldResume = false,
                ),
            ),
            backStack,
        )
    }

    @Test
    fun `GIVEN the player open WHEN asking for it again THEN keeps the same one`() {
        // Given
        val opened = listOf(
            WearRoute.Home,
            episode(
                number = 2,
                shouldResume = true,
            ),
        )

        // When
        val backStack = openPlayer(
            backStack = opened,
            nowPlaying = playingEpisode(),
        )

        // Then
        assertEquals(opened, backStack)
    }

    @Test
    fun `GIVEN another screen over the player WHEN asking for the player THEN goes back to it`() {
        // Given
        val player = episode(
            number = 2,
            shouldResume = true,
        )

        // When
        val backStack = openPlayer(
            backStack = listOf(WearRoute.Home, player, passage),
            nowPlaying = playingEpisode(),
        )

        // Then
        assertEquals(listOf(WearRoute.Home, player), backStack)
    }

    @Test
    fun `GIVEN the player opened on an earlier episode WHEN asking for the one playing THEN takes its place`() {
        // Given
        val opened = listOf(
            WearRoute.Home,
            WearRoute.EpisodeList,
            episode(
                number = 1,
                shouldResume = true,
            ),
        )

        // When
        val backStack = openPlayer(
            backStack = opened,
            nowPlaying = playingEpisode(),
        )

        // Then
        assertEquals(
            listOf(
                WearRoute.Home,
                WearRoute.EpisodeList,
                episode(
                    number = 2,
                    shouldResume = false,
                ),
            ),
            backStack,
        )
    }

    @Test
    fun `GIVEN the player just opened WHEN tapping to listen to the same episode THEN opens no second one`() {
        // Given
        val player = episode(
            number = 2,
            shouldResume = false,
        )
        val backStack = NavBackStack<NavKey>(WearRoute.Home, player)

        // When
        backStack.open(
            episode(
                number = 2,
                shouldResume = true,
            ),
        )

        // Then
        assertEquals(listOf(WearRoute.Home, player), backStack.toList())
    }

    private fun openPlayer(
        backStack: List<WearRoute>,
        nowPlaying: WatchNowPlayingModel,
    ): List<NavKey> = NavBackStack<NavKey>(*backStack.toTypedArray())
        .apply { openPlayer(nowPlaying) }
        .toList()

    private fun episode(
        number: Int,
        shouldResume: Boolean,
    ): WearRoute = WearRoute.EpisodePlayer(
        bookId = BookId.GEN,
        episodeNumber = number,
        shouldResume = shouldResume,
    )
}
