package com.quare.bibleplanner.wear.glance

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.wear.glance.complication.TodayComplicationService
import com.quare.bibleplanner.wear.glance.tile.TodayTileService

internal class RefreshWearGlances(
    private val context: Context,
    private val presenter: WatchGlancePresenter,
) {
    suspend operator fun invoke() {
        presenter.observeChanges().collect { requestUpdates() }
    }

    private fun requestUpdates() {
        TileService.getUpdater(context).requestUpdate(TodayTileService::class.java)
        ComplicationDataSourceUpdateRequester
            .create(
                context = context,
                complicationDataSourceComponent = ComponentName(context, TodayComplicationService::class.java),
            ).requestUpdateAll()
    }
}
