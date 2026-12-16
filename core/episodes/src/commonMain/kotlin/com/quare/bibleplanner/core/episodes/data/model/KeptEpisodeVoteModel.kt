package com.quare.bibleplanner.core.episodes.data.model

// Why: a vote tapped signed out, kept on the device until an account signs in; vote is null to clear one.
internal data class KeptEpisodeVoteModel(
    val book: String,
    val episode: Int,
    val vote: String?,
    val languageTag: String,
    val tappedAtMillis: Long,
)
