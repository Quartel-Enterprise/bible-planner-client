package com.quare.bibleplanner.core.covers.fixture

import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId

internal val bookSlugs: Map<BookId, String> = mapOf(
    BookId.JDG to "judges",
    BookId.RUT to "ruth",
    BookId.AMO to "amos",
    // Why: a book the made-up index doesn't have.
    BookId.GEN to "genesis",
)

internal fun findTestBookId(slug: String): BookId? = bookSlugs.entries.find { it.value == slug }?.key

/*
 * Why: a tiny Lottie file made up for these tests: a still fill, half transparent, a still line, and a fill whose
 * colour moves from one to the other with its own easing. It draws nothing of the real covers.
 */
internal fun lottieJson(
    name: String,
    fill: String = "1,0,0",
    stroke: String = "0,1,0",
    animatedFrom: String = "0,0,1",
    animatedTo: String = "0.5,0,0",
): String = """{"v":"5.7.4","fr":30,"ip":0,"op":60,"w":4,"h":6,"nm":"$name",""" +
    """"markers":[{"cm":"loop","tm":0,"dr":60}],"layers":[{"ty":4,"nm":"São João","shapes":[""" +
    """{"ty":"sh","c":true,"ks":{"a":0,"k":[1,0,0]}},""" +
    """{"ty":"fl","c":{"a":0,"k":[$fill,0.5]},"o":{"a":0,"k":100}},""" +
    """{"ty":"st","c":{"a":0,"k":[$stroke,1]},"w":{"a":0,"k":2}},""" +
    """{"ty":"fl","c":{"a":1,"k":[""" +
    """{"t":0,"s":[$animatedFrom,1],"i":{"x":[0.58],"y":[1]},"o":{"x":[0.42],"y":[0]}},""" +
    """{"t":30,"s":[$animatedTo,0.25]}]}}]}]}"""

// Why: the same file with the luminance of each colour worked out by hand: 0.2126 R + 0.7152 G + 0.0722 B.
internal fun greyLottieJson(name: String): String = lottieJson(
    name = name,
    fill = "0.2126,0.2126,0.2126",
    stroke = "0.7152,0.7152,0.7152",
    animatedFrom = "0.0722,0.0722,0.0722",
    animatedTo = "0.1063,0.1063,0.1063",
)

internal fun bookModel(
    id: BookId,
    chapters: List<BookChapterModel>,
): BookDataModel = BookDataModel(
    id = id,
    chapters = chapters,
    isRead = false,
    isFavorite = false,
)

internal fun readChapter(
    number: Int,
    readAt: Long?,
): BookChapterModel = BookChapterModel(
    number = number,
    verses = emptyList(),
    isRead = true,
    readUpdatedAt = readAt,
)

internal fun unreadChapter(number: Int): BookChapterModel = BookChapterModel(
    number = number,
    verses = emptyList(),
    isRead = false,
    readUpdatedAt = null,
)
