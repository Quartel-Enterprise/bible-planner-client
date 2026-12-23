package com.quare.bibleplanner.core.watch.domain.usecase

/*
 * Why: which chapters come next changes with every mark, on any device, and with the version chosen on the phone, so this
 * runs for as long as the process does.
 */
fun interface KeepUpcomingChaptersDownloaded {
    suspend operator fun invoke()
}
