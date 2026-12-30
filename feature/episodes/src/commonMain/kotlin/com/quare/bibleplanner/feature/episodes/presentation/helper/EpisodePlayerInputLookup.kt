package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.findEpisodeAfterOrNull
import com.quare.bibleplanner.core.episodes.domain.model.findEpisodeBeforeOrNull
import com.quare.bibleplanner.core.episodes.domain.resolver.findHeardLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel

// Why: the player looks its episodes up in the series once it loaded; before that there is none to find.
internal val EpisodePlayerInputModel.loadedSeries: EpisodeSeriesModel?
    get() = (bookSeries as? BookSeriesModel.Loaded)?.seriesProgress?.series

internal fun EpisodePlayerInputModel.findEpisodeOrNull(episodeNumber: Int): EpisodeModel? =
    loadedSeries?.episodes?.find { episode -> episode.number == episodeNumber }

internal fun EpisodePlayerInputModel.findHeardLanguageOrNull(episodeNumber: Int): Language? =
    (bookSeries as? BookSeriesModel.Loaded)?.seriesProgress?.findHeardLanguageOrNull(episodeNumber)

internal fun EpisodePlayerInputModel.findNextEpisodeOrNull(episodeNumber: Int): EpisodeModel? =
    loadedSeries?.findEpisodeAfterOrNull(episodeNumber)

internal fun EpisodePlayerInputModel.findPreviousEpisodeOrNull(episodeNumber: Int): EpisodeModel? =
    loadedSeries?.findEpisodeBeforeOrNull(episodeNumber)
