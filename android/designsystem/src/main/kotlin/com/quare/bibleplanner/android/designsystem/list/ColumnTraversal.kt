package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex

// Why: far more than the rows a section can have, and small enough for a Float to count every row of every section.
private const val SECTION_TRAVERSAL_STEP = 100_000f

fun Modifier.columnSectionTitleTraversal(sectionIndex: Int): Modifier = semantics {
    traversalIndex = getSectionTraversalIndex(sectionIndex)
}

// Why: a grid is read line by line, as it is laid out, so its cards only have to come after their section's title.
fun Modifier.columnSectionItemTraversal(sectionIndex: Int): Modifier = semantics {
    traversalIndex = getSectionTraversalIndex(sectionIndex) + 1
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
private fun getSectionTraversalIndex(sectionIndex: Int): Float = (sectionIndex + 1) * SECTION_TRAVERSAL_STEP
