package com.quare.bibleplanner.feature.daystudy.presentation.factory

import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab

internal fun interface LoadDayStudyReportReference {
    suspend operator fun invoke(
        passageLabel: String,
        tab: DayStudyTab,
    ): String
}
