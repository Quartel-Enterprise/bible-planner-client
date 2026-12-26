package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

// Why: quote is the passage's text, empty until it loads, and isPhraseQuote whether it is a phrase of the verses.
@Serializable
internal data class VerseNoteState(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
    val quote: String,
    val isPhraseQuote: Boolean,
    val text: String,
    val isSaveEnabled: Boolean,
    val isExisting: Boolean,
    val isConfirmingDelete: Boolean,
)
