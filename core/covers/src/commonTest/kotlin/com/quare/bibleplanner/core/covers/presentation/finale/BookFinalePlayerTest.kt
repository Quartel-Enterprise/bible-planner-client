package com.quare.bibleplanner.core.covers.presentation.finale

import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleStep
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSurface
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookFinalePlayerTest {
    private lateinit var player: BookFinalePlayer
    private lateinit var booksMarkedSeen: MutableList<BookId>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @Test
    fun `GIVEN a finale waiting to be seen WHEN it can play THEN it starts and is tracked as shown`() {
        // Given
        prepareScenario(BookFinaleSurface.SHEET)

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertTrue(player.isPlaying)
        assertEquals(BookFinaleStep.PLAYING, player.step.value)
        assertEquals(
            listOf(
                shownEvent(
                    surface = "sheet",
                    reason = "just_finished",
                ),
            ),
            trackedEvents,
        )
        assertEquals(emptyList(), booksMarkedSeen)
    }

    @Test
    fun `GIVEN a finale waiting to be seen WHEN it can not play yet THEN nothing starts`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)

        // When
        updateFinale(
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
            canPlay = false,
        )

        // Then
        assertNothingPlayed()
    }

    @Test
    fun `GIVEN a finale that could not play WHEN it can THEN it starts`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
            canPlay = false,
        )

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertTrue(player.isPlaying)
        assertEquals(1, trackedEvents.size)
    }

    @Test
    fun `GIVEN a finale already seen WHEN it can play THEN nothing starts`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)

        // When
        updateFinale(BookFinaleState.SEEN)

        // Then
        assertNothingPlayed()
    }

    @Test
    fun `GIVEN a book not finished WHEN its cover can play THEN nothing starts`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)

        // When
        updateFinale(BookFinaleState.NOT_FINISHED)

        // Then
        assertNothingPlayed()
    }

    @Test
    fun `GIVEN the covers off WHEN the page updates THEN nothing starts`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)

        // When
        updateFinale(null)

        // Then
        assertNothingPlayed()
    }

    @Test
    fun `GIVEN a finale playing WHEN the same state comes again THEN it is tracked as shown once`() {
        // Given
        prepareScenario(BookFinaleSurface.SHEET)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertTrue(player.isPlaying)
        assertEquals(1, trackedEvents.size)
    }

    @Test
    fun `GIVEN a finale playing WHEN it ends THEN it is marked as seen and tracked as not early`() {
        // Given
        prepareScenario(BookFinaleSurface.SHEET)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // When
        player.onEnd()

        // Then
        assertEquals(BookFinaleStep.OVER, player.step.value)
        assertEquals(listOf(BookId.RUT), booksMarkedSeen)
        assertEquals(
            listOf(
                shownEvent(
                    surface = "sheet",
                    reason = "just_finished",
                ),
                endedEvent(
                    surface = "sheet",
                    isEarly = false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a finale playing WHEN leaving in the middle THEN it is marked as seen and tracked as early`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // When
        player.onLeave()

        // Then
        assertEquals(BookFinaleStep.OVER, player.step.value)
        assertEquals(listOf(BookId.RUT), booksMarkedSeen)
        assertEquals(
            endedEvent(
                surface = "page",
                isEarly = true,
            ),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN a finale playing WHEN another screen covers the page THEN it is over and counts as seen`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // When
        updateFinale(
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
            canPlay = false,
        )

        // Then
        assertEquals(BookFinaleStep.OVER, player.step.value)
        assertEquals(listOf(BookId.RUT), booksMarkedSeen)
        assertEquals(
            endedEvent(
                surface = "page",
                isEarly = true,
            ),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN a finale that did not start WHEN leaving THEN it is not marked as seen`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
            canPlay = false,
        )

        // When
        player.onLeave()

        // Then
        assertNothingPlayed()
    }

    @Test
    fun `GIVEN a finale that ended WHEN leaving THEN it is marked and tracked only once`() {
        // Given
        prepareScenario(BookFinaleSurface.SHEET)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onEnd()

        // When
        player.onLeave()

        // Then
        assertEquals(listOf(BookId.RUT), booksMarkedSeen)
        assertEquals(2, trackedEvents.size)
    }

    @Test
    fun `GIVEN a finale the person left WHEN its drawing tells the end THEN it is marked and tracked only once`() {
        // Given
        prepareScenario(BookFinaleSurface.SHEET)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onLeave()

        // When
        player.onEnd()

        // Then
        assertEquals(listOf(BookId.RUT), booksMarkedSeen)
        assertEquals(2, trackedEvents.size)
    }

    @Test
    fun `GIVEN a finale that ended WHEN it is not stored as seen yet THEN the picture stays and does not restart`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onEnd()

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertTrue(player.isPlaying)
        assertEquals(BookFinaleStep.OVER, player.step.value)
        assertEquals(2, trackedEvents.size)
    }

    @Test
    fun `GIVEN a finale that ended WHEN it is stored as seen THEN it is not playing anymore`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onEnd()

        // When
        updateFinale(BookFinaleState.SEEN)

        // Then
        assertFalse(player.isPlaying)
        assertTrue(player.canReplay)
    }

    @Test
    fun `GIVEN a finale playing WHEN it is seen on another device THEN it goes on until its end`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // When
        updateFinale(BookFinaleState.SEEN)

        // Then
        assertTrue(player.isPlaying)
        assertFalse(player.canReplay)
    }

    @Test
    fun `GIVEN a finale playing WHEN a chapter is unmarked THEN it stops without counting as seen`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // When
        updateFinale(BookFinaleState.NOT_FINISHED)

        // Then
        assertFalse(player.isPlaying)
        assertEquals(emptyList(), booksMarkedSeen)
        assertEquals(1, trackedEvents.size)
    }

    @Test
    fun `GIVEN the page of a book finished elsewhere WHEN its finale starts THEN the reason is the first visit`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertEquals(
            listOf(
                shownEvent(
                    surface = "page",
                    reason = "first_visit",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a book finished on its page WHEN its finale starts THEN the reason is that it was just finished`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.NOT_FINISHED)
        player.onFinishing()

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertEquals(
            listOf(
                shownEvent(
                    surface = "page",
                    reason = "just_finished",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a finale already seen WHEN replaying it to the end THEN it plays without being marked or tracked`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.SEEN)

        // When
        player.replay()
        val isPlayingAfterTap = player.isPlaying
        player.onEnd()

        // Then
        assertTrue(isPlayingAfterTap)
        assertFalse(player.isPlaying)
        assertEquals(emptyList(), booksMarkedSeen)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a finale being replayed WHEN leaving in the middle THEN it is not marked or tracked`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.SEEN)
        player.replay()

        // When
        player.onLeave()

        // Then
        assertFalse(player.isPlaying)
        assertEquals(emptyList(), booksMarkedSeen)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a finale replayed once WHEN replaying it again THEN it plays`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.SEEN)
        player.replay()
        player.onEnd()

        // When
        player.replay()

        // Then
        assertTrue(player.isPlaying)
    }

    @Test
    fun `GIVEN a finale waiting to be seen WHEN replaying it THEN nothing plays`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
            canPlay = false,
        )

        // When
        player.replay()

        // Then
        assertFalse(player.canReplay)
        assertNothingPlayed()
    }

    @Test
    fun `GIVEN a book not finished WHEN replaying its finale THEN nothing plays`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.NOT_FINISHED)

        // When
        player.replay()

        // Then
        assertFalse(player.canReplay)
        assertNothingPlayed()
    }

    @Test
    fun `GIVEN a finale seen and a chapter unmarked WHEN reading it again THEN it plays and counts once more`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onEnd()
        updateFinale(BookFinaleState.SEEN)
        updateFinale(BookFinaleState.NOT_FINISHED)

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onEnd()

        // Then
        assertEquals(listOf(BookId.RUT, BookId.RUT), booksMarkedSeen)
        assertEquals(
            listOf(
                shownEvent(
                    surface = "page",
                    reason = "first_visit",
                ),
                endedEvent(
                    surface = "page",
                    isEarly = false,
                ),
                shownEvent(
                    surface = "page",
                    reason = "first_visit",
                ),
                endedEvent(
                    surface = "page",
                    isEarly = false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a replay cut by unmarking a chapter WHEN reading it again THEN the new finale counts as seen`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.SEEN)
        player.replay()
        updateFinale(BookFinaleState.NOT_FINISHED)

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onEnd()

        // Then
        assertEquals(listOf(BookId.RUT), booksMarkedSeen)
        assertEquals(2, trackedEvents.size)
    }

    @Test
    fun `GIVEN a sheet whose book was finished again WHEN its finale starts THEN the reason is still just finished`() {
        // Given
        prepareScenario(BookFinaleSurface.SHEET)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        updateFinale(BookFinaleState.NOT_FINISHED)

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertEquals(
            shownEvent(
                surface = "sheet",
                reason = "just_finished",
            ),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN a seen finale with nothing to draw it WHEN replaying THEN does nothing`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(
            finale = BookFinaleState.SEEN,
            canPlay = false,
        )

        // When
        player.replay()

        // Then
        assertFalse(player.canReplay)
        assertFalse(player.isPlaying)
    }

    // The unfinished state between the two finishes never reaches the player, as when a sync writes both at once.
    @Test
    fun `GIVEN a finale that ended and was seen WHEN the book is finished anew THEN the new finale plays`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onEnd()
        updateFinale(BookFinaleState.SEEN)

        // When
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertEquals(BookFinaleStep.PLAYING, player.step.value)
        assertEquals(3, trackedEvents.size)
    }

    @Test
    fun `GIVEN a cover that could not be drawn WHEN leaving THEN the finale is neither seen nor tracked as ended`() {
        // Given
        prepareScenario(BookFinaleSurface.SHEET)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onCoverFail()

        // When
        player.onLeave()

        // Then
        assertFalse(player.isPlaying)
        assertEquals(BookFinaleStep.NOT_DRAWN, player.step.value)
        assertEquals(emptyList(), booksMarkedSeen)
        assertEquals(1, trackedEvents.size)
    }

    @Test
    fun `GIVEN a cover that could not be drawn WHEN coming back to the page THEN the finale starts again`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        player.onCoverFail()
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)
        assertFalse(player.isPlaying)

        // When
        updateFinale(
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
            canPlay = false,
        )
        updateFinale(BookFinaleState.WAITING_TO_BE_SEEN)

        // Then
        assertTrue(player.isPlaying)
        assertEquals(emptyList(), booksMarkedSeen)
    }

    @Test
    fun `GIVEN no finale playing WHEN the cover can not be drawn THEN nothing changes`() {
        // Given
        prepareScenario(BookFinaleSurface.PAGE)

        // When
        player.onCoverFail()

        // Then
        assertNothingPlayed()
    }

    private fun updateFinale(
        finale: BookFinaleState?,
        canPlay: Boolean = true,
    ) {
        player.update(
            finale = finale,
            canPlay = canPlay,
        )
    }

    private fun assertNothingPlayed() {
        assertFalse(player.isPlaying)
        assertEquals(BookFinaleStep.NOT_STARTED, player.step.value)
        assertEquals(emptyList(), booksMarkedSeen)
        assertEquals(emptyList(), trackedEvents)
    }

    private fun shownEvent(
        surface: String,
        reason: String,
    ): Pair<String, Map<String, Any>> = "book_finale_shown" to mapOf(
        "book_id" to "rut",
        "surface" to surface,
        "reason" to reason,
    )

    private fun endedEvent(
        surface: String,
        isEarly: Boolean,
    ): Pair<String, Map<String, Any>> = "book_finale_ended" to mapOf(
        "book_id" to "rut",
        "surface" to surface,
        "is_early" to isEarly,
    )

    private fun prepareScenario(surface: BookFinaleSurface) {
        booksMarkedSeen = mutableListOf()
        trackedEvents = mutableListOf()
        player = BookFinalePlayerFactory(
            markBookFinaleSeen = { book -> booksMarkedSeen += book },
            applicationScope = ApplicationScope(CoroutineScope(UnconfinedTestDispatcher())),
            trackEvent = { name, params -> trackedEvents += name to params },
        ).create(
            bookId = BookId.RUT,
            surface = surface,
        )
    }
}
