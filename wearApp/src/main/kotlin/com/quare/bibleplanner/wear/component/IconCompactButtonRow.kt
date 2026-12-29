package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme

private val spacing = 4.dp

/*
 * Why: with the largest text, two long words side by side are wider than a small watch. The icons go before a word is cut,
 * since the word alone still says what the button does.
 */
@Composable
internal fun IconCompactButtonRow(
    actions: List<IconCompactButtonAction>,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val textStyle = MaterialTheme.typography.labelSmall
    BoxWithConstraints(modifier) {
        val textsWidth = actions.sumOf { action ->
            textMeasurer
                .measure(
                    text = action.text,
                    style = textStyle,
                    maxLines = 1,
                    softWrap = false,
                ).size
                .width
        }
        val widthAroundTexts = iconCompactButtonWidthAroundText * actions.size + spacing * (actions.size - 1)
        val rowWidth = textsWidth + with(LocalDensity.current) { widthAroundTexts.roundToPx() }
        val hasIcons = rowWidth <= constraints.maxWidth
        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            actions.forEach { action ->
                IconCompactButton(
                    icon = action.icon.takeIf { hasIcons },
                    text = action.text,
                    onClick = action.onClick,
                    modifier = Modifier.trimTapTarget(),
                )
            }
        }
    }
}
