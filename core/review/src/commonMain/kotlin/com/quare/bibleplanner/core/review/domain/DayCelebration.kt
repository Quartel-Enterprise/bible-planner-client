package com.quare.bibleplanner.core.review.domain

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/*
 * Why: the banner that celebrates a day is part of the reader, not a screen of its own, so only the
 * reader can tell that it is on screen.
 */
class DayCelebration {
    private val shownDays = MutableStateFlow<Set<PlanDayLocationModel>>(emptySet())

    val isShown: Boolean
        get() = shownDays.value.isNotEmpty()

    fun onShown(day: PlanDayLocationModel) {
        shownDays.update { it + day }
    }

    fun onClosed(day: PlanDayLocationModel) {
        shownDays.update { it - day }
    }
}
