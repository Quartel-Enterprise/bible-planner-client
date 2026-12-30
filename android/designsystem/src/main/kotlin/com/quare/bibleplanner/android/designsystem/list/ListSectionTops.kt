package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import kotlin.math.roundToInt

/*
 * Why: a layout that puts several sections in one tall item (two columns side by side) still has to say which section
 * is at the top of the list. A place is read from the leading sections, the first column's, while any may be scrolled
 * to.
 */
@Stable
class ListSectionTops {
    private val tops = mutableMapOf<Any, Int>()
    private val leadingKeys = mutableSetOf<Any>()

    // Why: applied to each section, a direct child of a column that starts at the item's top.
    fun track(
        key: Any,
        isLeading: Boolean,
    ): Modifier = Modifier.onPlaced { coordinates ->
        setTop(
            key = key,
            top = coordinates.positionInParent().y.roundToInt(),
            isLeading = isLeading,
        )
    }

    internal fun setTop(
        key: Any,
        top: Int,
        isLeading: Boolean,
    ) {
        tops[key] = top
        if (isLeading) leadingKeys += key else leadingKeys -= key
    }

    // Why: a section that is hidden now would otherwise still be found where it was.
    fun forget(key: Any) {
        tops -= key
        leadingKeys -= key
    }

    internal fun getTop(key: Any): Int? = tops[key]

    // Why: a section another layout placed keeps its top here, so only the ones the item holds now count.
    internal fun findPlace(
        offset: Int,
        shownKeys: List<*>,
    ): ListPlace? = tops
        .filter { (key, top) -> key in leadingKeys && key in shownKeys && top <= offset }
        .maxByOrNull { (_, top) -> top }
        ?.let { (key, top) ->
            ListPlace(
                itemKey = key,
                offset = offset - top,
            )
        }
}
