package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: how the person has the stage, which every player and the mini player follow while the app runs.
internal data class EpisodeStageChoicesModel(
    val isAudioOnly: Boolean,
    val isSubtitlesEnabled: Boolean,
    val isSpeakerNameShown: Boolean,
)
