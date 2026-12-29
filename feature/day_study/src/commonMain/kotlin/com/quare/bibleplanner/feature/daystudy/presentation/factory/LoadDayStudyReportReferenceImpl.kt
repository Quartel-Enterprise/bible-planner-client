package com.quare.bibleplanner.feature.daystudy.presentation.factory

import bibleplanner.feature.day_study.generated.strings.BundledStrings
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab

// Why: a place has a longest length when sent, so a day of many readings gives way to its tab.
internal class LoadDayStudyReportReferenceImpl : LoadDayStudyReportReference {
    override suspend fun invoke(
        passageLabel: String,
        tab: DayStudyTab,
    ): String {
        val tabSuffix = " (${tab.loadName()})"
        return passageLabel.take(AiContentReportModel.MAX_REFERENCE_LENGTH - tabSuffix.length) + tabSuffix
    }

    private suspend fun DayStudyTab.loadName(): String = when (this) {
        DayStudyTab.SUMMARY -> BundledStrings.day_study_report_tab_summary
        DayStudyTab.CONTEXT -> BundledStrings.day_study_report_tab_context
        DayStudyTab.QUESTIONS -> BundledStrings.day_study_report_tab_questions
    }.read()
}
