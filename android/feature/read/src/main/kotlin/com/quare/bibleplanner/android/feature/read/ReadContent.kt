package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

@Composable
internal fun ReadContent(
    state: ReadUiState,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    // Why: there is nothing to read aloud until the chapter text is downloaded.
    val shownListening = if (state.content is ReadContentUiState.Success) {
        listening
    } else {
        listening.copy(isAvailable = false)
    }
    // Why: a posture or a width change swaps the layout, which must keep the reading position.
    val listState = rememberLazyListState()
    // Why: a finger that holds a word opens the panel, which may swap the layout, and goes on over the new one's verses.
    val verseTextPlacements = remember(listState) { VerseTextPlacements(listState) }
    KeepPhraseInViewEffect(
        state = state,
        listState = listState,
    )
    ReaderSidePaneLinkEffect(
        state = state,
        listening = listening,
        listState = listState,
        onListeningEvent = onListeningEvent,
    )
    val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
    val windowSize = LocalWindowInfo.current.containerSize
    val windowWidth = with(LocalDensity.current) { windowSize.width.toDp() }
    // Why: the phone layout in a window this wide is a pane, beside the study or in a half of a foldable.
    val isPane = windowWidth >= foldLayoutMinWidth
    val noteMargin = remember { NoteMarginState() }
    val hasSelection = remember(state.content, state.phraseSelection) { state.hasSelection() }
    // Why: the selected verses' panel takes the margin's place, even in a window with room for both.
    val isMarginAllowed = !hasSelection && !state.isChapterStudyBeside
    // Why: another window or the study wraps and places the verses anew, so what the margin took before says nothing.
    val noteMarginHeights = remember(windowSize, state.isChapterStudyBeside) { NoteMarginHeights() }
    val readerLayout: @Composable (noteMarginPage: NoteMarginPlacement?) -> Unit = { noteMarginPage ->
        if (tabletopFold != null) {
            ReadTabletopScreen(
                state = state,
                listening = shownListening,
                listState = listState,
                verseTextPlacements = verseTextPlacements,
                fold = tabletopFold,
                onEvent = onEvent,
                onListeningEvent = onListeningEvent,
            )
        } else if (noteMarginPage == null && LocalIsWideLayout.current) {
            ReadWideScreen(
                state = state,
                listening = shownListening,
                listState = listState,
                verseTextPlacements = verseTextPlacements,
                noteMargin = noteMargin.takeIf { isMarginAllowed },
                onEvent = onEvent,
                onListeningEvent = onListeningEvent,
            )
        } else {
            ReadNarrowScreen(
                state = state,
                listening = shownListening,
                listState = listState,
                verseTextPlacements = verseTextPlacements,
                isPane = isPane,
                noteMarginPage = noteMarginPage,
                // Why: only a phone held upright is short of room in its bar.
                isAppearanceInMenu = !isPane && windowSize.width <= windowSize.height,
                onEvent = onEvent,
                onListeningEvent = onListeningEvent,
            )
        }
    }
    CompositionLocalProvider(
        LocalNoteMarginHeightsUse provides NoteMarginHeightsUse(
            heights = noteMarginHeights,
            isRoomKept = hasSelection,
        ),
    ) {
        if (LocalWindowFold.current?.isHalfOpened == true) {
            BoxWithConstraints {
                val noteMarginPage = rememberNoteMarginPage(
                    state = noteMargin,
                    readUiState = state,
                    readerWidth = maxWidth,
                )
                readerLayout(noteMarginPage)
            }
        } else {
            // Why: only a hinge needs the reader's own width, and measuring it draws the screen a second time.
            readerLayout(null)
        }
    }
}
