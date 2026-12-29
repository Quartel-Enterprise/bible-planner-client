package com.quare.bibleplanner.feature.chapterstudy.presentation.mapper

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.OutlineSectionModel

private const val SECTION_SEPARATOR = "\n\n"

// Why: the cross references stay out, since they only point at verses and the AI wrote no text for them.
internal fun ChapterStudyModel.toReportText(): String = listOf(
    summary,
    context,
    outline.joinToString("\n") { section -> section.toReportLine() },
    peopleAndPlaces.joinToString(),
    keyVerse?.let { keyVerse -> "${getVerses(keyVerse.startVerse, keyVerse.endVerse)}: ${keyVerse.note}" }.orEmpty(),
    reflectionQuestions.joinToString("\n"),
).filter(String::isNotBlank).joinToString(SECTION_SEPARATOR)

private fun OutlineSectionModel.toReportLine(): String = "${getVerses(startVerse, endVerse)}: $title"

private fun getVerses(
    startVerse: Int,
    endVerse: Int,
): String = if (startVerse == endVerse) "$startVerse" else "$startVerse-$endVerse"
