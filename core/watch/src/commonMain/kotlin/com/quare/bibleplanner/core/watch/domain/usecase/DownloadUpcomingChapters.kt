package com.quare.bibleplanner.core.watch.domain.usecase

// Why: the chapters of the day to read and of the next one, so both can be read with no connection.
fun interface DownloadUpcomingChapters {
    suspend operator fun invoke()
}
