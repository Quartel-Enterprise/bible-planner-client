package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EpisodesEvent {
    @Serializable
    @SerialName("search")
    data class Search(
        val query: String,
    ) : EpisodesEvent

    @Serializable
    @SerialName("selectSuggestion")
    data class SelectSuggestion(
        val bookId: BookId,
    ) : EpisodesEvent

    // Why: the Enter key plays the first episode found.
    @Serializable
    @SerialName("submitSearch")
    data object SubmitSearch : EpisodesEvent

    @Serializable
    @SerialName("openEpisode")
    data class OpenEpisode(
        val bookId: BookId,
        val episodeNumber: Int,
    ) : EpisodesEvent

    @Serializable
    @SerialName("openSeries")
    data class OpenSeries(
        val bookId: BookId,
    ) : EpisodesEvent

    @Serializable
    @SerialName("continue")
    data object Continue : EpisodesEvent

    // Why: the Pro episode under the first card, which opens the paywall.
    @Serializable
    @SerialName("continueWithPro")
    data object ContinueWithPro : EpisodesEvent

    @Serializable
    @SerialName("retry")
    data object Retry : EpisodesEvent

    @Serializable
    @SerialName("openFilters")
    data object OpenFilters : EpisodesEvent

    @Serializable
    @SerialName("dismissFilters")
    data object DismissFilters : EpisodesEvent

    @Serializable
    @SerialName("toggleFilter")
    data class ToggleFilter(
        val filter: EpisodeFilterType,
    ) : EpisodesEvent

    @Serializable
    @SerialName("openSort")
    data object OpenSort : EpisodesEvent

    @Serializable
    @SerialName("dismissSort")
    data object DismissSort : EpisodesEvent

    @Serializable
    @SerialName("selectSortOrder")
    data class SelectSortOrder(
        val sortOrder: NameSortOrder,
    ) : EpisodesEvent
}
