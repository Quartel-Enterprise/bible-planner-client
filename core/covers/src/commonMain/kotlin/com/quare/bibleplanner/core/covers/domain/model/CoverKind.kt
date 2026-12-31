package com.quare.bibleplanner.core.covers.domain.model

enum class CoverKind {
    // Why: a book's cover in the list of books, upright, 400 x 600.
    BOOK,

    // Why: the same scene drawn wide, 640 x 480, for the top of the book's page. Anchored to its bottom when it is cut.
    BOOK_HEADER,

    // Why: the cover of the book's series of episodes, 640 x 360, always in full color and with no finale.
    SERIES,
}
