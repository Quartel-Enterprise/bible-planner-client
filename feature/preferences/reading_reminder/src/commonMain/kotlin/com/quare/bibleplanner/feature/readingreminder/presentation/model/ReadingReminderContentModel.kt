package com.quare.bibleplanner.feature.readingreminder.presentation.model

import kotlinx.datetime.LocalTime

/*
 * Why: isOn is what the person will get, not what is stored: a reminder left on with notifications off reminds of
 * nothing, so its switch shows off while the choice is kept for when they come back.
 */
data class ReadingReminderContentModel(
    val isOn: Boolean,
    val time: LocalTime,
    val isBlockedBySystem: Boolean,
)
