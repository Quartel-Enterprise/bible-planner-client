package com.quare.bibleplanner.feature.bookdetails.fixture

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.model.book.BookId

// Ruth 3:15–17
internal val ruthScenePassage = passage(
    bookId = BookId.RUT,
    chapterNumber = 3,
    startVerse = 15,
    endVerse = 17,
    isChapterRead = true,
)

// Ruth 4:17–22, which is only told once the finale was seen
internal val ruthFinalePassage = passage(
    bookId = BookId.RUT,
    chapterNumber = 4,
    startVerse = 17,
    endVerse = 22,
    isChapterRead = true,
)

internal val halfReadRuth = coverState(
    bookId = BookId.RUT,
    readShare = 0.5f,
    finale = BookFinaleState.NOT_FINISHED,
)

internal val finishedRuth = coverState(
    bookId = BookId.RUT,
    readShare = 1f,
    finale = BookFinaleState.WAITING_TO_BE_SEEN,
)

internal val seenRuth = finishedRuth.copy(finale = BookFinaleState.SEEN)

internal fun coverState(
    bookId: BookId,
    readShare: Float,
    finale: BookFinaleState,
): BookCoverState = BookCoverState(
    bookId = bookId,
    readShare = readShare,
    finale = finale,
)

internal fun passage(
    bookId: BookId,
    chapterNumber: Int,
    startVerse: Int,
    endVerse: Int?,
    isChapterRead: Boolean,
): ScripturePassage = ScripturePassage(
    bookId = bookId,
    chapterNumber = chapterNumber,
    startVerse = startVerse,
    endVerse = endVerse,
    isChapterRead = isChapterRead,
)
