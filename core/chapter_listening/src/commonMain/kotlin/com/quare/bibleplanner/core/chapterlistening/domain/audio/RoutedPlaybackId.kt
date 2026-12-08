package com.quare.bibleplanner.core.chapterlistening.domain.audio

// Why: each owner counts its plays from its own id, so the shared player's events are told apart by a global one.
internal data class RoutedPlaybackId(
    val owner: ListeningAudioOwner,
    val localId: Int,
)
