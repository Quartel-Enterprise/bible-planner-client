package com.quare.bibleplanner.feature.dayreadingcomplete.presentation.reminder

import co.touchlab.kermit.Logger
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
import com.quare.bibleplanner.core.utils.suspendRunCatching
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
        suspendRunCatching { turnOn(offered) }.onFailure { error ->
            Logger.e(error) { "Failed to turn on the offered reading reminder" }
            // Why: the offer is still on the screen, so its buttons have to work again.
            isAnswered = false
        }
    }

    suspend fun decline() {
        takeOffered() ?: return
        state.value = ReadingReminderOfferUiState.Hidden
        trackEvent(
            name = AnalyticsEventNames.READING_REMINDER_OFFER_DECLINED,
            params = emptyMap(),
        )
        suspendRunCatching { settleReadingReminderOffer() }.onFailure { error ->
            Logger.e(error) { "Failed to settle the declined reading reminder offer" }
        }
    }

    private suspend fun turnOn(offered: ReadingReminderOfferUiState.Offered) {
        // Why: a sheet gone while the system prompt shows leaves the offer unanswered, for the next completed day.
        val isAllowed = isNotificationAllowed()
        // Why: a sheet closed halfway would settle the offer with the reminder still off.
        withContext(NonCancellable) {
            if (isAllowed) setReadingReminderEnabled(true)
            settleReadingReminderOffer()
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
    }

    private suspend fun isNotificationAllowed(): Boolean = when (getNotificationPermissionStatus()) {
        NotificationPermissionStatus.GRANTED -> true

        NotificationPermissionStatus.CAN_ASK ->
            requestNotificationPermission() == NotificationPermissionPromptResult.GRANTED

        NotificationPermissionStatus.BLOCKED -> false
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
