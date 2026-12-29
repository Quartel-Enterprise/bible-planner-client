package com.quare.bibleplanner.feature.daystudy.presentation.factory

import bibleplanner.feature.day_study.generated.strings.BundledStrings
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab

// Why: the whole place is cut at 200 characters when sent, so a day of many readings gives way to its tab.
internal class LoadDayStudyReportReferenceImpl : LoadDayStudyReportReference {
    override suspend fun invoke(
        passageLabel: String,
        tab: DayStudyTab,
    ): String = "${passageLabel.take(MAX_PASSAGE_LENGTH)} (${tab.loadName()})"

    private suspend fun DayStudyTab.loadName(): String = when (this) {
        DayStudyTab.SUMMARY -> BundledStrings.day_study_report_tab_summary
        DayStudyTab.CONTEXT -> BundledStrings.day_study_report_tab_context
        DayStudyTab.QUESTIONS -> BundledStrings.day_study_report_tab_questions
    }.read()

    private companion object {
        const val MAX_PASSAGE_LENGTH = 170
    }
}
