package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceDay
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceTimelinePresenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.mp.KoinPlatform

object WatchGlances {
    private val presenter get() = KoinPlatform.getKoin().get<WatchGlanceTimelinePresenter>()

    // Why: the scope is never canceled, since the widgets follow the plan for as long as the app runs.
    @Throws(Exception::class)
    fun createChangesWatcher(): FlowWatcher<Unit> = FlowWatcher(
        flow = presenter.observeChanges(),
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    )

    @Throws(Exception::class)
    suspend fun loadDays(): List<WatchGlanceDay> = presenter.loadDays()

    // Why: a widget's button brings back only plain values. One drawn for a plan that no longer exists marks nothing.
    @Throws(Exception::class)
    suspend fun loadDaysAfterMarking(
        weekNumber: Int,
        dayNumber: Int,
        readingPlanType: String,
    ): List<WatchGlanceDay> {
        val planType = ReadingPlanType.entries.find { type -> type.name == readingPlanType } ?: return loadDays()
        return presenter.loadDaysAfterMarking(
            PlanDayLocationModel(
                weekNumber = weekNumber,
                dayNumber = dayNumber,
                readingPlanType = planType,
            ),
        )
    }
}
