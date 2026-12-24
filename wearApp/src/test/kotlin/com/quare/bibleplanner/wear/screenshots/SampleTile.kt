package com.quare.bibleplanner.wear.screenshots

import android.content.Context
import android.content.res.Configuration
import android.util.DisplayMetrics
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.wear.protolayout.DeviceParametersBuilders
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.LayoutElementBuilders.Layout
import androidx.wear.protolayout.ResourceBuilders.Resources
import androidx.wear.protolayout.expression.VersionBuilders.VersionInfo
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.tiles.renderer.TileRenderer
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceUiState
import com.quare.bibleplanner.core.watch.storescreenshots.sampleToday
import com.quare.bibleplanner.wear.glance.tile.createTodayTileLayout
import com.quare.bibleplanner.wear.glance.tile.toTileContent
import com.quare.bibleplanner.wear.theme.toTileColorScheme
import com.quare.bibleplanner.wear.theme.wearColorScheme
import java.util.concurrent.Executor

private val sameThread = Executor(Runnable::run)

/** The Tile of the same day as Today's, drawn by the renderer the system draws it with. */
@Composable
internal fun SampleTile() {
    AndroidView(
        factory = ::createTileView,
        modifier = Modifier.fillMaxSize(),
    )
}

private fun createTileView(context: Context): View {
    val parent = FrameLayout(context)
    val layout = materialScope(
        context = context,
        deviceConfiguration = context.resources.configuration.toDeviceParameters(),
        allowDynamicTheme = false,
        defaultColorScheme = wearColorScheme.toTileColorScheme(),
    ) {
        createTodayTileLayout(
            content = WatchGlanceUiState.Connected(sampleToday).toTileContent(context.resources),
            drawnAtMillis = 0,
        )
    }
    TileRenderer(context, sameThread) {}.inflateAsync(
        Layout.fromLayoutElement(layout),
        Resources.Builder().setVersion("0").build(),
        parent,
    )
    return parent
}

private fun Configuration.toDeviceParameters(): DeviceParameters = DeviceParameters
    .Builder()
    .setScreenWidthDp(screenWidthDp)
    .setScreenHeightDp(screenHeightDp)
    .setScreenDensity(densityDpi / DisplayMetrics.DENSITY_DEFAULT.toFloat())
    .setFontScale(fontScale)
    .setScreenShape(DeviceParametersBuilders.SCREEN_SHAPE_ROUND)
    .setDevicePlatform(DeviceParametersBuilders.DEVICE_PLATFORM_WEAR_OS)
    // Why: without it the Tile is drawn as on the oldest watches, whose button doesn't follow the screen's edge.
    .setRendererSchemaVersion(VersionInfo.CURRENT)
    .build()
