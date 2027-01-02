package com.quare.bibleplanner.core.readingreminder.domain.usecase

fun interface ShouldOfferReadingReminder {
    suspend operator fun invoke(): Boolean
}
