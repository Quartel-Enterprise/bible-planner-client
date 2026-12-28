package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text

// Why: the design's measures. With the library's own, two of these side by side cut their text on a small watch.
private val iconSize = 14.dp
private val startPadding = 8.dp
private val endPadding = 10.dp
private val contentPadding = PaddingValues(
    start = startPadding,
    end = endPadding,
)
private val textOnlyPadding = PaddingValues(horizontal = endPadding)
internal val iconCompactButtonWidthAroundText = startPadding + iconSize + ButtonDefaults.IconSpacing + endPadding

@Composable
internal fun IconCompactButton(
    icon: ImageVector?,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompactButton(
        onClick = onClick,
        modifier = modifier,
        icon = icon?.let { imageVector ->
            {
                Icon(
                    imageVector = imageVector,
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                )
            }
        },
        colors = ButtonDefaults.filledTonalButtonColors(),
        contentPadding = if (icon == null) textOnlyPadding else contentPadding,
    ) {
        Text(text = text)
    }
}
