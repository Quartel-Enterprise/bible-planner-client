package com.quare.bibleplanner.core.readingreminder.domain.usecase

fun interface SetReadingReminderEnabled {
    suspend operator fun invoke(isEnabled: Boolean)
}
