package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.quare.bibleplanner.android.designsystem.readerpane.LocalReaderSidePane
import com.quare.bibleplanner.android.designsystem.readerpane.ReaderSidePaneReader
import com.quare.bibleplanner.android.designsystem.readerpane.ReaderSidePaneTab
import com.quare.bibleplanner.core.chapterlistening.domain.model.ReaderSidePanel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningEntrySource
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

/*
 * Why: the pane beside a wide reader is the chapter study's screen, so the two meet in the root's ReaderSidePaneState.
 * The reader mirrors what its listening ViewModel chose into it, takes the selector's taps and the pane's listen
 * button, and tells the ViewModel whether a pane is there to turn, when it first shows too, since each new ViewModel
 * starts with none. A verse selection takes the pane's place, and the pane then isn't shown.
 */
@Composable
internal fun ReaderSidePaneLinkEffect(
    state: ReadUiState,
    listening: ReadListeningUiState,
    listState: LazyListState,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    val pane = LocalReaderSidePane.current
    // Why: in vertical reading the header keeps the route's chapter, so listening starts the one scrolled into view.
    val visibleChapter = rememberVisibleChapter(
        chapters = (state.content as? ReadContentUiState.Success)?.chapters.orEmpty(),
        listState = listState,
        leadingItemCount = if (state.isLoadingPreviousChapter) CHAPTER_SKELETON_ITEM_COUNT else 0,
        isChapterStudyBeside = state.isChapterStudyBeside,
    )?.chapter
    val currentVisibleChapter by rememberUpdatedState(
        ChapterLocationModel(
            bookId = visibleChapter?.bookId ?: state.header.bookId,
            chapterNumber = visibleChapter?.chapterNumber ?: state.header.chapterNumber,
        ),
    )
    val currentOnListeningEvent by rememberUpdatedState(onListeningEvent)
    val reader = remember {
        object : ReaderSidePaneReader {
            override fun onTabSelect(tab: ReaderSidePaneTab) {
                currentOnListeningEvent(ReadListeningUiEvent.OnSidePanelSelect(tab.toPanel()))
            }

            override fun onListenClick() {
                currentOnListeningEvent(
                    ReadListeningUiEvent.OnListenClick(
                        chapter = currentVisibleChapter,
                        source = ListeningEntrySource.SIDE_PANEL,
                    ),
                )
            }
        }
    }
    DisposableEffect(pane) {
        pane.attach(reader)
        onDispose { pane.detach(reader) }
    }
    val tab = listening.sidePanel?.toTab()
    /*
     * Why: there is nothing to read aloud from a chapter that failed to load, so its pane stays the study alone. A
     * chapter still loading counts as offered, or the pane would turn to the study and back on every chapter opened.
     */
    val isListeningOffered = listening.isAvailable && state.content !is ReadContentUiState.Error
    SideEffect {
        pane.onReaderStateChange(
            reader = reader,
            tab = tab,
            isListeningOffered = isListeningOffered,
        )
    }
    // Why: a pane that stays the study alone can't take the player, so listening still opens the player's sheet.
    val canPaneShowPlayer = pane.isShown && isListeningOffered
    LaunchedEffect(canPaneShowPlayer) {
        onListeningEvent(ReadListeningUiEvent.OnSidePanelAvailabilityChange(canPaneShowPlayer))
    }
}

private fun ReaderSidePaneTab.toPanel(): ReaderSidePanel = if (this == ReaderSidePaneTab.STUDY) {
    ReaderSidePanel.STUDY
} else {
    ReaderSidePanel.LISTEN
}

private fun ReaderSidePanel.toTab(): ReaderSidePaneTab = if (this == ReaderSidePanel.STUDY) {
    ReaderSidePaneTab.STUDY
} else {
    ReaderSidePaneTab.LISTEN
}

// Why: with the full player in the pane beside it, a reader drops its mini player instead of showing the session twice.
@Composable
internal fun rememberMiniPlayer(listening: ReadListeningUiState): ListeningPlayerUiModel? =
    listening.miniPlayer?.takeUnless { LocalReaderSidePane.current.isShowingPlayer }
