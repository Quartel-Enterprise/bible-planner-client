package com.quare.bibleplanner.core.review.domain

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.core.model.route.DayReadingCompleteNavRoute
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.model.route.LoginSyncNudgeNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockNavRoute
import com.quare.bibleplanner.core.model.route.StudyUnlockSurface
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ReviewInterruptionsTest {
    @Test
    fun `GIVEN the update login and Pro prompts WHEN checking each screen THEN all of them interrupt`() {
        // Given
        val prompts = listOf(
            InAppUpdateNavRoute(
                versionName = "2.18.0",
                source = "app_open",
            ),
            LoginSyncNudgeNavRoute,
            LoginWarningNavRoute(reason = "notes"),
            PaymentFailedNavRoute(
                isProEnded = false,
                proEndDate = null,
                hasPaymentPage = true,
            ),
            PaywallNavRoute(source = PaywallEntrySource.PROFILE_MENU),
            PaywallTeaserNavRoute(reason = PaywallTeaserReason.CHAPTER_STUDY_LIMIT),
            StudyUnlockNavRoute(
                surface = StudyUnlockSurface.CHAPTER_STUDY,
                paywallSource = PaywallEntrySource.CHAPTER_STUDY,
                requestKey = "request",
                rewardedRemainingToday = 1,
                canUnlockWithoutVideo = false,
            ),
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = 3,
                type = AddNotesFreeWarningType.DAY,
            ),
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = 3,
                type = AddNotesFreeWarningType.VERSE,
            ),
        )

        // When
        val notInterrupting = prompts.filterNot(NavKey::isReviewInterruption)

        // Then
        assertEquals(emptyList(), notInterrupting)
    }

    @Test
    fun `GIVEN reading screens and the celebration of the day WHEN checking each screen THEN none interrupts`() {
        // Given
        val screens = listOf(
            MainNavRoute,
            ReadNavRoute(
                bookId = "GEN",
                chapterNumber = 1,
                isChapterRead = false,
                isFromBookDetails = false,
                targetVerseNumbers = emptyList(),
            ),
            DayReadingCompleteNavRoute(
                dayNumber = 1,
                weekNumber = 1,
                readingPlanType = "CHRONOLOGICAL",
            ),
        )

        // When
        val interrupting = screens.filter(NavKey::isReviewInterruption)

        // Then
        assertEquals(emptyList(), interrupting)
    }

    @Test
    fun `GIVEN the failures the person sees WHEN checking their events THEN all of them count`() {
        // Given
        val failures = listOf(
            AnalyticsEventNames.DAY_STUDY_GENERATION_FAILED,
            AnalyticsEventNames.CHAPTER_STUDY_GENERATION_FAILED,
            AnalyticsEventNames.REWARDED_AD_FAILED,
            AnalyticsEventNames.AI_CHAT_ANSWER_FAILED,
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

        // When
        val notCounting = failures.filterNot(failureEventsShown::contains)

        // Then
        assertEquals(emptyList(), notCounting)
    }

    // The player shows why the audio could not be loaded (docs/analytics/events/chapter_listening_audio_unavailable.md).
    @Test
    fun `GIVEN the player shows that the audio could not load WHEN checking its event THEN it counts`() {
        // Given
        val eventName = AnalyticsEventNames.CHAPTER_LISTENING_AUDIO_UNAVAILABLE

        // When
        val isCounted = eventName in failureEventsShown

        // Then
        assertTrue(isCounted)
    }

    @Test
    fun `GIVEN a sync that fails in the background WHEN checking its event THEN it does not count`() {
        // Given
        val eventName = AnalyticsEventNames.SYNC_FAILED

        // When
        val isCounted = eventName in failureEventsShown

        // Then
        assertFalse(isCounted)
    }
}
