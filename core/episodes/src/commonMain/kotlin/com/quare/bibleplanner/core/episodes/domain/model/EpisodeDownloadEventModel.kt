package com.quare.bibleplanner.core.episodes.domain.model

sealed interface EpisodeDownloadEventModel {
    val key: EpisodeDownloadKeyModel

    data class Failed(
        override val key: EpisodeDownloadKeyModel,
        val isNoStorage: Boolean,
    ) : EpisodeDownloadEventModel
}
