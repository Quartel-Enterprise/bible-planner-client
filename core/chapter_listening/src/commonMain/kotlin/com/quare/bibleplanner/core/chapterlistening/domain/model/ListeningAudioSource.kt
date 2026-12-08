package com.quare.bibleplanner.core.chapterlistening.domain.model

// Why: a chapter plays from its cached file, an episode streams from a URL that carries its own grant.
sealed interface ListeningAudioSource {
    val location: String

    data class File(
        val path: String,
    ) : ListeningAudioSource {
        override val location: String get() = path
    }

    data class Stream(
        val url: String,
    ) : ListeningAudioSource {
        override val location: String get() = url
    }
}
