package com.quare.bibleplanner.core.covers.domain.model

enum class BookFinaleState {
    // Why: chapters are still unread, or one was unmarked: the finale must not show anywhere.
    NOT_FINISHED,

    // Why: every chapter is read and the finale never played: the cover is in full color, still without it.
    WAITING_TO_BE_SEEN,

    SEEN,
}
