package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.LazyListItemInfo

/*
 * Why: the bottom bar comes back where the text ends, and its return takes room from the list. The end is measured
 * against the room the list has with the bar away, so the bar's own coming and going never changes the answer and it
 * can't flicker there. The slack is how far below the screen the end may go and still count. The bar may cover the
 * last verses whole, which the list then no longer reports, so the heights they had are kept to tell how far below the
 * end still is.
 */
internal class ChapterTextEnd(
    private val lastVerseIndex: Int,
) {
    private val itemHeights = mutableMapOf<Int, Int>()

    fun isOnScreen(
        visibleItems: List<LazyListItemInfo>,
        viewportEnd: Int,
        bottomBarRoom: Float,
        slack: Float,
    ): Boolean {
        // Why: another font, version or width measures every verse anew, so the heights kept no longer hold.
        if (visibleItems.any { item ->
                itemHeights.getOrDefault(item.index, item.size) != item.size
            }
        ) {
            itemHeights.clear()
        }
        visibleItems.forEach { item -> itemHeights[item.index] = item.size }
        val lastTextItem = visibleItems.lastOrNull { item -> item.index <= lastVerseIndex }
            // Why: with only what follows the text in view, its end is already above.
            ?: return visibleItems.isNotEmpty()
        val screenEnd = viewportEnd + bottomBarRoom + slack
        var textEnd = lastTextItem.offset + lastTextItem.size
        for (index in lastTextItem.index + 1..lastVerseIndex) {
            if (textEnd > screenEnd) return false
            textEnd += itemHeights[index] ?: return false
        }
        return textEnd <= screenEnd
    }
}
