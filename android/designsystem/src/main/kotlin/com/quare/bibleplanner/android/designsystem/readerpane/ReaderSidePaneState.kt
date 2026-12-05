package com.quare.bibleplanner.android.designsystem.readerpane

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * Why: a wide reader and the pane beside it are separate screens of separate modules. The pane shows the chapter's
 * study or the listening player as the reader's listening ViewModel says (it remembers the choice and turns the pane
 * when listening starts), and the reader learns from here whether a pane is there to turn.
 */
@Stable
class ReaderSidePaneState {
    // Why: null until a reader has read the remembered choice, so the pane draws neither side before it knows.
    var tab: ReaderSidePaneTab? by mutableStateOf(null)
        private set

    // Why: where remote config doesn't offer listening the pane is the study alone, with no selector.
    var isListeningOffered: Boolean by mutableStateOf(false)
        private set

    private var shownCount by mutableIntStateOf(0)

    // Why: while one chapter replaces another both readers are composed, and the newest is the one beside the pane.
    private val readers = mutableListOf<ReaderSidePaneReader>()
    private val reader: ReaderSidePaneReader?
        get() = readers.lastOrNull()

    val isShown: Boolean
        get() = shownCount > 0

    // Why: with the full player beside it, the reader drops its mini player instead of showing the session twice.
    val isShowingPlayer: Boolean
        get() = isShown && isListeningOffered && tab == ReaderSidePaneTab.LISTEN

    fun onPaneShown() {
        shownCount++
    }

    fun onPaneHidden() {
        shownCount = (shownCount - 1).coerceAtLeast(0)
    }

    fun attach(reader: ReaderSidePaneReader) {
        readers += reader
    }

    fun detach(reader: ReaderSidePaneReader) {
        readers -= reader
    }

    /*
     * Why: only the reader beside the pane speaks for it, so one on its way out can't write its own state back. A
     * reader that doesn't know its remembered choice yet leaves the pane on the side the last one showed.
     */
    fun onReaderStateChange(
        reader: ReaderSidePaneReader,
        tab: ReaderSidePaneTab?,
        isListeningOffered: Boolean,
    ) {
        if (this.reader !== reader) return
        tab?.let { this.tab = it }
        this.isListeningOffered = isListeningOffered
    }

    // Why: the pane turns at once, so the selector doesn't snap back while the ViewModel's state comes round.
    // Why: a segmented button takes a tap on the side already shown too, which is no choice to save or report.
    fun select(tab: ReaderSidePaneTab) {
        val reader = reader ?: return
        if (this.tab == tab) return
        this.tab = tab
        reader.onTabSelect(tab)
    }

    fun listen() {
        reader?.onListenClick()
    }
}
