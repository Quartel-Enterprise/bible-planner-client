package com.quare.bibleplanner.widget

import com.quare.bibleplanner.core.books.util.toReadingLabel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.todayreading.domain.mapper.toState
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import com.quare.bibleplanner.core.utils.locale.Language

internal fun TodayReadingDayModel.toWidgetDay(language: Language): TodayWidgetDayModel =
    when (val dayReading = reading) {
        is TodayReadingModel.Due -> TodayWidgetDayModel(
            date = date.toString(),
            mode = dayReading.mode,
            stateName = dayReading.toState().name,
            passagesLabel = dayReading.passages.toReadingLabel(language),
            dayIndex = dayReading.dayIndex,
            totalDays = dayReading.totalDays,
            planProgress = planProgress,
            dayToRead = dayReading.dayToRead,
        )

        is TodayReadingModel.UpToDate -> TodayWidgetDayModel(
            date = date.toString(),
            mode = dayReading.mode,
            stateName = dayReading.toState().name,
            passagesLabel = dayReading.nextPassages.toReadingLabel(language),
            dayIndex = dayReading.nextDayIndex,
            totalDays = dayReading.totalDays,
            planProgress = planProgress,
            dayToRead = dayReading.dayToRead,
        )

        is TodayReadingModel.PlanDone -> TodayWidgetDayModel(
            date = date.toString(),
            mode = PlanMode.Done,
            stateName = dayReading.toState().name,
            passagesLabel = null,
            dayIndex = dayReading.totalDays,
            totalDays = dayReading.totalDays,
            planProgress = planProgress,
            dayToRead = dayReading.dayToRead,
        )
    }
