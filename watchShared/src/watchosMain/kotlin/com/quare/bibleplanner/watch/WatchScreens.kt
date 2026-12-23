package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.domain.model.WatchScreen
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreen
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPresenter
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayUiAction
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayUiState
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompletePresenter
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiAction
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiState
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiAction
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

object WatchScreens {
    private val koin get() = KoinPlatform.getKoin()

    @Throws(Exception::class)
    fun createToday(): WatchPresenterHolder<WatchTodayPresenter, WatchTodayUiState, WatchTodayUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchTodayPresenter> { parametersOf(coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createDay(
        day: PlanDayLocationModel,
    ): WatchPresenterHolder<WatchDayPresenter, WatchDayUiState, WatchDayUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchDayPresenter> { parametersOf(day, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun createDayComplete(
        day: PlanDayLocationModel,
    ): WatchPresenterHolder<WatchDayCompletePresenter, WatchDayCompleteUiState, WatchDayCompleteUiAction> {
        val coroutineScope = createScreenScope()
        val presenter = koin.get<WatchDayCompletePresenter> { parametersOf(day, coroutineScope) }
        return WatchPresenterHolder(
            presenter = presenter,
            uiState = presenter.uiState,
            uiAction = presenter.uiAction,
            coroutineScope = coroutineScope,
        )
    }

    @Throws(Exception::class)
    fun trackScreen(screen: WatchScreen) {
        koin.get<TrackWatchScreen>()(screen)
    }

    // Why: book names are bundled strings of the shared code.
    fun getReadingLabel(passages: List<PassageModel>): String = passages.getReadingLabel()

    private fun createScreenScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}
