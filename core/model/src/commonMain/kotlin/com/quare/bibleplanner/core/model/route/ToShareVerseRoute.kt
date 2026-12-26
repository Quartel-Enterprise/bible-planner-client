package com.quare.bibleplanner.core.model.route

// Why: the image composer has a ShareVerseViewModel of its own on every platform, built from the passage's share route.
fun ShareVerseImageNavRoute.toShareVerseRoute(): ShareVerseNavRoute = ShareVerseNavRoute(
    bookId = bookId,
    chapterNumber = chapterNumber,
    verseNumbers = verseNumbers,
    phraseQuote = phraseQuote,
)
