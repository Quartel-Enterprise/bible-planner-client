package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.runtime.Stable

/*
 * Why: a LazyListState keeps its place by the first visible item's key, and each layout of a screen shows other items
 * in the same list. A list at its top would follow its first item to wherever the next layout puts it, below the items
 * only that layout has, and an item the next layout lacks would leave a bare index that points somewhere else. The
 * keeper remembers the place across layouts, also through one that can't show it, until the list is scrolled.
 * An item that holds several others (a row of two columns) has the list of their keys as its own key.
 */
@Stable
class ListPlaceKeeper internal constructor(
    layoutName: String?,
    place: ListPlace?,
    keptPosition: ListPosition?,
) {
    private val topPosition = ListPosition(
        index = 0,
        offset = 0,
    )
    private val topPlace = ListPlace(
        itemKey = null,
        offset = 0,
    )

    internal var layoutName: String? = layoutName
        private set

    internal var pickedKey: Any? = null
    private var place: ListPlace? = place
    private var keptPosition: ListPosition? = keptPosition
    private var isSettling = false

    internal fun getPlace(
        position: ListPosition,
        itemKey: Any?,
        sectionTops: ListSectionTops?,
    ): ListPlace {
        val keptPlace = place?.takeIf { position == keptPosition }
        return when {
            keptPlace != null -> keptPlace

            itemKey == null || position == topPosition -> topPlace

            itemKey is List<*> -> sectionTops?.findPlace(position.offset) ?: ListPlace(
                itemKey = itemKey.firstOrNull(),
                offset = position.offset,
            )

            else -> ListPlace(
                itemKey = itemKey,
                offset = position.offset,
            )
        }
    }

    internal fun findPosition(
        place: ListPlace,
        itemKeys: List<Any?>,
        hasSectionTops: Boolean,
    ): ListPosition {
        val index = place.itemKey?.let { key ->
            itemKeys.indexOfFirst { itemKey -> itemKey == key || (itemKey is List<*> && key in itemKey) }
        } ?: -1
        return when {
            index < 0 -> topPosition

            // Why: where a section starts inside its item is only known once the new layout has placed it.
            hasSectionTops && itemKeys[index] is List<*> -> ListPosition(
                index = index,
                offset = 0,
            )

            else -> ListPosition(
                index = index,
                offset = place.offset,
            )
        }
    }

    internal fun onLayoutChange(
        layoutName: String,
        place: ListPlace,
        position: ListPosition,
    ) {
        this.layoutName = layoutName
        this.place = place
        keptPosition = position
        isSettling = true
    }

    internal fun getPlaceToSettle(): ListPlace? = place.takeIf { isSettling }

    // Why: the end of a list may stop it short of the place asked for, which is not the reader scrolling it.
    internal fun onSettled(position: ListPosition) {
        keptPosition = position
        isSettling = false
    }

    internal fun startAt(layoutName: String) {
        this.layoutName = layoutName
    }
}
