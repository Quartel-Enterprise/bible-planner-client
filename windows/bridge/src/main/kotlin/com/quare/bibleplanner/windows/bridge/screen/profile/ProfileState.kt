package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/*
 * Why: each value is null while it loads, and downloadProgress, from 0 to 1, while no download runs. Neither
 * canBecomePro nor isPro is true until the subscription is known.
 */
@Serializable
internal data class ProfileState(
    val account: AccountState,
    val canBecomePro: Boolean,
    val isPro: Boolean,
    val canDonate: Boolean,
    val annotations: AnnotationsSummaryState?,
    val theme: Theme?,
    val locale: String?,
    val bibleVersion: String?,
    val downloadProgress: Float?,
    val startDate: LocalDate?,
    val today: LocalDate,
    val readingReminder: ReminderSummaryState?,
    val studySuggestion: StudySuggestionSummary?,
    val hasInstagram: Boolean,
    val appVersion: String,
    val isCheckingForUpdate: Boolean,
    // Why: its row only exists while the trouble lasts.
    val connectionTrouble: ConnectionCause?,
)
