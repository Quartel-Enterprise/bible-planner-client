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
    keptItemKey: Any?,
    pickedKey: Any?,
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

    // Why: a scroll on its way is stopped by each change, and one may come back to the same layout.
    var layoutChangeCount = 0
        private set

    internal var pickedKey: Any? = pickedKey
        private set
    private var place: ListPlace? = place
    private var keptPosition: ListPosition? = keptPosition
    private var keptItemKey: Any? = keptItemKey
    private var isSettling = false

    internal fun getPlace(
        position: ListPosition,
        itemKey: Any?,
        sectionTops: ListSectionTops?,
    ): ListPlace {
        /*
         * Why: a search can put another item at the same position, which is not the place kept anymore. Until the list
         * is laid out again it still reports the items of the layout before.
         */
        val isSameItem = isSettling || itemKey == null || itemKey == keptItemKey
        val keptPlace = place?.takeIf { position == keptPosition && isSameItem }
        return when {
            keptPlace != null -> keptPlace

            itemKey == null || position == topPosition -> topPlace

            itemKey is List<*> -> sectionTops?.findPlace(
                offset = position.offset,
                shownKeys = itemKey,
            ) ?: ListPlace(
                itemKey = itemKey.firstOrNull(),
                offset = position.offset,
            )

            else -> ListPlace(
                itemKey = itemKey,
                offset = position.offset,
            )
        }
    }

    /*
     * Why: what a panel was opened from is worth more than the place the list had, once: the list goes to it when the
     * panel's opening changes the layout, and keeps its place in the changes after that.
     */
    internal fun findPick(
        pickedKey: Any?,
        itemKeys: List<Any?>,
    ): ListPlace? = pickedKey
        ?.takeIf { key -> key != this.pickedKey && findItemIndex(key, itemKeys) >= 0 }
        ?.let { key ->
            ListPlace(
                itemKey = key,
                offset = 0,
            )
        }

    internal fun findPosition(
        place: ListPlace,
        itemKeys: List<Any?>,
        hasSectionTops: Boolean,
    ): ListPosition {
        val index = place.itemKey?.let { key -> findItemIndex(key, itemKeys) } ?: -1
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
        pickedKey: Any?,
    ) {
        layoutChangeCount++
        this.layoutName = layoutName
        this.pickedKey = pickedKey
        this.place = place
        keptPosition = position
        isSettling = true
    }

    internal fun getPlaceToSettle(): ListPlace? = place.takeIf { isSettling }

    // Why: the end of a list may stop it short of the place asked for, which is not the reader scrolling it.
    internal fun onSettled(
        position: ListPosition,
        itemKey: Any?,
    ) {
        keptPosition = position
        keptItemKey = itemKey
        isSettling = false
    }

    // Why: a list scrolled before it settled is at a place of its own, which the one kept must not replace.
    internal fun forgetPlace() {
        place = null
        isSettling = false
    }

    internal fun startAt(
        layoutName: String,
        pickedKey: Any?,
    ) {
        this.layoutName = layoutName
        this.pickedKey = pickedKey
    }

    private fun findItemIndex(
        key: Any,
        itemKeys: List<Any?>,
    ): Int = itemKeys.indexOfFirst { itemKey -> itemKey == key || (itemKey is List<*> && key in itemKey) }
}
