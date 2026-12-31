package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.cover.replayFinaleOnClick
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedCoverBoundsOf
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookPageCover
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookPageCoverImage
import com.quare.bibleplanner.android.feature.bookdetails.cover.CoverPassagesLine
import com.quare.bibleplanner.android.feature.bookdetails.cover.rememberIsFinaleStarted
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState

private const val CARD_ASPECT_RATIO = 16f / 9f
private val cardShape = RoundedCornerShape(24.dp)
private val checkSize = 34.dp
private val checkPadding = 14.dp

// Why: the upright half has little to scroll and keeps its bar, so here the cover stays a card and never folds.
@Composable
internal fun BookDetailsTabletopCoverSection(
    state: BookDetailsUiState.Success,
    cover: BookPageCover,
    scrollState: ScrollState,
    transitionScopes: TransitionScopes?,
    onEvent: (BookDetailsUiEvent) -> Unit,
) {
    var isOnScreen by remember { mutableStateOf(true) }
    val isFinaleStarted = rememberIsFinaleStarted(
        isFinalePlaying = state.isFinalePlaying,
        isCoverOpen = { scrollState.value == 0 },
        scrollToTop = { scrollState.animateScrollTo(0) },
    )
    Column {
        BookPageCoverImage(
            cover = cover,
            isFinalePlaying = isFinaleStarted,
            isPaused = !isOnScreen,
            getCheckSize = { checkSize },
            getCheckPadding = { checkPadding },
            onFinaleEnd = { onEvent(BookDetailsUiEvent.OnFinaleEnd) },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CARD_ASPECT_RATIO)
                // Why: the bounds are cut to the half that scrolls, and are empty once the cover left it.
                .onGloballyPositioned { coordinates -> isOnScreen = coordinates.boundsInWindow().height > 0f }
                .sharedCoverBoundsOf(
                    transitionScopes = transitionScopes,
                    bookIdName = state.id.name,
                ).clip(cardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .replayFinaleOnClick(
                    isEnabled = cover.canReplayFinale(state.isFinalePlaying),
                    bookName = state.id.getBookName(),
                    onReplay = { onEvent(BookDetailsUiEvent.OnCoverClick) },
                ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        CoverPassagesLine(
            state = state,
            onEvent = onEvent,
        )
    }
}
