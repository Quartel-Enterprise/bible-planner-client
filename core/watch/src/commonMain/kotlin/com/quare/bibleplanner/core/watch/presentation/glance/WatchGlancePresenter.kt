package com.quare.bibleplanner.core.watch.presentation.glance

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import com.quare.bibleplanner.core.watch.domain.usecase.SyncStaleWatchData
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.core.watch.presentation.today.toTodayUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: a Tile, a complication and the Smart Stack are drawn by the system from one answer, with no screen to keep a
 * scope or collect a flow, so this presenter answers once and tells when the answer got old.
 */
class WatchGlancePresenter internal constructor(
    private val isSignedOut: IsSignedOut,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val observeSettledUserId: ObserveSettledUserId,
    private val observeWatchPlan: ObserveWatchPlan,
    private val updateDayReadStatus: UpdateDayReadStatusUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val syncStaleWatchData: SyncStaleWatchData,
    private val trackEvent: TrackEvent,
) {
    private val markMutex = Mutex()

    // Why: the system gives a Tile 10 seconds to answer, and renewing an old session may take minutes without a connection.
    private val sessionWait: Duration = 1.seconds

    suspend fun loadUiState(): WatchGlanceUiState = loadPlanOrNull().toUiState()

    /*
     * Why: it answers what to draw too, so a session still being renewed is waited for once, not twice. A second quick
     * tap waits for the first, and then finds the day read. A mark that fails still lets the Tile be drawn.
     */
    suspend fun loadUiStateAfterMarking(day: PlanDayLocationModel): WatchGlanceUiState =
        loadPlanAfterMarkingOrNull(day).toUiState()

    // Why: null when nobody is signed in, whose plan a glance doesn't draw.
    internal suspend fun loadPlanOrNull(): WatchPlanModel? {
        if (isKnownSignedOut()) return null
        syncStaleWatchData()
        return loadPlan()
    }

    internal suspend fun loadPlanAfterMarkingOrNull(day: PlanDayLocationModel): WatchPlanModel? {
        if (isKnownSignedOut()) return null
        markMutex.withLock {
            suspendRunCatching { markIfStillDue(day) }
                .onFailure { throwable -> Logger.e(throwable) { "Failed to mark the day as read from a glance" } }
        }
        syncStaleWatchData()
        return loadPlan()
    }

    /*
     * Why: it also emits when it starts. The process may have ended between the last change and the new drawing, and
     * asking for one that changes nothing costs little.
     */
    fun observeChanges(): Flow<Unit> = observeUiState()
        .distinctUntilChanged()
        .map { }

    // Why: the day drawn may be old by the time it is tapped (another device read it), and then there is nothing to do.
    private suspend fun markIfStillDue(day: PlanDayLocationModel) {
        if ((loadPlan().toTodayUiState(queuedMarks = null) as? WatchTodayUiState.Reading)?.day != day) return
        updateDayReadStatus(
            weekNumber = day.weekNumber,
            dayNumber = day.dayNumber,
            isRead = true,
            readingPlanType = day.readingPlanType,
        )
        trackEvent(
            name = AnalyticsEventNames.DAY_READ_TOGGLED,
            params = mapOf(
                AnalyticsParams.PLAN_TYPE to day.readingPlanType.toAnalyticsValue(),
                AnalyticsParams.WEEK_NUMBER to day.weekNumber,
                AnalyticsParams.DAY_NUMBER to day.dayNumber,
                AnalyticsParams.IS_READ to true,
                AnalyticsParams.SOURCE to SOURCE_VALUE,
            ),
        )
        scheduleWatchSync()
    }

    // Why: having no session is known at once, so only a saved one takes longer, and its account is still connected.
    private suspend fun isKnownSignedOut(): Boolean = withTimeoutOrNull(sessionWait) { isSignedOut() } == true

    private suspend fun loadPlan(): WatchPlanModel = observeWatchPlan().first()

    private fun WatchPlanModel?.toUiState(): WatchGlanceUiState =
        this?.let { plan -> WatchGlanceUiState.Connected(plan.toTodayUiState(queuedMarks = null)) }
            ?: WatchGlanceUiState.NotConnected

    /*
     * Why: a session that failed to refresh has no user id, but isn't signed out, so the ids only say when to look again.
     * The settled one tells the sign-out that comes after such a failure, when the other is already null.
     */
    private fun observeUiState(): Flow<WatchGlanceUiState> = combine(
        merge(observeAuthenticatedUserId(), observeSettledUserId()),
        observeWatchPlan(),
    ) { _, plan ->
        if (isKnownSignedOut()) {
            WatchGlanceUiState.NotConnected
        } else {
            WatchGlanceUiState.Connected(plan.toTodayUiState(queuedMarks = null))
        }
    }

    private companion object {
        const val SOURCE_VALUE = "watch_glance"
    }
}
