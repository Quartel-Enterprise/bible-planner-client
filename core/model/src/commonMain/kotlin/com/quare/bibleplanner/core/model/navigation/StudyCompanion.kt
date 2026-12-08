package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.toChapterStudyCompanion

fun MutableList<NavKey>.syncStudyPanelCompanion(
    isWide: Boolean,
    isCollapsingCompanion: Boolean,
) {
    val top = lastOrNull()
    if (isWide) {
        if (top is ReadNavRoute) {
            add(top.toChapterStudyCompanion())
        }
    } else if (isCollapsingCompanion) {
        removeLastOrNull()
    }
}

fun List<NavKey>.hasStudyCompanionOnTop(): Boolean =
    lastOrNull() is ChapterStudyNavRoute && getOrNull(lastIndex - 1) is ReadNavRoute
