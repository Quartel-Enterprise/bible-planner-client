package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.BottomAppBarScrollBehavior
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel

/*
 * Why: pagedChapter is null where the text has no end to act on: vertical reading, whose chapters end with their own
 * read pill, or a chapter still loading.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberBottomBarScrollConnection(
    scrollBehavior: BottomAppBarScrollBehavior,
    listState: LazyListState,
    pagedChapter: ReadChapterUiModel?,
    getBottomBarRoom: () -> Float,
): NestedScrollConnection {
    // Why: paged reading lists one chapter, its header first, so its last verse is at the verses' count.
    val lastVerseIndex = pagedChapter?.verses?.size
    // Why: the connection outlives the composition that built it, and the insets the room reads may change.
    val currentGetBottomBarRoom by rememberUpdatedState(getBottomBarRoom)
    // Why: the heights kept belong to one chapter, and the next one may have as many verses.
    val connection = remember(
        scrollBehavior,
        listState,
        pagedChapter?.chapter,
        lastVerseIndex,
    ) {
        val textEnd = lastVerseIndex?.let(::ChapterTextEnd)
        BottomBarScrollConnection(
            scrollBehavior = scrollBehavior,
            isTextEndOnScreen = {
                val layoutInfo = listState.layoutInfo
                val bottomBarRoom = currentGetBottomBarRoom()
                val isBottomBarShown = scrollBehavior.state.heightOffset >= 0f
                textEnd?.isOnScreen(
                    visibleItems = layoutInfo.visibleItemsInfo,
                    viewportEnd = layoutInfo.viewportEndOffset,
                    bottomBarRoom = bottomBarRoom,
                    // Why: the bar follows the finger, so rocking at the end would otherwise pull it away and back.
                    slack = if (isBottomBarShown) bottomBarRoom else 0f,
                ) == true
            },
        )
    }
    LaunchedEffect(connection) {
        connection.revealBarAtTextEnd()
    }
    return connection
}
