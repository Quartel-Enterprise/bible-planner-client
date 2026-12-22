package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.toChapterStudyCompanion

internal fun MutableList<NavKey>.syncStudyPanelCompanion(
    isStudyPaneShown: Boolean,
    isClosingStudyPane: Boolean,
) {
    if (isStudyPaneShown) {
        val top = lastOrNull()
        if (top is ReadNavRoute) {
            add(top.toChapterStudyCompanion())
        }
    } else {
        val routes = toStackWithoutHiddenStudies(isClosingStudyPane)
        if (routes.size != size) {
            clear()
            addAll(routes)
        }
    }
}

/*
 * Why: without a pane, a study that only came along with one has nowhere to show, and left on the stack it would cover
 * the reader as a page nobody opened, also from under a verse selection or a sheet. A study the person opened over the
 * text stays, unless it was sitting in the pane that is closing now.
 */
fun List<NavKey>.toStackWithoutHiddenStudies(isClosingStudyPane: Boolean): List<NavKey> =
    filterIndexed { index, route ->
        val study = (route as? ChapterStudyNavRoute)?.takeIf { getOrNull(index - 1) is ReadNavRoute }
        study == null || !(isClosingStudyPane || study.isCompanion)
    }

fun List<NavKey>.hasStudyCompanionOnTop(): Boolean =
    lastOrNull() is ChapterStudyNavRoute && getOrNull(lastIndex - 1) is ReadNavRoute
