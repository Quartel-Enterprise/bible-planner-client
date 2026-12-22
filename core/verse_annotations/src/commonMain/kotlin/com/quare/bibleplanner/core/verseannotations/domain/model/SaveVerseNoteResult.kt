package com.quare.bibleplanner.core.verseannotations.domain.model

enum class SaveVerseNoteResult {
    SAVED,

    // Why: nothing was written, so what the user drew stays on the canvas for them to shorten.
    DRAWING_TOO_LARGE,
}
