package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel

/*
 * Why: the filter menu every list draws alike. Options in one of exclusiveGroups exclude each other ("Only read" and
 * "Only unread", or one testament), so turning one on turns the rest of its group off; none on leaves the list whole.
 */
class FilterSelection<T : Any>(
    private val options: List<T>,
    private val exclusiveGroups: List<Set<T>>,
) {
    var activeTypes: Set<T> = emptySet()
        private set

    var isMenuVisible: Boolean = false
        private set

    val isActive: Boolean
        get() = activeTypes.isNotEmpty()

    // Why: returns whether the option is on after the toggle, which its analytics event reports.
    fun toggle(type: T): Boolean {
        activeTypes = if (type in activeTypes) {
            activeTypes - type
        } else {
            val excluded = exclusiveGroups.filter { group -> type in group }.flatten().toSet()
            activeTypes - excluded + type
        }
        isMenuVisible = false
        return type in activeTypes
    }

    operator fun contains(type: T): Boolean = type in activeTypes

    // Why: a list's "Clear filters" turns every option off and closes the menu, without toggling each one.
    fun clear() {
        activeTypes = emptySet()
        isMenuVisible = false
    }

    fun toggleMenu() {
        isMenuVisible = !isMenuVisible
    }

    fun dismissMenu() {
        isMenuVisible = false
    }

    fun toOptions(): List<FilterOptionModel<T>> = options.map { type ->
        FilterOptionModel(
            type = type,
            isSelected = type in activeTypes,
        )
    }
}
