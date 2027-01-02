package com.quare.bibleplanner.feature.dayreadingcomplete.presentation.reminder

import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.review.domain.ReviewSession
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalTime

/** The reminder, its offer and the notification permission of a device, kept in memory. */
internal class FakeReadingReminder {
    val settings = MutableStateFlow(
        ReadingReminderSettingsModel(
            isEnabled = false,
            time = LocalTime(
                hour = 6,
                minute = 45,
            ),
        ),
    )
    var shouldOffer = true
    var permissionStatus = NotificationPermissionStatus.CAN_ASK
    var promptResult = NotificationPermissionPromptResult.GRANTED

    /** While set and not completed, the decision to offer the reminder is still pending. */
    var decisionGate: CompletableDeferred<Unit>? = null

    /** While set and not completed, the system prompt is on the screen. */
    var promptGate: CompletableDeferred<Unit>? = null

    /** While set and not completed, the answer is still being stored. */
    var settleGate: CompletableDeferred<Unit>? = null

    /** While set, storing the answer fails with it. */
    var settleError: Throwable? = null

    var settleCount = 0
        private set
    var promptCount = 0
        private set

    fun createOffer(
        reviewSession: ReviewSession,
        trackEvent: TrackEvent,
    ): ReadingReminderOffer = ReadingReminderOffer(
        shouldOfferReadingReminder = {
            decisionGate?.await()
            shouldOffer
        },
        settleReadingReminderOffer = {
            settleGate?.await()
            settleError?.let { throw it }
            settleCount++
        },
        observeReadingReminderSettings = { settings },
        setReadingReminderEnabled = { isEnabled -> settings.update { it.copy(isEnabled = isEnabled) } },
        getNotificationPermissionStatus = { permissionStatus },
        requestNotificationPermission = {
            promptCount++
            promptGate?.await()
            promptResult
        },
        reviewSession = reviewSession,
        trackEvent = trackEvent,
    )
}
