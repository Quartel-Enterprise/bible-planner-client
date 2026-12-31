package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.daystudy.domain.coordinator.DayStudyGenerationCoordinator
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.core.model.route.DayNavRoute

/*
 * Why: here and not in the shared ViewModel, since only the Windows app takes the notice of a study away once its day's
 * page shows it. One still being generated keeps its notice, which says when it is ready.
 */
internal fun DayStudyGenerationCoordinator.dismissReadyNotice(route: DayNavRoute) {
    val key = keyOf(route)
    val isReady = jobs.value.any { job -> job.key == key && job.status is DayStudyGenerationStatus.Done }
    if (isReady) dismissFromCard(key)
}
