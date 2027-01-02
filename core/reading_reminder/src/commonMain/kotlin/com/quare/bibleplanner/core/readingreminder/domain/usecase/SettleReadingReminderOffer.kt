package com.quare.bibleplanner.core.readingreminder.domain.usecase

// Why: accepted or declined, the offer is never made again on this device.
fun interface SettleReadingReminderOffer {
    suspend operator fun invoke()
}
