package com.quare.bibleplanner.feature.paymentfailed.domain.usecase.impl

import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PaymentFailedNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.FailedPayment
import com.quare.bibleplanner.core.provider.billing.domain.model.PaymentFailedSource
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetPaymentPageUrl
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.mapper.toPaymentFailedParams
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.paymentfailed.domain.PaymentFailedPreferences
import com.quare.bibleplanner.feature.paymentfailed.domain.usecase.ObservePaymentFailedNotice
import kotlinx.coroutines.flow.combine

internal class ObservePaymentFailedNoticeUseCase(
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase,
    private val getPaymentPageUrl: GetPaymentPageUrl,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val paymentFailedPreferences: PaymentFailedPreferences,
    private val localDateTimeProvider: LocalDateTimeProvider,
    private val platform: Platform,
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
) : ObservePaymentFailedNotice {
    override suspend fun invoke() {
        // Why: the Windows app doesn't draw this route yet.
        if (platform == Platform.Desktop.Windows) return
        // Why: a notice opened in the background would count as seen by someone who never saw it.
        combine(
            getSubscriptionStatusFlow(),
            appForegroundStateHolder.isForeground,
        ) { status, isForeground -> status.takeIf { isForeground } }
            .collect { status ->
                val failedPayment = status?.failedPayment ?: return@collect
                showOnce(
                    status = status,
                    failedPayment = failedPayment,
                )
            }
    }

    private suspend fun showOnce(
        status: SubscriptionStatus,
        failedPayment: FailedPayment,
    ) {
        if (paymentFailedPreferences.getNoticedFailureTimestamp() == failedPayment.detectedTimestamp) return
        paymentFailedPreferences.setNoticedFailureTimestamp(failedPayment.detectedTimestamp)
        trackEvent(
            name = AnalyticsEventNames.PAYMENT_FAILED_WARNING_SHOWN,
            params = status.toPaymentFailedParams(PaymentFailedSource.STARTUP),
        )
        navigator.navigate(
            PaymentFailedNavRoute(
                isProEnded = status !is SubscriptionStatus.Pro,
                proEndDate = failedPayment.proEndTimestamp
                    ?.let(localDateTimeProvider::getLocalDateTime)
                    ?.date
                    ?.toString(),
                hasPaymentPage = getPaymentPageUrl(status) != null,
            ),
        )
    }
}
