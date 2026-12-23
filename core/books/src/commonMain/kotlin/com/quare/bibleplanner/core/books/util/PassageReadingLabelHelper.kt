package com.quare.bibleplanner.core.books.util

import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.utils.locale.Language

fun List<PassageModel>.toReadingLabel(): String =
    map { passage -> passage.toLabel(passage.bookId.getBookName()) }.joinToString(separator = ", ")

fun List<PassageModel>.toReadingLabel(language: Language): String =
    map { passage -> passage.toLabel(passage.bookId.getBookName(language)) }.joinToString(separator = ", ")

fun List<PassageModel>.getReadingLabel(): String = toReadingLabel()

private fun PassageModel.toLabel(bookName: String): String =
    if (chapterRanges.isNullOrEmpty()) bookName else "$bookName $chapterRanges"
