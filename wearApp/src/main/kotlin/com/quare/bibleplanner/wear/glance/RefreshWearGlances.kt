package com.quare.bibleplanner.wear.glance

import android.content.Context
import androidx.wear.tiles.TileService
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.wear.glance.complication.requestComplicationUpdates
import com.quare.bibleplanner.wear.glance.tile.TodayTileService

internal class RefreshWearGlances(
    private val context: Context,
    private val presenter: WatchGlancePresenter,
) {
    suspend operator fun invoke() {
        presenter.observeChanges().collect {
            TileService.getUpdater(context).requestUpdate(TodayTileService::class.java)
            context.requestComplicationUpdates()
        }
    }
}
