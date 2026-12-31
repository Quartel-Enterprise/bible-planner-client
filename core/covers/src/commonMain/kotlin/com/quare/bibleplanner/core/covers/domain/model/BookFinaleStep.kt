package com.quare.bibleplanner.core.covers.domain.model

enum class BookFinaleStep {
    NOT_STARTED,
    PLAYING,
    OVER,

    // Why: the cover couldn't be drawn, so nobody saw the finale, and it waits for the next visit.
    NOT_DRAWN,
}
