package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: the Episodes tab's filters, in the menu's order: a testament, how far the person got in a series, and the
 * series with an episode on this device. group is where the menu shows each, the one place every UI reads it from.
 */
enum class EpisodeFilterType(
    val group: EpisodeFilterGroup,
) {
    OldTestament(group = EpisodeFilterGroup.Testament),
    NewTestament(group = EpisodeFilterGroup.Testament),
    NotStarted(group = EpisodeFilterGroup.Progress),
    InProgress(group = EpisodeFilterGroup.Progress),
    Completed(group = EpisodeFilterGroup.Progress),
    Downloaded(group = EpisodeFilterGroup.Downloads),
}
