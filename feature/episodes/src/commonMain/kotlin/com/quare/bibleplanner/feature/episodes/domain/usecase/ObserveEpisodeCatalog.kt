package com.quare.bibleplanner.feature.episodes.domain.usecase

import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeCatalogModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveEpisodeCatalog {
    operator fun invoke(): Flow<EpisodeCatalogModel>
}
