package com.quare.bibleplanner.core.episodes.data.model

// Why: the account is part of the key, so a vote seen under one account never shows under another.
internal data class EpisodeVoteKeyModel(
    val userId: String,
    val book: String,
    val episode: Int,
)
