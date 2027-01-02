package com.quare.bibleplanner.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.todayreading.domain.usecase.PrepareReadingData
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.stateIn
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class TodayWidget :
    GlanceAppWidget(),
    KoinComponent {
    private val prepareReadingData: PrepareReadingData by inject()
    private val observeTodayWidgetUiState: ObserveTodayWidgetUiState by inject()
    private val midnightAlarm: TodayWidgetMidnightAlarm by inject()

    override val sizeMode: SizeMode = SizeMode.Responsive(TodayWidgetSize.entries.map { size -> size.minSize }.toSet())

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        // Why: what an earlier opening of the app or of the widget wrote is still there to draw when this fails.
        suspendRunCatching { prepareReadingData() }
            .onFailure { throwable -> Logger.e(throwable) { "Failed to prepare the widget's reading data" } }
        coroutineScope {
            // Why: read once for the whole drawing, since each reading scores the plan against the whole Bible.
            val uiStates = observeTodayWidgetUiState().stateIn(this)
            /*
             * Why: a process that just started has no trusted time yet, so an alarm set then counts on the phone's clock.
             * Set again once the date drawn is known, it can't wait for a midnight later than that date's.
             */
            midnightAlarm.set()
            provideContent {
                val uiState by uiStates.collectAsState()
                GlanceTheme(colors = uiState.look.toColorProviders(context)) {
                    TodayWidgetLayout(content = uiState.content)
                }
            }
        }
    }
}
