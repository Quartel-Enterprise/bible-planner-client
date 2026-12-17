package com.quare.bibleplanner.core.episodes.domain.usecase

// Why: suspends forever, from the app's start; saves a vote kept for sign-in once an account signs in.
fun interface ApplyKeptEpisodeVote {
    suspend operator fun invoke()
}
