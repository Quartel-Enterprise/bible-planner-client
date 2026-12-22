package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.VerseFocusUiModel
import com.quare.bibleplanner.feature.read.presentation.screen.findVerseItemIndex

private val topMargin = 24.dp

/*
 * Why: the panel that opens beside the text narrows it, which wraps the verses again and may push the held words out of
 * a low window, such as a phone on its side. Only the width counts: the height also changes as the top bar collapses.
 */
@Composable
internal fun KeepPhraseInViewEffect(
    state: ReadUiState,
    listState: LazyListState,
) {
    val currentState by rememberUpdatedState(state)
    val topMarginPx by rememberUpdatedState(with(LocalDensity.current) { topMargin.toPx() })
    LaunchedEffect(listState) {
        var lastWidth: Int? = null
        snapshotFlow { listState.layoutInfo.viewportSize.width }.collect { width ->
            val isWidthChanged = lastWidth != null && lastWidth != width
            lastWidth = width
            val index = currentState.getPhraseItemIndex()
            if (isWidthChanged && index != null && !listState.isWholeItemShown(index)) {
                listState.scrollToItem(index)
                listState.scrollBy(-topMarginPx)
            }
        }
    }
}

private fun ReadUiState.getPhraseItemIndex(): Int? {
    val phrase = phraseSelection ?: return null
    val chapters = (content as? ReadContentUiState.Success)?.chapters ?: return null
    return findVerseItemIndex(
        chapters = chapters,
        leadingItemCount = if (isLoadingPreviousChapter) CHAPTER_SKELETON_ITEM_COUNT else 0,
        isChapterStudyBeside = isChapterStudyBeside,
        focus = VerseFocusUiModel(
            bookId = phrase.chapter.bookId,
            chapterNumber = phrase.chapter.chapterNumber,
            verseNumbers = listOf(phrase.start.verseNumber),
        ),
    )
}

private fun LazyListState.isWholeItemShown(index: Int): Boolean {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
    val bottom = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
    return item.offset >= layoutInfo.viewportStartOffset && item.offset + item.size <= bottom
}
