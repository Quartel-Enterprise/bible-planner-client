package com.quare.bibleplanner.widget

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingReminderScheduler
import com.quare.bibleplanner.core.sync.domain.usecase.SyncOnce
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkTodayWidgetDay
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReadingDays
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenTodayWidget
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.notification.createPlanDayOrNull
import com.quare.bibleplanner.worker.IosBackgroundTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.koin.core.Koin
import org.koin.mp.KoinPlatform

/*
 * Why: called from Swift. iOS draws the widget in a process without the database, so the app leaves it a file with what
 * to draw on today and the next days, and the widget's button runs in the app's process.
 */
object TodayWidgets {
    // Why: for as long as the app runs, since a reading may change on any screen or by a sync.
    @Throws(Exception::class)
    fun createWatcher(): FlowWatcher<TodayWidgetModel> = KoinPlatform.getKoin().run {
        FlowWatcher(
            flow = observeWidget(),
            scope = get<ApplicationScope>(),
        )
    }

    /*
     * Why: it answers what to draw too, since iOS draws the widget again as soon as the button is done. On the
     * application's scope, so a mark iOS gives up waiting for is still saved. Null when nothing could be read.
     */
    suspend fun loadAfterMarking(
        weekNumber: Int,
        dayNumber: Int,
        planTypeName: String,
    ): TodayWidgetModel? {
        // Why: Koin is up by the time a button runs, unless it failed to start, which must not crash the app here too.
        val koin = KoinPlatform.getKoinOrNull() ?: return null
        return koin
            .get<ApplicationScope>()
            .async {
                suspendRunCatching {
                    koin.mark(
                        weekNumber = weekNumber,
                        dayNumber = dayNumber,
                        planTypeName = planTypeName,
                    )
                }.onFailure { throwable -> Logger.e(throwable) { "Failed to mark the day as read from the widget" } }
                suspendRunCatching { koin.observeWidget().first() }
                    .onFailure { throwable -> Logger.e(throwable) { "Failed to read what the widget shows" } }
                    .getOrNull()
            }.await()
    }

    // Why: a widget drawn by another version of the app may name a state or a plan this one doesn't know.
    fun open(
        stateName: String?,
        weekNumber: Int?,
        dayNumber: Int?,
        planTypeName: String?,
    ) {
        val koin = KoinPlatform.getKoinOrNull() ?: return
        val state = TodayReadingState.entries.find { state -> state.name == stateName } ?: return
        koin.get<ApplicationScope>().launch {
            suspendRunCatching {
                koin.get<OpenTodayWidget>().invoke(
                    state = state,
                    day = createPlanDayOrNull(
                        weekNumber = weekNumber,
                        dayNumber = dayNumber,
                        planTypeName = planTypeName,
                    ),
                )
            }.onFailure { throwable -> Logger.e(throwable) { "Failed to open the widget's day" } }
        }
    }

    private suspend fun Koin.mark(
        weekNumber: Int,
        dayNumber: Int,
        planTypeName: String,
    ) {
        val day = createPlanDayOrNull(
            weekNumber = weekNumber,
            dayNumber = dayNumber,
            planTypeName = planTypeName,
        ) ?: return
        if (!get<MarkTodayWidgetDay>().invoke(day)) return
        // Why: nothing else tells the reminder with no screen open, and today's would still ask for what was just read.
        suspendRunCatching { get<PlannedReadingReminderScheduler>().planAgain() }
            .onFailure { throwable -> Logger.e(throwable) { "Failed to plan the reminders again" } }
        startSync()
    }

    /*
     * Why: the app syncs only while it is open, and iOS suspends it right after the button answers, so the sync asks
     * for some more time. One that fails, or is cut short, leaves the mark pending for when the app opens.
     */
    private suspend fun Koin.startSync() {
        val sync = get<ApplicationScope>().launch {
            suspendRunCatching { get<SyncOnce>().invoke() }
                .onFailure { throwable -> Logger.e(throwable) { "Failed to sync the widget's mark" } }
        }
        get<IosBackgroundTask>().run {
            keepAppRunningUntil(
                taskName = SYNC_TASK_NAME,
                work = sync,
                onExpired = sync::cancel,
            )
            awaitRequested()
        }
    }

    // Why: the plan is scored once for each of the days ahead, and Swift collects this on the main thread.
    private fun Koin.observeWidget(): Flow<TodayWidgetModel> = combine(
        get<ObserveTodayReadingDays>().invoke(),
        get<GetAppLanguageFlow>().invoke(),
        get<GetThemeOptionFlow>().invoke(),
    ) { days, language, theme ->
        TodayWidgetModel(
            days = days.map { day -> day.toWidgetDay(language) },
            languageTag = language.toLocaleTag(),
            theme = theme,
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    private const val SYNC_TASK_NAME = "today_widget_sync"
}
