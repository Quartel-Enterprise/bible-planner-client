package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: the Bible versions' filters, in the menu's order: the versions on this device, then one language. The
 * languages exclude each other, and none of them keeps every language. A class rather than an interface, so Swift
 * sees it as FilterOptionModel's type.
 */
sealed class BibleVersionFilterType {
    data object Downloaded : BibleVersionFilterType()

    data class ByLanguage(
        val language: Language,
    ) : BibleVersionFilterType()
}

// Why: the filter_type param; a language's tag goes in its own language param.
internal fun BibleVersionFilterType.toAnalyticsValue(): String = when (this) {
    BibleVersionFilterType.Downloaded -> "downloaded"
    is BibleVersionFilterType.ByLanguage -> "language"
}
