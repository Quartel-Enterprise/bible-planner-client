package com.quare.bibleplanner.core.episodes.domain.usecase

// Why: the downloads the app was closed, killed or suspended in go on from the bytes they kept.
fun interface ResumeInterruptedEpisodeDownloads {
    operator fun invoke()
}
