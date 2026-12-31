package com.quare.bibleplanner.android.feature.bookfinale

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.cover.CoverCheckBadge
import com.quare.bibleplanner.android.designsystem.cover.CoverImage
import com.quare.bibleplanner.android.designsystem.cover.canReplayFinale
import com.quare.bibleplanner.android.designsystem.cover.rememberCoverCompositions
import com.quare.bibleplanner.android.designsystem.cover.rememberIsReducedMotion
import com.quare.bibleplanner.android.designsystem.cover.replayFinaleOnClick
import com.quare.bibleplanner.android.designsystem.cover.toCoverSegment
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState
import software.quare.loadable.valueOrNull

private val checkSize = 34.dp
private val checkPadding = 14.dp

// Why: only a cover that is drawn can tell its finale ended, so its place stays empty until the files are read.
@Composable
internal fun BookFinaleCoverImage(
    bookId: BookId,
    state: BookFinaleUiState.Loaded?,
    onEvent: (BookFinaleUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val compositions = rememberCoverCompositions(
        bookId = bookId,
        kind = CoverKind.BOOK_HEADER,
    ).valueOrNull()
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        if (state == null || compositions == null) return@Box
        val isMoving = state.areCoverAnimationsEnabled && !rememberIsReducedMotion()
        CoverImage(
            compositions = compositions,
            readShare = state.cover.readShare,
            segment = state.cover.toCoverSegment(state.isFinalePlaying),
            isMoving = isMoving,
            modifier = Modifier
                .fillMaxSize()
                .replayFinaleOnClick(
                    isEnabled = state.cover.canReplayFinale(
                        isMoving = isMoving,
                        isFinalePlaying = state.isFinalePlaying,
                    ),
                    bookName = bookId.getBookName(),
                    onReplay = { onEvent(BookFinaleUiEvent.OnCoverClick) },
                ),
            initialReadShare = state.initialReadShare,
            onFinaleEnd = { onEvent(BookFinaleUiEvent.OnFinaleEnd) },
        )
        if (state.cover.isCheckVisible) {
            CoverCheckBadge(
                size = checkSize,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(checkPadding),
            )
        }
    }
}
