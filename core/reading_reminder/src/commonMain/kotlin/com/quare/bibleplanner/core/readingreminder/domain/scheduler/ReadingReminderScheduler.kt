package com.quare.bibleplanner.core.readingreminder.domain.scheduler

/*
 * Why: how a platform wakes up at the reminder's time. Android sets an alarm and applies the rule when it goes off,
 * iOS and Windows plan the days ahead and plan them again when the reading changes; the web and the Mac have none, so
 * theirs does nothing.
 */
interface ReadingReminderScheduler {
    /*
     * Why: the person turned the reminder on or off, or chose another time. The change is written in here, so a wake up
     * at that moment never judges the new settings by when the ones before were chosen.
     */
    suspend fun changeSettings(change: suspend () -> Unit)

    /*
     * Why: the app opened; a system that dropped what was scheduled (a forced stop, a restored backup) gets it again.
     * It may go on for as long as the app runs, to follow the reading.
     */
    suspend fun onAppOpen()
}
