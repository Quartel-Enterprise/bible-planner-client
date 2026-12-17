package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.utils.removeAccents

// Why: names sort without their accents, so "Êxodo" sits among the E names; no order keeps the list as it came.
fun <T> List<T>.sortedByName(
    sortOrder: NameSortOrder?,
    nameOf: (T) -> String,
): List<T> = when (sortOrder) {
    NameSortOrder.AlphabeticalAscending -> sortedBy { item -> nameOf(item).removeAccents() }
    NameSortOrder.AlphabeticalDescending -> sortedByDescending { item -> nameOf(item).removeAccents() }
    null -> this
}
