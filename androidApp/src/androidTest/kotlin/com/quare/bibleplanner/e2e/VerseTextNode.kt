package com.quare.bibleplanner.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.text.TextLayoutResult

private const val VERSE = "WEB Gn 1:3"

// Why: the row merges its number and its words, and only the words' own node answers for where a word is.
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.verseText(): SemanticsNodeInteraction = onAllNodes(
    matcher = hasText(VERSE) and SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
    useUnmergedTree = true,
).onFirst()

internal fun SemanticsNodeInteraction.getPointInWord(offset: Int): Offset =
    getTextLayout().getBoundingBox(offset).center

// Why: a handle hangs under the line, right below where the phrase starts or ends.
internal fun SemanticsNodeInteraction.getPointBelowOffset(offset: Int): Offset =
    getTextLayout().getBoundingBox(offset - 1).bottomRight

private fun SemanticsNodeInteraction.getTextLayout(): TextLayoutResult {
    val layouts = mutableListOf<TextLayoutResult>()
    fetchSemanticsNode()
        .config[SemanticsActions.GetTextLayoutResult]
        .action
        ?.invoke(layouts)
    return layouts.single()
}
