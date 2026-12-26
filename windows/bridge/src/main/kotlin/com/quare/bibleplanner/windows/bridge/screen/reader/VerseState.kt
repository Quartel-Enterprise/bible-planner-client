package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import kotlinx.serialization.Serializable

// Why: heading is the title of the section the verse starts. noteIcon is on the first verse a note covers.
@Serializable
internal data class VerseState(
    val number: Int,
    val heading: String?,
    val text: String,
    val isSelected: Boolean,
    val highlight: HighlightColorState?,
    val highlightRanges: List<HighlightRangeState>,
    val selectedPhrase: PhraseSpanState?,
    val noteIcon: NoteIcon,
)
