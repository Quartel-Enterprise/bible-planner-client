package com.quare.bibleplanner.core.readingreminder.domain.model

/*
 * Why: what the reminder says besides the reading. It invites, and never charges for the days that went by, so neither
 * how many days are behind nor how long the person was away is in here.
 */
sealed interface ReadingReminderMessage {
    data object Today : ReadingReminderMessage

    data class KeepStreak(
        val days: Int,
    ) : ReadingReminderMessage

    data object CatchUp : ReadingReminderMessage

    data object ComeBack : ReadingReminderMessage
}
