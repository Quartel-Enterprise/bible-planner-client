package com.quare.bibleplanner.feature.bibleversion.presentation.model

/*
 * Why: the filter menu's groups, in its order, which every UI titles and the ViewModel makes exclusive where they say
 * so: one language at a time, while Downloaded combines with it.
 */
enum class BibleVersionFilterGroup(
    val isExclusive: Boolean,
) {
    Downloads(isExclusive = false),
    Language(isExclusive = true),
}
