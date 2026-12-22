package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
    if (tabletopFold != null) {
        ReadTabletopScreen(
            state = state,
            listening = shownListening,
            listState = listState,
            fold = tabletopFold,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
    } else if (LocalIsWideLayout.current) {
        ReadWideScreen(
            state = state,
            listening = shownListening,
            listState = listState,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
    } else {
        ReadNarrowScreen(
            state = state,
            listening = shownListening,
            listState = listState,
            isPane = isPane,
            // Why: only a phone held upright is short of room in its bar.
            isAppearanceInMenu = !isPane && windowSize.width <= windowSize.height,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
    }
}
