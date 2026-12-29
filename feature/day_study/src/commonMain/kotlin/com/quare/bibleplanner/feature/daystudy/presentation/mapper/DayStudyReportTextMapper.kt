package com.quare.bibleplanner.feature.daystudy.presentation.mapper

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab

private const val SECTION_SEPARATOR = "\n\n"

// Why: what the person had in front of them, which is what they report.
internal fun DayStudyModel.toReportText(tab: DayStudyTab): String = when (tab) {
    DayStudyTab.SUMMARY -> listOf(
        overview,
        chapterSummaries.joinToString("\n") { summary -> "${summary.title}: ${summary.body}" },
        takeaways.joinToString("\n"),
    )

    DayStudyTab.CONTEXT -> listOf(
        context.body,
        context.facts.joinToString("\n") { fact -> "${fact.label}: ${fact.value}" },
    )

    DayStudyTab.QUESTIONS -> commonQuestions.map { question -> "${question.question}\n${question.answer}" }
}.filter(String::isNotBlank).joinToString(SECTION_SEPARATOR)
