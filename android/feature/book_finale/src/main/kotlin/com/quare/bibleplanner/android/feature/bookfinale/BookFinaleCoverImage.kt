package com.quare.bibleplanner.android.feature.bookfinale

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.cover.DeviceCover
import com.quare.bibleplanner.android.designsystem.cover.FinaleNotDrawnEffect
import com.quare.bibleplanner.android.designsystem.cover.WideCoverImage
import com.quare.bibleplanner.android.designsystem.cover.canReplayFinale
import com.quare.bibleplanner.android.designsystem.cover.compositionsOrNull
import com.quare.bibleplanner.android.designsystem.cover.rememberAreCoversMoving
import com.quare.bibleplanner.android.designsystem.cover.rememberDeviceCover
import com.quare.bibleplanner.android.designsystem.cover.replayFinaleOnClick
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState
import software.quare.loadable.valueOrNull

// Why: only a cover that is drawn can tell its finale ended, so its place stays empty until the files are read.
@Composable
internal fun BookFinaleCoverImage(
    bookId: BookId,
    state: BookFinaleUiState.Loaded?,
    onEvent: (BookFinaleUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cover = rememberDeviceCover(
        bookId = bookId,
        kind = CoverKind.BOOK_HEADER,
    ).valueOrNull()
    val compositions = cover?.compositionsOrNull
    FinaleNotDrawnEffect(
        isNotDrawn = state?.isFinalePlaying == true && cover == DeviceCover.Unreadable,
        onCoverFail = { onEvent(BookFinaleUiEvent.OnCoverFail) },
    )
    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        if (state == null || compositions == null) return@Box
        val isMoving = rememberAreCoversMoving(state.areCoverAnimationsEnabled)
        WideCoverImage(
            cover = state.cover,
            compositions = compositions,
            isMoving = isMoving,
            isFinalePlaying = state.isFinalePlaying,
            onFinaleEnd = { onEvent(BookFinaleUiEvent.OnFinaleEnd) },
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
        )
    }
}
