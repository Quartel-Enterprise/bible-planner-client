package com.quare.bibleplanner.core.watch.domain.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.utils.locale.Language

data class WatchEpisodesModel(
    val catalog: EpisodeCatalogModel,
    val language: Language,
    val isPro: Boolean,
)
