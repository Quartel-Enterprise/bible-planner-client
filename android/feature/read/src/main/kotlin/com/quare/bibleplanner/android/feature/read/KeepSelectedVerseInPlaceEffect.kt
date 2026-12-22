package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember

/*
 * Why: notes taller than their verses leave with the margin and come back with it, which would move the verse just
 * touched from under the finger. The list keeps its first item still by itself, so it is told to keep this one instead.
 */
@Composable
internal fun KeepSelectedVerseInPlaceEffect(
    listState: LazyListState,
    selectedVerseKeys: List<String>,
    isMarginShown: Boolean,
) {
    val anchor = remember(listState) {
        SelectedVerseAnchor(
            isMarginShown = isMarginShown,
            verseKeys = selectedVerseKeys,
        )
    }
    // Why: before the list is measured without the margin, so what it last showed still says where the verse was.
    SideEffect {
        if (anchor.isMarginShown != isMarginShown) {
            val verseKeys = selectedVerseKeys.ifEmpty { anchor.verseKeys }
            listState.layoutInfo.visibleItemsInfo
                .firstOrNull { item -> item.key in verseKeys }
                ?.let { item ->
                    listState.requestScrollToItem(
                        index = item.index,
                        scrollOffset = -item.offset,
                    )
                }
        }
        anchor.isMarginShown = isMarginShown
        anchor.verseKeys = selectedVerseKeys
    }
}

private class SelectedVerseAnchor(
    var isMarginShown: Boolean,
    var verseKeys: List<String>,
)
