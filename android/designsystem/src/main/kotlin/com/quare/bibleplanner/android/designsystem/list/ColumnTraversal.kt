package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex

private const val SECTION_TRAVERSAL_STEP = 1000f

fun Modifier.columnSectionTitleTraversal(sectionIndex: Int): Modifier = semantics {
    traversalIndex = getSectionTraversalIndex(sectionIndex)
}

/*
 * Why: the rows are laid out interleaved to draw two columns, so a screen reader and the Tab key are told the
 * reading order instead: down the first column, then down the second.
 */
fun Modifier.columnRowTraversal(
    sectionIndex: Int,
    readingIndex: Int,
): Modifier = semantics {
    isTraversalGroup = true
    traversalIndex = getSectionTraversalIndex(sectionIndex) + 1 + readingIndex
}

// Why: every section's title and rows sort after the section before it, whatever order its rows were laid out in.
fun getSectionTraversalIndex(sectionIndex: Int): Float = (sectionIndex + 1) * SECTION_TRAVERSAL_STEP
