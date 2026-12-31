package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.windows.bridge.screen.books.ReferenceNoticeState
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import kotlinx.serialization.Serializable

/*
 * Why: with a sortOrder the series come by name in sortedSeries and groups is empty. episodes are the ones a searched
 * passage is in, and hasFailedSeries is true when some couldn't load beside the ones that did.
 */
@Serializable
internal data class LoadedEpisodesState(
    val searchQuery: String,
    val searchCorrection: SearchCorrectionState?,
    val referenceNotice: ReferenceNoticeState?,
    val continueListening: ContinueEpisodeState?,
    val episodes: List<FoundEpisodeState>,
    val groups: List<SeriesGroupState>,
    val sortedSeries: List<SeriesCardState>,
    val filters: List<EpisodeFilterType>,
    val sortOrder: NameSortOrder?,
    val hasFailedSeries: Boolean,
    val areCoverAnimationsEnabled: Boolean,
)
