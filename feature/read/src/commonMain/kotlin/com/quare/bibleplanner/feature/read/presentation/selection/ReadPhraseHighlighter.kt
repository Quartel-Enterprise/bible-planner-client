package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.feature.read.domain.usecase.ReadSelectionUseCases
import com.quare.bibleplanner.feature.read.presentation.model.PhraseHighlightNoticeUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds

// Why: the stylus highlights as it lifts, without the panel, so what it did and how to take it back live here.
internal class ReadPhraseHighlighter(
    private val scope: CoroutineScope,
    private val selectionUseCases: ReadSelectionUseCases,
    private val trackEvent: TrackEvent,
) {
    private val noticeDuration = 6.seconds
    private val editMutex = Mutex()
    private var lastEdit: PhraseHighlightEdit? = null
    private var noticeEdit: PhraseHighlightEdit? = null
    private var strokeCount = 0
    private var selectionCount = 0
    private var noticeJob: Job? = null

    val notice: StateFlow<PhraseHighlightNoticeUiModel?>
        field = MutableStateFlow<PhraseHighlightNoticeUiModel?>(null)

    // Why: one at a time, so quick strokes are painted in order and the undo is always of the last one.
    fun highlight(phrase: List<PhraseFragment>) {
        if (phrase.isEmpty()) return
        val selectionCountAtStroke = selectionCount
        scope.launch {
            editMutex.withLock {
                val color = selectionUseCases.loadLastHighlightColor()
                val edit = selectionUseCases.applyPhraseHighlight(
                    fragments = phrase,
                    color = color,
                )
                // Why: a stroke over words that already had the colour changed nothing, so there is nothing to undo.
                if (edit.changesByVerse.isEmpty()) return@withLock
                lastEdit = edit
                if (selectionCount == selectionCountAtStroke) showNotice(edit)
                trackEvent(
                    name = AnalyticsEventNames.PHRASE_HIGHLIGHT_APPLIED,
                    params = mapOf(
                        AnalyticsParams.COLOR to color.key,
                        AnalyticsParams.IS_CUSTOM to (color is HighlightColor.Custom),
                        AnalyticsParams.VERSE_COUNT to phrase.size,
                        AnalyticsParams.SOURCE to SOURCE_STYLUS,
                    ),
                )
            }
        }
    }

    /*
     * Why: a newer stroke still being written takes the place of the one the tap was for, so then nothing is undone. The
     * notice leaves at the tap, and a UI that also dismisses it as it closes does not cancel the undo.
     */
    fun undo() {
        val edit = noticeEdit ?: return
        dismissNotice()
        scope.launch {
            editMutex.withLock {
                if (lastEdit !== edit) return@withLock
                selectionUseCases.undoPhraseHighlight(edit)
                trackEvent(
                    name = AnalyticsEventNames.PHRASE_HIGHLIGHT_UNDONE,
                    params = emptyMap(),
                )
            }
        }
    }

    // Why: the panel of a selection takes the place of the message, also of a stroke still being written as it opens.
    fun onSelectionOpened() {
        selectionCount += 1
        dismissNotice()
    }

    fun dismissNotice() {
        noticeJob?.cancel()
        noticeEdit = null
        notice.value = null
    }

    private fun showNotice(edit: PhraseHighlightEdit) {
        noticeJob?.cancel()
        noticeEdit = edit
        strokeCount += 1
        notice.value = PhraseHighlightNoticeUiModel(strokeNumber = strokeCount)
        noticeJob = scope.launch {
            delay(noticeDuration)
            dismissNotice()
        }
    }

    private companion object {
        const val SOURCE_STYLUS = "stylus"
    }
}
