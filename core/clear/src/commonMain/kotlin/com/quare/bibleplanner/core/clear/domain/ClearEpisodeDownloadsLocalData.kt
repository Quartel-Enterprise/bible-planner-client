package com.quare.bibleplanner.core.clear.domain

// Why: downloads belong to the account that made them, so signing out or deleting the account removes them.
fun interface ClearEpisodeDownloadsLocalData {
    suspend operator fun invoke()
}
