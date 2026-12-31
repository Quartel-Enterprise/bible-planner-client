package com.quare.bibleplanner.feature.bookdetails.fixture

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverVerses
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId

// Why: the chapters of the tests' books have no time, and a book read before the times were kept counts as the oldest.
internal const val COMPLETED_AT = 0L

internal val finishedRuth = book(
    id = BookId.RUT,
    chaptersRead = listOf(true, true, true, true),
)

internal val halfReadRuth = book(
    id = BookId.RUT,
    chaptersRead = listOf(false, false, true, true),
)

// The scene is Ruth 3:15–17, and the finale Ruth 4:17–22, which is only told once it was seen.
internal val ruthVerses = BookCoverVerses(
    scene = listOf(
        coverVerses(
            chapterNumber = 3,
            verses = 15..17,
        ),
    ),
    finale = listOf(
        coverVerses(
            chapterNumber = 4,
            verses = 17..22,
        ),
    ),
)

internal val ruthScenePassage = ScripturePassage(
    bookId = BookId.RUT,
    chapterNumber = 3,
    startVerse = 15,
    endVerse = 17,
    isChapterRead = true,
)

internal val unfinishedCover = BookCoverPresentationModel(
    readShare = 0.5f,
    isCheckVisible = false,
    isFinaleVisible = false,
)

internal val finishedCover = BookCoverPresentationModel(
    readShare = 1f,
    isCheckVisible = true,
    isFinaleVisible = false,
)

internal val seenCover = finishedCover.copy(isFinaleVisible = true)

internal fun coverVerses(
    chapterNumber: Int,
    verses: IntRange,
): CoverVerses = CoverVerses(
    chapterNumber = chapterNumber,
    startVerse = verses.first,
    endVerse = verses.last,
)

internal fun book(
    id: BookId,
    chaptersRead: List<Boolean>,
): BookDataModel = BookDataModel(
    id = id,
    chapters = chaptersRead.mapIndexed { index, isRead ->
        chapter(
            number = index + 1,
            isRead = isRead,
        )
    },
    isRead = chaptersRead.all { it },
    isFavorite = false,
)
