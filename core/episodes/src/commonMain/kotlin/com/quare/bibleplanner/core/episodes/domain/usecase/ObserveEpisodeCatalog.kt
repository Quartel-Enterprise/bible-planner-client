package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveEpisodeCatalog {
    operator fun invoke(): Flow<EpisodeCatalogModel>
}
