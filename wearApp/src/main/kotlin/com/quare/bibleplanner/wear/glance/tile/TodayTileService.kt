package com.quare.bibleplanner.wear.glance.tile

import android.content.ComponentName
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.ButtonDefaults.filledButtonColors
import androidx.wear.protolayout.material3.ButtonDefaults.filledTonalButtonColors
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.loadAction
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.wear.WearActivity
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

    override suspend fun MaterialScope.tileResponse(requestParams: TileRequest): Tile {
        requestParams.currentState.lastClickableId
            .toMarkedDayOrNull()
            ?.let { day -> presenter.markAsRead(day) }
        val content = presenter.loadUiState().toTileContent(resources)
        return Tile
            .Builder()
            .setFreshnessIntervalMillis(ZonedDateTime.now().toGlanceFreshnessMillis())
            .setTileTimeline(Timeline.fromLayoutElement(createTileLayout(content)))
            .build()
    }

    private fun MaterialScope.createTileLayout(content: TodayTileContent): LayoutElement = primaryLayout(
        titleSlot = {
            text(
                text = content.title.layoutString,
                maxLines = 2,
            )
        },
        mainSlot = { createMainText(content) },
        bottomSlot = {
            textEdgeButton(
                onClick = content.toClickable(),
                colors = toButtonColors(content),
                labelContent = { text(content.buttonText.layoutString) },
            )
        },
        onClick = createOpenAppClickable(),
    )

    private fun MaterialScope.createMainText(content: TodayTileContent): LayoutElement = Column
        .Builder()
        .addContent(
            text(
                text = content.headline.layoutString,
                typography = Typography.TITLE_LARGE,
                maxLines = 2,
            ),
        ).apply {
            content.details.forEach { detail ->
                addContent(
                    text(
                        text = detail.layoutString,
                        typography = Typography.BODY_SMALL,
                        color = colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }.build()

    private fun TodayTileContent.toClickable(): Clickable = if (dayToMark == null) {
        createOpenAppClickable()
    } else {
        clickable(
            action = loadAction(),
            id = dayToMark.toMarkAsReadClickId(),
        )
    }

    private fun createOpenAppClickable(): Clickable = clickable(
        action = launchAction(ComponentName(this, WearActivity::class.java)),
    )

    private fun MaterialScope.toButtonColors(content: TodayTileContent): ButtonColors = if (content.isMainAction) {
        filledButtonColors()
    } else {
        filledTonalButtonColors()
    }
}
