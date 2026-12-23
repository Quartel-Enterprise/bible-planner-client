package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.loginwarning.LoginWarningReason
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLockReason

/*
 * Why: a Pro episode opens the paywall; signed out, the login warning goes over it, since buying Pro needs an account
 * and the paywall is still there once the person signs in.
 */
internal class EpisodeAccessGate(
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
) {
    suspend fun requestAccess(
        bookId: BookId,
        episode: EpisodeModel,
        isPro: Boolean,
    ): Boolean {
        if (!episode.isLocked(isPro)) return true
        openLock(
            bookId = bookId,
            episodeNumber = episode.number,
            source = null,
        )
        return false
    }

    // Why: downloading is Pro for every episode, the free introduction too.
    suspend fun requestDownloadAccess(
        bookId: BookId,
        episodeNumber: Int,
        isPro: Boolean,
    ): Boolean {
        if (isPro) return true
        openLock(
            bookId = bookId,
            episodeNumber = episodeNumber,
            source = EpisodeAnalyticsSources.DOWNLOAD,
        )
        return false
    }

    private suspend fun openLock(
        bookId: BookId,
        episodeNumber: Int,
        source: String?,
    ) {
        val reason = if (getAuthenticatedUserId() == null) EpisodeLockReason.SIGNED_OUT else EpisodeLockReason.NOT_PRO
        val params = mapOf(
            AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
            AnalyticsParams.EPISODE_NUMBER to episodeNumber,
            AnalyticsParams.REASON to reason.analyticsValue,
        )
        trackEvent(
            name = AnalyticsEventNames.EPISODE_LOCKED,
            params = source?.let { value -> params + (AnalyticsParams.SOURCE to value) } ?: params,
        )
        navigator.navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))
        if (reason == EpisodeLockReason.SIGNED_OUT) {
            navigator.navigate(LoginWarningNavRoute(LoginWarningReason.Episodes.key))
        }
    }
}
