package com.quare.bibleplanner.feature.read.presentation.screen.content

import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel

// Why: each chapter lists a header and an end row around its verses.
private const val CHAPTER_HEADER_AND_END_ITEM_COUNT = 2

fun getChapterStartIndices(
    chapters: List<ReadChapterUiModel>,
    leadingItemCount: Int,
    isChapterStudyBeside: Boolean,
): List<Int> {
    /*
     * Why: must match the items the native reader lists, or the visible chapter and the verse scroll
     * target drift by one item per chapter.
     */
    val studyCardItemCount = if (shouldListChapterStudyCard(isChapterStudyBeside)) 1 else 0
    return chapters.runningFold(leadingItemCount) { start, chapter ->
        start + CHAPTER_HEADER_AND_END_ITEM_COUNT + chapter.verses.size + studyCardItemCount
    }
}

// Why: public so the native reader lists the same items getChapterStartIndices counts.
fun shouldListChapterStudyCard(isChapterStudyBeside: Boolean): Boolean = !isChapterStudyBeside
