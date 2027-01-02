package com.quare.bibleplanner.feature.bibleversion.domain.usecase

// Why: for a platform whose downloads end with the app. One the person paused stays paused.
fun interface ResumeInterruptedBibleVersionDownloads {
    suspend operator fun invoke()
}
