package com.quare.bibleplanner.core.covers.presentation.finale

import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleStep
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSurface
import com.quare.bibleplanner.core.covers.domain.usecase.MarkBookFinaleSeen
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/*
 * Why: the sheet and the book's page play a finale by the same rules: once, until it ends or the person leaves, and
 * again only when they ask. The screen only draws what isPlaying says and tells when the drawing ended.
 */
class BookFinalePlayer internal constructor(
    private val bookId: BookId,
    private val surface: BookFinaleSurface,
    private val markBookFinaleSeen: MarkBookFinaleSeen,
    private val applicationScope: ApplicationScope,
    private val trackEvent: TrackEvent,
) {
    val step: StateFlow<BookFinaleStep>
        field = MutableStateFlow(BookFinaleStep.NOT_STARTED)

    private var finale: BookFinaleState? = null
    private var canPlay = false
    private var isReplay = false
    private var isJustFinished = surface == BookFinaleSurface.SHEET

    /*
     * Why: that the finale was seen takes a moment to be stored, and the cover would go back to the unfinished picture
     * between its end and then.
     */
    val isPlaying: Boolean
        get() = step.value == BookFinaleStep.PLAYING ||
            (step.value == BookFinaleStep.OVER && finale == BookFinaleState.WAITING_TO_BE_SEEN)

    // Why: a finale not seen yet must not be given away by a tap, nor one played where nothing draws it.
    val canReplay: Boolean
        get() = canPlay && finale == BookFinaleState.SEEN && step.value != BookFinaleStep.PLAYING

    // Why: called before the mark, since the book may be told finished before the mark returns.
    fun onFinishing() {
        isJustFinished = true
    }

    // Why: finale is null while the covers are off.
    fun update(
        finale: BookFinaleState?,
        canPlay: Boolean,
    ) {
        val wasSeen = this.finale == BookFinaleState.SEEN
        this.finale = finale
        this.canPlay = canPlay
        when (finale) {
            null, BookFinaleState.NOT_FINISHED -> reset()

            BookFinaleState.WAITING_TO_BE_SEEN, BookFinaleState.SEEN -> {
                /*
                 * Why: a seen finale waits again only when the book was finished anew, and the unfinished state
                 * between may never reach here (a sync, two quick writes): without a reset it would never play.
                 */
                if (wasSeen && finale == BookFinaleState.WAITING_TO_BE_SEEN) reset()
                // Why: a page another screen covers draws nothing, so its finale would never tell that it ended.
                if (!canPlay) {
                    onLeave()
                    if (step.value == BookFinaleStep.NOT_DRAWN) reset()
                } else if (finale == BookFinaleState.WAITING_TO_BE_SEEN && step.value == BookFinaleStep.NOT_STARTED) {
                    start()
                }
            }
        }
    }

    fun replay() {
        if (!canReplay) return
        isReplay = true
        step.value = BookFinaleStep.PLAYING
    }

    fun onEnd() {
        if (step.value != BookFinaleStep.PLAYING) return
        finish(isEarly = false)
    }

    // Why: closing the sheet or leaving the page in the middle counts as seen.
    fun onLeave() {
        if (step.value != BookFinaleStep.PLAYING) return
        finish(isEarly = true)
    }

    // Why: the files are there and still can't be drawn (their player didn't download), and leaving then is not seeing it.
    fun onCoverFail() {
        if (step.value != BookFinaleStep.PLAYING) return
        isReplay = false
        step.value = BookFinaleStep.NOT_DRAWN
    }

    private fun reset() {
        isReplay = false
        step.value = BookFinaleStep.NOT_STARTED
    }

    private fun start() {
        step.value = BookFinaleStep.PLAYING
        trackEvent(
            name = AnalyticsEventNames.BOOK_FINALE_SHOWN,
            params = getSurfaceParams() + mapOf(
                AnalyticsParams.REASON to if (isJustFinished) REASON_JUST_FINISHED else REASON_FIRST_VISIT,
            ),
        )
        isJustFinished = surface == BookFinaleSurface.SHEET
    }

    private fun finish(isEarly: Boolean) {
        step.value = BookFinaleStep.OVER
        if (!isReplay) {
            // Why: the screen may be gone before the finale is stored as seen.
            applicationScope.launch { markBookFinaleSeen(bookId) }
            trackEvent(
                name = AnalyticsEventNames.BOOK_FINALE_ENDED,
                params = getSurfaceParams() + mapOf(AnalyticsParams.IS_EARLY to isEarly),
            )
        }
        isReplay = false
    }

    private fun getSurfaceParams(): Map<String, Any> = mapOf(
        AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
        AnalyticsParams.SURFACE to surface.analyticsValue,
    )

    private companion object {
        const val REASON_JUST_FINISHED = "just_finished"
        const val REASON_FIRST_VISIT = "first_visit"
    }
}
