package com.quare.bibleplanner.feature.episodes.presentation.model

enum class EpisodePlayerMode {
    VIDEO,
    PODCAST,
    ;

    val key: String
        get() = name.lowercase()
}
