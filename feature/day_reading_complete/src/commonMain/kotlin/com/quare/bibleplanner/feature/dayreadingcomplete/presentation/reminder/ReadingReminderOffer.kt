package com.quare.bibleplanner.feature.dayreadingcomplete.presentation.reminder

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestNotificationPermission
import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionPromptResult
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveReadingReminderSettings
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderEnabled
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SettleReadingReminderOffer
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ShouldOfferReadingReminder
import com.quare.bibleplanner.core.review.domain.ReviewSession
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.ReadingReminderOfferUiState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

// Why: the reminder comes turned off and lives in Profile, so the end of a day's reading is where people get to know it.
internal class ReadingReminderOffer(
    private val shouldOfferReadingReminder: ShouldOfferReadingReminder,
    private val settleReadingReminderOffer: SettleReadingReminderOffer,
    private val observeReadingReminderSettings: ObserveReadingReminderSettings,
    private val setReadingReminderEnabled: SetReadingReminderEnabled,
    private val getNotificationPermissionStatus: GetNotificationPermissionStatus,
    private val requestNotificationPermission: RequestNotificationPermission,
    private val reviewSession: ReviewSession,
    private val trackEvent: TrackEvent,
) {
    val state: StateFlow<ReadingReminderOfferUiState>
        field = MutableStateFlow<ReadingReminderOfferUiState>(ReadingReminderOfferUiState.Hidden)

    // Why: a second tap before the system prompt shows would launch another one, leaving the first never answered.
    private var isAnswered = false

    suspend fun load() {
        if (!shouldOfferReadingReminder()) return
        state.value = ReadingReminderOfferUiState.Offered(observeReadingReminderSettings().first().time)
        trackEvent(
            name = AnalyticsEventNames.READING_REMINDER_OFFER_SHOWN,
            params = emptyMap(),
        )
    }

    suspend fun accept() {
        val offered = takeOffered() ?: return
        // Why: a sheet closed right after the tap would settle the offer with the reminder still off.
        val permissionStatus = withContext(NonCancellable) {
            settleReadingReminderOffer()
            getNotificationPermissionStatus().also { status ->
                if (status != NotificationPermissionStatus.CAN_ASK) {
                    finishAccepting(
                        offered = offered,
                        isAllowed = status == NotificationPermissionStatus.GRANTED,
                    )
                }
            }
        }
        if (permissionStatus != NotificationPermissionStatus.CAN_ASK) return
        val promptResult = requestNotificationPermission()
        withContext(NonCancellable) {
            finishAccepting(
                offered = offered,
                isAllowed = promptResult == NotificationPermissionPromptResult.GRANTED,
            )
        }
    }

    private suspend fun finishAccepting(
        offered: ReadingReminderOfferUiState.Offered,
        isAllowed: Boolean,
    ) {
        if (isAllowed) setReadingReminderEnabled(true)
        state.value = if (isAllowed) {
            ReadingReminderOfferUiState.TurnedOn(offered.time)
        } else {
            ReadingReminderOfferUiState.NotAllowed
        }
        trackEvent(
            name = AnalyticsEventNames.READING_REMINDER_OFFER_ACCEPTED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isAllowed),
        )
    }

    suspend fun decline() {
        takeOffered() ?: return
        state.value = ReadingReminderOfferUiState.Hidden
        trackEvent(
            name = AnalyticsEventNames.READING_REMINDER_OFFER_DECLINED,
            params = emptyMap(),
        )
        settleReadingReminderOffer()
    }

    private fun takeOffered(): ReadingReminderOfferUiState.Offered? {
        val offered = state.value as? ReadingReminderOfferUiState.Offered
        if (offered == null || isAnswered) return null
        isAnswered = true
        // Why: the review is asked for as the day's sheet closes, which would be a second question in a row.
        reviewSession.onInterrupted()
        return offered
    }
}
