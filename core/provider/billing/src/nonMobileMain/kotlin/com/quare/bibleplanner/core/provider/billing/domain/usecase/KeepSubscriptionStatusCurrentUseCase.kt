package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.UnsettledFreeStatusHolder
import com.quare.bibleplanner.core.provider.billing.domain.repository.DesktopBillingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

// Why: RevenueCat's REST API pushes nothing, as the stores' SDKs do, so an app left open would stay Pro for good.
internal class KeepSubscriptionStatusCurrentUseCase(
    private val repository: DesktopBillingRepository,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val unsettledFreeStatusHolder: UnsettledFreeStatusHolder,
) {
    private val expirationCheckInterval: Duration = 1.minutes

    // Why: a renewal reaches RevenueCat minutes after the date it was due, and a paying subscriber isn't Free meanwhile.
    private val renewalMargin: Duration = 10.minutes

    // Why: RevenueCat may keep an expired subscription Pro for days, while it retries a card that failed.
    private val endedRefreshInterval: Duration = 15.minutes

    // Why: the person may fix a failed payment on another device, or the store charge it at last, with the app open.
    private val failedPaymentRefreshInterval: Duration = 5.minutes

    // Why: a renewal that didn't come in a day isn't late, and the app would ask about it for as long as it is open.
    private val lateRenewalLimit: Duration = 1.days

    // Why: on the web each tab switch is a return, and a person may switch tabs many times a minute.
    private val returnRefreshInterval: Duration = 1.minutes

    // Why: kept through the background, where a tab switch would otherwise end the wait for a late renewal.
    private var lateRenewalDeadline: Long? = null
    private var lastReturnRefreshTimestamp: Long = 0L

    // Why: coming back to the window starts the checks over, which would put the next retry off each time.
    private var lastStatus: SubscriptionStatus? = null
    private var lastRefreshTimestamp: Long = 0L

    suspend operator fun invoke() {
        // Why: on Windows an app behind the browser is still in the foreground, so coming back to it is told apart.
        combine(
            appForegroundStateHolder.isForeground,
            appForegroundStateHolder.returnCount,
            ::Pair,
        ).collectLatest { (isForeground, _) ->
            if (isForeground) keepCurrentInForeground() else forgetRenewalOnSignOut()
        }
    }

    private suspend fun keepCurrentInForeground() {
        // Why: with no status yet, the sign-in or the first screen that needs it asks for it.
        var isReturnRefreshDue = repository.subscriptionStatus.value != null && isReturnRefreshAllowed()
        // Why: it refreshes in here, so a sign-out cancels the request and its late answer can't bring the old Pro back.
        repository.subscriptionStatus.collectLatest { status ->
            /*
             * Why: a status that just arrived, from a sign-in or a screen, is as fresh as a refresh, so one that
             * arrives already ended isn't asked about again at once. After a sign-out, the next sign-in reads it.
             */
            if (status == null) {
                isReturnRefreshDue = false
            } else if (status != lastStatus) {
                lastRefreshTimestamp = currentTimestampProvider.getCurrentTimestamp()
            }
            lastStatus = status
            // Why: a Free that follows a renewing Pro may be a renewal later than the margin, so it is still asked about.
            lateRenewalDeadline = when (status) {
                is SubscriptionStatus.Pro -> getLateRenewalDeadlineOrNull(status)
                SubscriptionStatus.Free, is SubscriptionStatus.EndedByFailedPayment -> lateRenewalDeadline
                null -> null
            }
            if (status is SubscriptionStatus.Pro) unsettledFreeStatusHolder.onCheckoutEnded()
            while (status != null) {
                val now = currentTimestampProvider.getCurrentTimestamp()
                // Why: a renewal that failed isn't on its way, and the person may come back from fixing it.
                val isRenewalAwaited = isRenewalDue(status, now) && status.failedPayment == null
                val isReturnRefresh = isReturnRefreshDue && !isRenewalAwaited
                val isLateRenewal = status !is SubscriptionStatus.Pro && isBeforeLateRenewalDeadline(now)
                val isUnsettled = status !is SubscriptionStatus.Pro && unsettledFreeStatusHolder.isUnsettled()
                // Why: with Pro gone there may be weeks until the payment, so one that ended is asked about less often.
                val isFailedPaymentRefreshDue = status.failedPayment != null &&
                    if (status is SubscriptionStatus.Pro) {
                        now - lastRefreshTimestamp >= failedPaymentRefreshInterval.inWholeMilliseconds
                    } else {
                        isRetryDue(now, lastRefreshTimestamp)
                    }
                val isRefreshDue = when {
                    isUnsettled -> {
                        val lastAskedTimestamp =
                            maxOf(lastRefreshTimestamp, unsettledFreeStatusHolder.lastAskedTimestamp)
                        now - lastAskedTimestamp >= unsettledFreeStatusHolder.retryInterval.inWholeMilliseconds
                    }

                    isFailedPaymentRefreshDue -> true

                    isLateRenewal -> isRetryDue(now, lastRefreshTimestamp)

                    else -> isEndedRefreshDue(
                        status = status,
                        now = now,
                        lastRefreshTimestamp = lastRefreshTimestamp,
                    )
                }
                if (isReturnRefresh || isRefreshDue) {
                    isReturnRefreshDue = false
                    lastRefreshTimestamp = now
                    if (isReturnRefresh) refreshOnReturn(now) else repository.refreshSubscriptionStatus()
                }
                val isSettled = status.expirationTimestampOrNull == null && status.failedPayment == null
                if (isSettled && !isLateRenewal && !isUnsettled) break
                // Why: a single wait until the date would stop counting while the computer sleeps.
                delay(expirationCheckInterval)
            }
        }
    }

    private suspend fun refreshOnReturn(now: Long) {
        val previousTimestamp = lastReturnRefreshTimestamp
        lastReturnRefreshTimestamp = now
        try {
            repository.refreshSubscriptionStatus()
        } catch (exception: CancellationException) {
            // Why: a second return ends the request of the first, which then never counted as an answer.
            lastReturnRefreshTimestamp = previousTimestamp
            throw exception
        }
    }

    private suspend fun forgetRenewalOnSignOut() {
        repository.subscriptionStatus.collect { status ->
            if (status == null) lateRenewalDeadline = null
        }
    }

    private fun isBeforeLateRenewalDeadline(now: Long): Boolean = lateRenewalDeadline
        ?.let { deadline -> now < deadline } == true

    private fun isReturnRefreshAllowed(): Boolean =
        currentTimestampProvider.getCurrentTimestamp() - lastReturnRefreshTimestamp >=
            returnRefreshInterval.inWholeMilliseconds

    private fun getLateRenewalDeadlineOrNull(status: SubscriptionStatus.Pro): Long? = status.expirationTimestamp
        ?.takeIf { status.willRenew }
        ?.let { expirationTimestamp -> expirationTimestamp + lateRenewalLimit.inWholeMilliseconds }

    private fun isEndedRefreshDue(
        status: SubscriptionStatus,
        now: Long,
        lastRefreshTimestamp: Long,
    ): Boolean {
        val endTimestamp = getEndTimestampOrNull(status) ?: return false
        if (now < endTimestamp) return false
        val isFirstAfterEnd = lastRefreshTimestamp < endTimestamp
        return isFirstAfterEnd || isRetryDue(now, lastRefreshTimestamp)
    }

    private fun isRetryDue(
        now: Long,
        lastRefreshTimestamp: Long,
    ): Boolean = now - lastRefreshTimestamp >= endedRefreshInterval.inWholeMilliseconds

    private fun isRenewalDue(
        status: SubscriptionStatus,
        now: Long,
    ): Boolean {
        val expirationTimestamp = status.expirationTimestampOrNull ?: return false
        val endTimestamp = getEndTimestampOrNull(status) ?: return false
        return now in expirationTimestamp until endTimestamp
    }

    private fun getEndTimestampOrNull(status: SubscriptionStatus): Long? {
        val expirationTimestamp = status.expirationTimestampOrNull ?: return null
        val willRenew = (status as? SubscriptionStatus.Pro)?.willRenew == true
        return if (willRenew) expirationTimestamp + renewalMargin.inWholeMilliseconds else expirationTimestamp
    }

    private val SubscriptionStatus.expirationTimestampOrNull: Long?
        get() = (this as? SubscriptionStatus.Pro)?.expirationTimestamp
}
