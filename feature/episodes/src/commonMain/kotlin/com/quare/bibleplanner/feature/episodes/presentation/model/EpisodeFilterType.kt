package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: the Episodes tab's filters, in the menu's order: a testament, how far the person got in a series, and the
 * series with an episode on this device. Options of one kind exclude each other; none of a kind keeps them all.
 */
enum class EpisodeFilterType {
    OldTestament,
    NewTestament,
    NotStarted,
    InProgress,
    Completed,
    Downloaded,
}
