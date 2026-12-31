package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState

/*
 * Why: the mapping of BookFinalePresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun BookFinaleUiState.toJs(): JsBookFinaleState? = when (this) {
    BookFinaleUiState.Loading -> null

    is BookFinaleUiState.Loaded -> JsBookFinaleState(
        bookId = bookId.name,
        cover = cover.toJs(),
        initialReadShare = initialReadShare.toDouble(),
        isFinalePlaying = isFinalePlaying,
        areCoverAnimationsEnabled = areCoverAnimationsEnabled,
        coverPassages = coverPassages.toTypedArray(),
    )
}
