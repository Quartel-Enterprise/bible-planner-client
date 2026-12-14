package com.quare.bibleplanner.core.episodes.domain.usecase

fun interface DeleteAllEpisodeDownloads {
    suspend operator fun invoke()
}
