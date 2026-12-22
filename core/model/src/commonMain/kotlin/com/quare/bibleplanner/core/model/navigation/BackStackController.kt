package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.model.route.toChapterStudyCompanion

class BackStackController(
    private val backStack: MutableList<NavKey>,
    private val forwardStack: MutableList<List<NavKey>>,
) {
    val canNavigateForward: Boolean
        get() = forwardStack.isNotEmpty()

    fun navigate(route: NavKey) {
        if (route is ChapterStudyNavRoute && route.isCompanion) {
            showChapterStudyCompanion(route)
        } else if (route !in backStack) {
            backStack.add(route)
            forwardStack.clear()
        }
    }

    fun navigateOrPopTo(route: NavKey) {
        val index = backStack.lastIndexOf(route)
        if (index < 0) {
            navigate(route)
            return
        }
        while (backStack.lastIndex > index) backStack.removeAt(backStack.lastIndex)
        forwardStack.clear()
    }

    fun navigateReplacingTop(
        route: NavKey,
        isStudyPaneShown: Boolean,
    ) {
        if (route != backStack.lastOrNull()) {
            backStack.removeTopScreen(isStudyPaneShown)
            backStack.add(route)
            forwardStack.clear()
        }
    }

    fun navigateReplacing(
        current: NavKey,
        route: NavKey,
    ) {
        val index = backStack.lastIndexOf(current)
        if (index < 0 || route in backStack) return
        backStack[index] = route
        replaceBelongingEntries(
            index = index,
            route = route,
        )
        forwardStack.clear()
    }

    /*
     * Why: what belongs to a screen leaves with it, as with navigateReplacingTop: the verse selection
     * over a replaced reader is dropped, and the study beside it follows the new chapter.
     */
    private fun replaceBelongingEntries(
        index: Int,
        route: NavKey,
    ) {
        val selectionIndex = backStack.indexOf(VerseSelectionNavRoute)
        if (selectionIndex > index) backStack.removeAt(selectionIndex)
        val companionIndex = index + 1
        val companion = backStack.getOrNull(companionIndex) as? ChapterStudyNavRoute
        if (route is ReadNavRoute && companion?.isCompanion == true) {
            backStack[companionIndex] = route.toChapterStudyCompanion()
        }
    }

    /*
     * Why: a one-shot route never comes back with Forward, so it stays out of the forward stack: the crop uploads on
     * confirm, the verse selection panel's selection is cleared and the custom color removal's color is gone, so going
     * forward would reopen a finished job, an empty panel, or ask again to remove a color that no longer exists.
     */
    fun navigateBack(isStudyPaneShown: Boolean) {
        val removed = backStack
            .popBackEntries(isStudyPaneShown = isStudyPaneShown)
            .filterNot { route -> route is OneShotRoute }
        if (removed.isNotEmpty()) {
            forwardStack.add(removed)
        }
    }

    fun close(
        route: NavKey,
        isStudyPaneShown: Boolean,
    ) {
        if (backStack.lastOrNull() == route) {
            navigateBack(isStudyPaneShown)
        } else if (backStack.remove(route)) {
            forwardStack.clear()
        }
    }

    fun navigateForward() {
        forwardStack.removeLastOrNull()?.asReversed()?.forEach(backStack::add)
    }

    /*
     * Why: the study beside the reader follows the chapter on screen; anything else on top (e.g. verse
     * selection) keeps its place and the study it covers is replaced on the next reader request. A pane that comes back
     * while a selection or a sheet is over the reader has no study under it yet, so it goes right above the reader and
     * shows when they close.
     */
    private fun showChapterStudyCompanion(route: ChapterStudyNavRoute) {
        when (val top = backStack.lastOrNull()) {
            route -> Unit

            // Why: a reader back on screen asks again for its chapter, which must not replace a study opened by hand.
            is ChapterStudyNavRoute -> if (backStack.hasStudyCompanionOnTop() && !top.isStudyOf(route)) {
                backStack.removeLastOrNull()
                backStack.add(route)
            }

            else -> {
                val readerIndex = backStack.indexOfLast { entry -> entry is ReadNavRoute }
                if (readerIndex >= 0 && backStack.getOrNull(readerIndex + 1) !is ChapterStudyNavRoute) {
                    backStack.add(
                        index = readerIndex + 1,
                        element = route,
                    )
                }
            }
        }
    }

    private fun ChapterStudyNavRoute.isStudyOf(companion: ChapterStudyNavRoute): Boolean =
        bookId == companion.bookId && chapterNumber == companion.chapterNumber
}
