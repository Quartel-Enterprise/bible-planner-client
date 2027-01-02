package com.quare.bibleplanner.core.watch.presentation.glance

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.todayreading.domain.mapper.toTodayReading
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkDueDayRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import com.quare.bibleplanner.core.watch.domain.usecase.SyncStaleWatchData
import com.quare.bibleplanner.core.watch.presentation.today.toTodayUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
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
    private val observeSelectedPlan: ObserveSelectedPlan,
    private val markDueDayRead: MarkDueDayRead,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val syncStaleWatchData: SyncStaleWatchData,
) {
    // Why: the system gives a Tile 10 seconds to answer, and renewing an old session may take minutes without a connection.
    private val sessionWait: Duration = 1.seconds

    suspend fun loadUiState(): WatchGlanceUiState = loadPlanOrNull().toUiState()

    /*
     * Why: it answers what to draw too, so a session still being renewed is waited for once, not twice. A mark that
     * fails still lets the Tile be drawn.
     */
    suspend fun loadUiStateAfterMarking(day: PlanDayLocationModel): WatchGlanceUiState =
        loadPlanAfterMarkingOrNull(day).toUiState()

    // Why: null when nobody is signed in, whose plan a glance doesn't draw.
    internal suspend fun loadPlanOrNull(): SelectedPlanModel? {
        if (isKnownSignedOut()) return null
        syncStaleWatchData()
        return loadPlan()
    }

    internal suspend fun loadPlanAfterMarkingOrNull(day: PlanDayLocationModel): SelectedPlanModel? {
        if (isKnownSignedOut()) return null
        suspendRunCatching { markIfStillDue(day) }
            .onFailure { throwable -> Logger.e(throwable) { "Failed to mark the day as read from a glance" } }
        syncStaleWatchData()
        return loadPlan()
    }

    /*
     * Why: it also emits when it starts. The process may have ended between the last change and the new drawing, and
     * asking for one that changes nothing costs little.
     */
    fun observeChanges(): Flow<Unit> = observePlanOrNull()
        .map { plan -> plan.toUiState() }
        .distinctUntilChanged()
        .map { }

    /*
     * Why: a session that failed to refresh has no user id, but isn't signed out, so the ids only say when to look again.
     * The settled one tells the sign-out that comes after such a failure, when the other is already null.
     */
    internal fun observePlanOrNull(): Flow<SelectedPlanModel?> = combine(
        merge(observeAuthenticatedUserId(), observeSettledUserId()),
        observeSelectedPlan(),
    ) { _, plan -> if (isKnownSignedOut()) null else plan }

    private suspend fun markIfStillDue(day: PlanDayLocationModel) {
        val isMarked = markDueDayRead(
            day = day,
            source = SOURCE_VALUE,
        )
        if (isMarked) scheduleWatchSync()
    }

    // Why: having no session is known at once, so only a saved one takes longer, and its account is still connected.
    private suspend fun isKnownSignedOut(): Boolean = withTimeoutOrNull(sessionWait) { isSignedOut() } == true

    private suspend fun loadPlan(): SelectedPlanModel = observeSelectedPlan().first()

    private fun SelectedPlanModel?.toUiState(): WatchGlanceUiState =
        this?.let { plan -> WatchGlanceUiState.Connected(plan.toTodayReading().toTodayUiState(queuedMarks = null)) }
            ?: WatchGlanceUiState.NotConnected

    private companion object {
        const val SOURCE_VALUE = "watch_glance"
    }
}
