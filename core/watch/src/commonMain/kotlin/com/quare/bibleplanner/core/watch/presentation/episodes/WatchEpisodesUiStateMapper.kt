package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.calculateMinutes
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel

internal class WatchEpisodesUiStateMapper(
    private val continueEpisodeSelector: ContinueEpisodeSelector,
    private val languagePicker: EpisodeLanguagePicker,
) {
    fun map(episodes: WatchEpisodesModel): WatchEpisodesUiState = when (val catalog = episodes.catalog) {
        EpisodeCatalogModel.Loading -> WatchEpisodesUiState.Loading

        is EpisodeCatalogModel.Failed -> WatchEpisodesUiState.Unavailable(catalog.failure.toUnavailableReason())

        is EpisodeCatalogModel.Loaded ->
            continueEpisodeSelector
                .findContinueEpisodeOrNull(catalog.series.map { series -> series.toPlayableSeries() })
                ?.toUiStateOrNull(episodes.language)
                ?: WatchEpisodesUiState.NothingPublished
    }

    // Why: an episode recorded in no language can't play, and offering it would hide the ones that can.
    private fun EpisodeSeriesProgressModel.toPlayableSeries(): EpisodeSeriesProgressModel = copy(
        series = series.copy(episodes = series.episodes.filter { episode -> episode.languages.isNotEmpty() }),
    )

    // Why: the title reads in the app's language, as in the list, even when the episode goes on in another one.
    private fun ContinueEpisodeModel.toUiStateOrNull(appLanguage: Language): WatchEpisodesUiState? {
        val titleLanguage = languagePicker.findLanguageOrNull(
            episode = episode,
            appLanguage = appLanguage,
        ) ?: return null
        val details = episode.languages.getValue(titleLanguage)
        return WatchEpisodesUiState.Loaded(
            bookId = bookId,
            episodeNumber = episode.number,
            title = details.title,
            minutes = details.calculateMinutes(),
            kind = kind,
        )
    }
}
