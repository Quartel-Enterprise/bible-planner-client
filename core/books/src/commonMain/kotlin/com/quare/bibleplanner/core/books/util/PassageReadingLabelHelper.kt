package com.quare.bibleplanner.core.books.util

import com.quare.bibleplanner.core.model.plan.PassageModel

fun List<PassageModel>.toReadingLabel(): String =
    map { passage -> passage.toLabel(passage.bookId.getBookName()) }.joinToString(separator = ", ")

suspend fun List<PassageModel>.getReadingLabel(): String = toReadingLabel()

private fun PassageModel.toLabel(bookName: String): String =
    if (chapterRanges.isNullOrEmpty()) bookName else "$bookName $chapterRanges"
