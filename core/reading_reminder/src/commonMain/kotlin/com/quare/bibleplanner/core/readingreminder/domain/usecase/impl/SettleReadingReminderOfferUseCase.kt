package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderOfferRepository
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SettleReadingReminderOffer
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal class SettleReadingReminderOfferUseCase(
    private val repository: ReadingReminderOfferRepository,
) : SettleReadingReminderOffer {
    override suspend fun invoke() {
        // Why: a sheet closed right after the answer would cancel it, and the offer would come back.
        withContext(NonCancellable) { repository.setAnswered() }
    }
}
