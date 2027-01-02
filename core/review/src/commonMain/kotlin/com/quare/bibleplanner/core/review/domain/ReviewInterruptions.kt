package com.quare.bibleplanner.core.review.domain

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames

// Why: the update prompt, the login nudges, a failed payment and what offers Pro.
internal val NavKey.isReviewInterruption: Boolean
    get() = this is InAppUpdateNavRoute ||
        this is LoginSyncNudgeNavRoute ||
        this is LoginWarningNavRoute ||
        this is PaymentFailedNavRoute ||
        this is PaywallNavRoute ||
        this is PaywallTeaserNavRoute ||
        this is StudyUnlockNavRoute ||
        this is AddNotesFreeWarningNavRoute

// Why: only the failures the person sees; the sync fails and tries again in the background.
internal val failureEventsShown: Set<String> = setOf(
    AnalyticsEventNames.DAY_STUDY_GENERATION_FAILED,
    AnalyticsEventNames.CHAPTER_STUDY_GENERATION_FAILED,
    AnalyticsEventNames.REWARDED_AD_FAILED,
    AnalyticsEventNames.AI_CHAT_ANSWER_FAILED,
    AnalyticsEventNames.CHAPTER_LISTENING_AUDIO_UNAVAILABLE,
    AnalyticsEventNames.AI_CONTENT_REPORT_FAILED,
    AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_FAILED,
    AnalyticsEventNames.PURCHASE_FAILED,
    AnalyticsEventNames.RESTORE_FAILED,
    AnalyticsEventNames.LOGIN_FAILED,
    AnalyticsEventNames.LOGOUT_FAILED,
    AnalyticsEventNames.ACCOUNT_DELETE_FAILED,
    AnalyticsEventNames.WATCH_CONNECT_FAILED,
    AnalyticsEventNames.UPDATE_DOWNLOAD_FAILED,
    AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED,
    AnalyticsEventNames.EPISODES_VOICE_SEARCH_FAILED,
    AnalyticsEventNames.EPISODE_DOWNLOAD_FAILED,
)
