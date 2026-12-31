package com.quare.bibleplanner.feature.bookfinale.presentation.model

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookId

sealed interface BookFinaleUiState {
    data object Loading : BookFinaleUiState

    data class Loaded(
        val bookId: BookId,
        val cover: BookCoverPresentationModel,
        // Why: the share the color rises from, since the sheet opens with the last chapter already read.
        val initialReadShare: Float,
        // Why: true until the screen tells OnFinaleEnd, and again when the person asks for it with a tap.
        val isFinalePlaying: Boolean,
        // Why: the person's switch alone; each UI adds the system's own request for less motion.
        val areCoverAnimationsEnabled: Boolean,
        // Why: without the book's name ("3:15–17"). The finale's would give it away, and joins once it was seen.
        val coverPassages: List<String>,
    ) : BookFinaleUiState
}
