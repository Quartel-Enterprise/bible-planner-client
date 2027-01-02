package com.quare.bibleplanner.android.designsystem.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/*
 * Why: "-10" or "+10" in place of the position bar's thumb while the keys skip, as a video site shows it. It spans the
 * bar to follow the position, and stays whole at both ends. A screen reader hears the position itself.
 */
@Composable
fun SkipBubble(
    run: SkipRun,
    fraction: Float,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        content = {
            Text(
                modifier = Modifier
                    .background(
                        color = containerColor,
                        shape = CircleShape,
                    ).padding(
                        horizontal = 10.dp,
                        vertical = 3.dp,
                    ),
                text = if (run.seconds > 0) "+${run.seconds}" else run.seconds.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
        },
    ) { measurables, constraints ->
        val bubble = measurables.first().measure(
            constraints.copy(
                minWidth = 0,
                minHeight = 0,
            ),
        )
        layout(
            width = constraints.maxWidth,
            height = bubble.height,
        ) {
            val center = (constraints.maxWidth * fraction.coerceIn(0f, 1f)).toInt()
            bubble.placeRelative(
                x = (center - bubble.width / 2).coerceIn(
                    minimumValue = 0,
                    maximumValue = (constraints.maxWidth - bubble.width).coerceAtLeast(0),
                ),
                y = 0,
            )
        }
    }
}
