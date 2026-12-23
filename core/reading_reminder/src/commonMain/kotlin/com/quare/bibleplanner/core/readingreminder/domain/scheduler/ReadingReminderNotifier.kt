package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel

fun interface ReadingReminderNotifier {
    fun show(reminder: ReadingReminderModel)
}
