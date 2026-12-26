package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

/*
 * Why: verseNumbers is written as every UI does ("1-3, 5"). presets has the ones this person can use, in the palette's
 * order, activeColorKey is null unless every selected verse has the same color, and phraseQuote is null while whole
 * verses are selected.
 */
@Serializable
internal data class VerseSelectionState(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
    val verseCount: Int,
    val presets: List<HighlightColorState>,
    val customColors: List<HighlightColorState>,
    val activeColorKey: String?,
    val isSaved: Boolean,
    val hasNote: Boolean,
    val phraseQuote: String?,
)
