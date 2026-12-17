package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: the Bible versions' filters, in the menu's order: the versions on this device, then one language; none of the
 * languages keeps every language. group is where the menu shows each, the one place every UI reads it from. A class
 * rather than an interface, so Swift sees it as FilterOptionModel's type.
 */
sealed class BibleVersionFilterType(
    val group: BibleVersionFilterGroup,
) {
    data object Downloaded : BibleVersionFilterType(BibleVersionFilterGroup.Downloads)

    data class ByLanguage(
        val language: Language,
    ) : BibleVersionFilterType(BibleVersionFilterGroup.Language)
}

// Why: the filter_type param; a language's tag goes in its own language param.
internal fun BibleVersionFilterType.toAnalyticsValue(): String = when (this) {
    BibleVersionFilterType.Downloaded -> "downloaded"
    is BibleVersionFilterType.ByLanguage -> "language"
}
