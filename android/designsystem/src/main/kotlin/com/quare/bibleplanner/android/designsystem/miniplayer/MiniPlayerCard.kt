package com.quare.bibleplanner.android.designsystem.miniplayer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val rowMinHeight = 48.dp
private val cardCorner = 20.dp
private val progressHeight = 3.dp
private val contentMaxWidth = 640.dp
private val wideRowMinWidth = 340.dp
private val cardHorizontalPadding = 16.dp
private val cardVerticalPadding = 4.dp
private val contentStartPadding = 12.dp
private val contentVerticalPadding = 8.dp

/*
 * Why: a card floating over the screen like the toolbar below it, not a bar across the screen, shared by the chapter's
 * and the episode's mini players. A null progress (a notice, not playing anything to show progress of) keeps the
 * line's room, because the reader reserves the card's height and the text would jump. The row is told whether it is
 * wide enough for its leading icon beside an action button.
 */
@Composable
fun MiniPlayerCard(
    progress: Float?,
    modifier: Modifier = Modifier,
    row: @Composable RowScope.(isWide: Boolean) -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = cardHorizontalPadding,
                vertical = cardVerticalPadding,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth(),
            shape = RoundedCornerShape(cardCorner),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(
                    start = contentStartPadding,
                    end = 6.dp,
                    top = contentVerticalPadding,
                    bottom = contentVerticalPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (progress == null) {
                    Spacer(modifier = Modifier.height(progressHeight))
                } else {
                    MiniPlayerProgressIndicator(progress)
                }
                BoxWithConstraints {
                    val isWide = maxWidth >= wideRowMinWidth
                    Row(
                        modifier = Modifier.heightIn(min = rowMinHeight),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row(isWide)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressIndicator(progress: Float) {
    val animatedProgress by animateFloatAsState(targetValue = progress)
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 6.dp)
            .height(progressHeight)
            // Why: decoration, as the bar's strip was; the remaining time is already in the subtitle.
            .clearAndSetSemantics {},
        trackColor = MaterialTheme.colorScheme.outlineVariant,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

/*
 * Why: the title and subtitle are what opens the player, so the buttons beside them keep their own taps. isAnimating
 * is null for a notice, which shows no equalizer.
 */
@Composable
fun RowScope.MiniPlayerTitleColumn(
    title: String,
    subtitle: String,
    isAnimating: Boolean?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = 6.dp,
                vertical = 4.dp,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                modifier = Modifier.weight(
                    weight = 1f,
                    fill = false,
                ),
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            isAnimating?.let { ListeningEqualizerIndicator(isAnimating = it) }
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MiniPlayerCloseButton(
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Why: where the root's card starts its row, for a screen that shrinks into what the card leads with (an episode's stage).
fun Density.getMiniPlayerRowStartPx(windowWidthPx: Float): Float {
    val cardWidth = minOf(windowWidthPx - 2 * cardHorizontalPadding.toPx(), contentMaxWidth.toPx())
    return (windowWidthPx - cardWidth) / 2 + contentStartPadding.toPx()
}

// Why: the middle of the root's card row, resting baseInsetPx above the window's bottom (RootMiniPlayerState).
fun Density.getMiniPlayerRowCenterYPx(
    windowHeightPx: Float,
    baseInsetPx: Float,
): Float = windowHeightPx - baseInsetPx - rootMiniPlayerBottomGap.toPx() - cardVerticalPadding.toPx() -
    contentVerticalPadding.toPx() - rowMinHeight.toPx() / 2
