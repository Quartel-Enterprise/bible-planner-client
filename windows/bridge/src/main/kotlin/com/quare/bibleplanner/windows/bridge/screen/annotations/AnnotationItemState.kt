package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import kotlinx.serialization.Serializable

/*
 * Why: key is what the app sends back. text is empty when the version isn't downloaded, note is null without one and
 * empty in one only written by hand, and phrases is empty when only whole verses are highlighted.
 */
@Serializable
internal data class AnnotationItemState(
    val key: String,
    val bookId: String,
    val chapterNumber: Int,
    val verseNumbers: String,
    val versionAbbreviation: String,
    val text: String,
    val color: HighlightColorState?,
    val isSaved: Boolean,
    val note: String?,
    val isHandwritten: Boolean,
    val phrases: List<AnnotationPhraseState>,
)
