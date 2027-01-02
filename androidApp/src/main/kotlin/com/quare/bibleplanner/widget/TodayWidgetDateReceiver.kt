package com.quare.bibleplanner.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.quare.bibleplanner.reminder.launchAsync
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.TimeZone

// Why: today's reading is another one at midnight, in another time zone or with the clock changed, and nothing in the app tells it.
internal class TodayWidgetDateReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val observeTodayWidgetUiState: ObserveTodayWidgetUiState by inject()
    private val midnightAlarm: TodayWidgetMidnightAlarm by inject()
    private val isTodayWidgetPlaced: IsTodayWidgetPlaced by inject()
    private val handledActions = setOf(
        ACTION_MIDNIGHT,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_TIME_CHANGED,
    )

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in handledActions || !isTodayWidgetPlaced()) return
        // Why: nothing orders this broadcast after the message that makes the process drop its cached default zone.
        TimeZone.setDefault(null)
        midnightAlarm.set()
        observeTodayWidgetUiState.onDateChanged()
        launchAsync { TodayWidget().updateAll(context) }
    }

    companion object {
        const val ACTION_MIDNIGHT = "com.quare.bibleplanner.widget.MIDNIGHT"
    }
}
