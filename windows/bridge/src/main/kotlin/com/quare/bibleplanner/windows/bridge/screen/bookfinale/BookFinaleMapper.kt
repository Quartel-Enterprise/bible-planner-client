package com.quare.bibleplanner.windows.bridge.screen.bookfinale

import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState
import com.quare.bibleplanner.windows.bridge.screen.cover.toState

internal class BookFinaleMapper {
    fun mapState(state: BookFinaleUiState): BookFinaleState = BookFinaleState(
        loaded = when (state) {
            BookFinaleUiState.Loading -> null

            is BookFinaleUiState.Loaded -> LoadedBookFinaleState(
                bookId = state.bookId.name,
                cover = state.cover.toState(),
                initialReadShare = state.initialReadShare,
                isFinalePlaying = state.isFinalePlaying,
                areCoverAnimationsEnabled = state.areCoverAnimationsEnabled,
                coverPassages = state.coverPassages,
            )
        },
    )

    fun mapEvent(event: BookFinaleEvent): BookFinaleUiEvent = when (event) {
        BookFinaleEvent.EndFinale -> BookFinaleUiEvent.OnFinaleEnd
        BookFinaleEvent.FailCover -> BookFinaleUiEvent.OnCoverFail
        BookFinaleEvent.ReplayFinale -> BookFinaleUiEvent.OnCoverClick
        BookFinaleEvent.Continue -> BookFinaleUiEvent.OnContinueClick
        BookFinaleEvent.Close -> BookFinaleUiEvent.OnDismiss
    }
}
