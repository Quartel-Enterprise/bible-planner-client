package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

/*
 * Why: progress is the whole Bible's read share from 0 to 100, as the ViewModel computes it, and flashTargetGlobalIndex is
 * 0 when there is no day to flash.
 */
@Serializable
internal data class ReadingPlanLoadedState(
    val progress: Float,
    val readDaysCount: Int,
    val totalDaysCount: Int,
    val motivation: MotivationState,
    val status: PlanStatusState,
    val sections: List<WeekSectionState>,
    val flashTargetGlobalIndex: Int,
)
