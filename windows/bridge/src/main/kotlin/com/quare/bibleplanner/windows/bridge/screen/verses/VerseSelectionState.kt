package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

/*
 * Why: verseNumbers is written as every UI does ("1-3, 5"). lockedColorKeys has the presets only Pro can use, and
 * canCreateColors is false for a free user, whom the picker takes to the paywall. activeColorKey is null unless every
 * selected verse has the same color, picker while no color is being made, and phraseQuote while whole verses are selected.
 */
@Serializable
internal data class VerseSelectionState(
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
    val verseCount: Int,
    val presets: List<HighlightColorState>,
    val lockedColorKeys: List<String>,
    val customColors: List<HighlightColorState>,
    val canCreateColors: Boolean,
    val picker: ColorPickerState?,
    val activeColorKey: String?,
    val isSaved: Boolean,
    val hasNote: Boolean,
    val phraseQuote: String?,
)
