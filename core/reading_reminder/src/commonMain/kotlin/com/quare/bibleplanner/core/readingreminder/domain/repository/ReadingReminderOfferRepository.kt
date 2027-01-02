package com.quare.bibleplanner.core.readingreminder.domain.repository

interface ReadingReminderOfferRepository {
    suspend fun isAnswered(): Boolean

    suspend fun setAnswered()
}
