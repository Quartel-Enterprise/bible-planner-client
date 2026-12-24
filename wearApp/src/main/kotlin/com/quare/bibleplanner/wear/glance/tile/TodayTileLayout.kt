package com.quare.bibleplanner.wear.glance.tile

import android.content.ComponentName
import androidx.wear.protolayout.ActionBuilders.launchAction
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders.Clickable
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
import com.quare.bibleplanner.wear.WearActivity

internal fun MaterialScope.createTodayTileLayout(
    content: TodayTileContent,
    drawnAtMillis: Long,
): LayoutElement = primaryLayout(
    titleSlot = {
        text(
            text = content.title.layoutString,
            maxLines = 2,
        )
    },
    mainSlot = { createMainText(content) },
    bottomSlot = {
        textEdgeButton(
            onClick = toClickable(
                content = content,
                drawnAtMillis = drawnAtMillis,
            ),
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

private fun MaterialScope.toClickable(
    content: TodayTileContent,
    drawnAtMillis: Long,
): Clickable = if (content.dayToMark == null) {
    createOpenAppClickable()
} else {
    clickable(
        action = loadAction(),
        id = content.dayToMark.toMarkAsReadClickId(drawnAtMillis),
    )
}

private fun MaterialScope.createOpenAppClickable(): Clickable = clickable(
    action = launchAction(ComponentName(context, WearActivity::class.java)),
)

private fun MaterialScope.toButtonColors(content: TodayTileContent): ButtonColors = if (content.isMainAction) {
    filledButtonColors()
} else {
    filledTonalButtonColors()
}
