package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.BottomAppBarScrollBehavior
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection

/*
 * Why: lastVerseIndex is null where the text has no end to act on: vertical reading, whose chapters end with their own
 * read pill, or a chapter still loading.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberBottomBarScrollConnection(
    scrollBehavior: BottomAppBarScrollBehavior,
    listState: LazyListState,
    lastVerseIndex: Int?,
    getBottomBarRoom: () -> Float,
): NestedScrollConnection {
    val connection = remember(
        scrollBehavior,
        listState,
        lastVerseIndex,
    ) {
        val textEnd = lastVerseIndex?.let(::ChapterTextEnd)
        BottomBarScrollConnection(
            scrollBehavior = scrollBehavior,
            isTextEndOnScreen = {
                val layoutInfo = listState.layoutInfo
                val bottomBarRoom = getBottomBarRoom()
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
