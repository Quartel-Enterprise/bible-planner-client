package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: the filter menu's groups, in its order, which every UI titles and the ViewModel makes exclusive where they say
 * so: one testament and one progress at a time, while Downloaded combines with either.
 */
enum class EpisodeFilterGroup(
    val isExclusive: Boolean,
) {
    Testament(isExclusive = true),
    Progress(isExclusive = true),
    Downloads(isExclusive = false),
}
