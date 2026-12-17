package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder

// Why: the sort menu every list draws alike: picking the order already on turns it off, back to the list's own order.
class SortSelection {
    var sortOrder: NameSortOrder? = null
        private set

    var isMenuVisible: Boolean = false
        private set

    // Why: returns the order now on, null when the pick turned it off, so only a new order is tracked.
    fun select(order: NameSortOrder): NameSortOrder? {
        sortOrder = if (sortOrder == order) null else order
        isMenuVisible = false
        return sortOrder
    }

    fun toggleMenu() {
        isMenuVisible = !isMenuVisible
    }

    fun dismissMenu() {
        isMenuVisible = false
    }
}
