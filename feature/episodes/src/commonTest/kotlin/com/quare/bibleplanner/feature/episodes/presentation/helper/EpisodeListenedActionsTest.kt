package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class EpisodeListenedActionsTest {
    private lateinit var actions: EpisodeListenedActions
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var listenedMarks: MutableList<Triple<BookId, Int, Language>>
    private lateinit var notListenedMarks: MutableList<Pair<BookId, Int>>

    @BeforeTest
    fun setUp() {
        trackedEvents = mutableListOf()
        listenedMarks = mutableListOf()
        notListenedMarks = mutableListOf()
        actions = EpisodeListenedActions(
            markEpisodeListened = { bookId, episode, language ->
                listenedMarks += Triple(
                    first = bookId,
                    second = episode,
                    third = language,
                )
            },
            markEpisodeNotListened = { bookId, episode -> notListenedMarks += bookId to episode },
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
        )
    }

    @Test
    fun `GIVEN an episode WHEN marking it listened THEN saves it in the language and tracks it as listened`() =
        runTest {
            // When
            actions.markListened(
                bookId = BookId.EXO,
                episodeNumber = 3,
                language = Language.PORTUGUESE_BRAZIL,
                source = "episode_series",
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.EXO,
                        second = 3,
                        third = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                listenedMarks,
            )
            assertTrue(notListenedMarks.isEmpty())
            assertEquals(
                listOf(
                    "episode_listened_toggled" to mapOf<String, Any>(
                        "book_id" to "exo",
                        "episode_number" to 3,
                        "is_listened" to true,
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an episode WHEN marking it not listened THEN clears it and tracks it as not listened`() = runTest {
        // When
        actions.markNotListened(
            bookId = BookId.GEN,
            episodeNumber = 2,
            source = "episode_player",
        )

        // Then
        assertEquals(listOf(BookId.GEN to 2), notListenedMarks)
        assertTrue(listenedMarks.isEmpty())
        assertEquals(
            listOf(
                "episode_listened_toggled" to mapOf<String, Any>(
                    "book_id" to "gen",
                    "episode_number" to 2,
                    "is_listened" to false,
                    "source" to "episode_player",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the save fails WHEN marking an episode THEN tracks nothing and does not throw`() = runTest {
        // Given
        val failing = EpisodeListenedActions(
            markEpisodeListened = { _, _, _ -> error("disk full") },
            markEpisodeNotListened = { _, _ -> error("disk full") },
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
        )

        // When
        failing.markListened(
            bookId = BookId.GEN,
            episodeNumber = 1,
            language = Language.ENGLISH,
            source = "episode_series",
        )
        failing.markNotListened(
            bookId = BookId.GEN,
            episodeNumber = 1,
            source = "episode_series",
        )

        // Then
        assertTrue(trackedEvents.isEmpty())
    }
}
