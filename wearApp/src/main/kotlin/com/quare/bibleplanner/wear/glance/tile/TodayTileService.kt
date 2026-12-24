package com.quare.bibleplanner.wear.glance.tile

import android.content.Context
import android.content.SharedPreferences
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.wear.glance.toGlanceFreshnessMillis
import com.quare.bibleplanner.wear.theme.toTileColorScheme
import com.quare.bibleplanner.wear.theme.wearColorScheme
import org.koin.android.ext.android.inject
import java.time.ZonedDateTime

class TodayTileService :
    Material3TileService(
        allowDynamicTheme = false,
        defaultColorScheme = wearColorScheme.toTileColorScheme(),
    ) {
    private val presenter: WatchGlancePresenter by inject()
    private val handledClicks: SharedPreferences by lazy {
        getSharedPreferences(HANDLED_CLICKS_PREFERENCES, Context.MODE_PRIVATE)
    }

    override suspend fun MaterialScope.tileResponse(requestParams: TileRequest): Tile {
        val markedDay = findNewMarkedDay(requestParams.currentState.lastClickableId)
        val uiState = if (markedDay == null) presenter.loadUiState() else presenter.loadUiStateAfterMarking(markedDay)
        val content = uiState.toTileContent(resources)
        val now = ZonedDateTime.now()
        return Tile
            .Builder()
            .setFreshnessIntervalMillis(now.toGlanceFreshnessMillis())
            .setTileTimeline(
                Timeline.fromLayoutElement(
                    createTodayTileLayout(
                        content = content,
                        drawnAtMillis = now.toInstant().toEpochMilli(),
                    ),
                ),
            ).build()
    }

    /*
     * Why: the request after a tap may not be the last one to carry its id, and a day unmarked in the app since then
     * would be marked again. Each drawing gives its button a new id, so a new tap never looks like an old one.
     */
    private fun findNewMarkedDay(clickId: String): PlanDayLocationModel? {
        val day = clickId.toMarkedDayOrNull() ?: return null
        if (handledClicks.getString(LAST_HANDLED_CLICK_KEY, null) == clickId) return null
        handledClicks.edit().putString(LAST_HANDLED_CLICK_KEY, clickId).apply()
        return day
    }

    private companion object {
        const val HANDLED_CLICKS_PREFERENCES = "wear_tile_clicks"
        const val LAST_HANDLED_CLICK_KEY = "last_handled_click_id"
    }
}
