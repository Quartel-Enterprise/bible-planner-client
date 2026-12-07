package com.quare.bibleplanner.feature.books.presentation.model

sealed interface BookPassageVerseText {
    data object Loading : BookPassageVerseText

    // Why: no Bible version is downloaded yet, so the row asks for one; the reader still opens and offers the download.
    data object Unavailable : BookPassageVerseText

    /*
     * Why: a version is downloaded but there is no text to show (the read failed, or the translation omits the verse,
     * like Matthew 17:21), so the row shows none rather than asking for a download.
     */
    data object Hidden : BookPassageVerseText

    data class Loaded(
        val text: String,
    ) : BookPassageVerseText
}
