package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

/*
 * Why: celebratedCount is how many episodes were heard, to say once that the series is finished. downloads is null where
 * the app keeps none.
 */
@Serializable
internal data class LoadedSeriesState(
    val bookId: String,
    val name: String,
    val imageUrl: String?,
    val areCoverAnimationsEnabled: Boolean,
    val finishedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isFinished: Boolean,
    val celebratedCount: Int?,
    val continueAction: ContinueActionState?,
    val parts: List<SeriesPartState>,
    val downloads: EpisodeDownloadsState?,
)
