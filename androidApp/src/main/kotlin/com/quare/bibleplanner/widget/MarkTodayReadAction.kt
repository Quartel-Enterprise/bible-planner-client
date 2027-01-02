package com.quare.bibleplanner.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.updateAll
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkTodayWidgetDay
import com.quare.bibleplanner.core.utils.suspendRunCatching
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private val weekNumberKey = ActionParameters.Key<Int>("week_number")
private val dayNumberKey = ActionParameters.Key<Int>("day_number")
private val planTypeKey = ActionParameters.Key<String>("plan_type")

/*
 * Why: the day drawn goes in the button, so a tap on an old drawing never marks another one. Glance keeps the process
 * up while this runs, with the app closed too.
 */
internal class MarkTodayReadAction :
    ActionCallback,
    KoinComponent {
    private val markTodayWidgetDay: MarkTodayWidgetDay by inject()
    private val scheduleWidgetSync: ScheduleWidgetSync by inject()

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val day = parameters.toDayOrNull() ?: return
        suspendRunCatching { if (markTodayWidgetDay(day)) scheduleWidgetSync() }
            .onFailure { throwable -> Logger.e(throwable) { "Failed to mark the day as read from the widget" } }
        TodayWidget().updateAll(context)
    }

    private fun ActionParameters.toDayOrNull(): PlanDayLocationModel? {
        val weekNumber = this[weekNumberKey] ?: return null
        val dayNumber = this[dayNumberKey] ?: return null
        val readingPlanType = ReadingPlanType.entries.find { type -> type.name == this[planTypeKey] } ?: return null
        return PlanDayLocationModel(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            readingPlanType = readingPlanType,
        )
    }
}

internal fun PlanDayLocationModel.toMarkAsReadAction(): Action = actionRunCallback<MarkTodayReadAction>(
    actionParametersOf(
        weekNumberKey to weekNumber,
        dayNumberKey to dayNumber,
        planTypeKey to readingPlanType.name,
    ),
)
