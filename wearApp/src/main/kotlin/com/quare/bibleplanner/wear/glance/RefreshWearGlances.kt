package com.quare.bibleplanner.wear.glance

import android.content.Context
import androidx.wear.tiles.TileService
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.wear.glance.complication.requestComplicationUpdates
import com.quare.bibleplanner.wear.glance.tile.TodayTileService

internal class RefreshWearGlances(
    private val context: Context,
    private val presenter: WatchGlancePresenter,
) {
    // Why: a failure here must not end the syncs started next to it. The hourly drawings go on without this.
    suspend operator fun invoke() {
        suspendRunCatching {
            presenter.observeChanges().collect {
                TileService.getUpdater(context).requestUpdate(TodayTileService::class.java)
                context.requestComplicationUpdates()
            }
        }.onFailure { throwable -> Logger.e(throwable) { "Failed to keep the Tile and the complications current" } }
    }
}
