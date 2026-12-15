package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel

internal data class CachedCatalog(
    val result: EpisodeCatalogResultModel.Success,
    val fetchedAtEpochMillis: Long,
)
