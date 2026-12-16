package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val DISABLED_ALPHA = 0.38f
private const val SKIP_SECONDS_LABEL = "10"
private val skipIconSize = 27.dp

/*
 * Why: Material has no 10-second skip icon, so the circular arrow carries the seconds over it, mirrored forward; the
 * stage draws it in white and the page in its own colors.
 */
@Composable
internal fun EpisodeSkipButton(
    isForward: Boolean,
    isEnabled: Boolean,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    val tint = if (isEnabled) color else color.copy(alpha = DISABLED_ALPHA)
    IconButton(
        enabled = isEnabled,
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .size(skipIconSize)
                    .scale(
                        scaleX = if (isForward) -1f else 1f,
                        scaleY = 1f,
                    ),
            )
            Text(
                text = SKIP_SECONDS_LABEL,
                color = tint,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clearAndSetSemantics {},
            )
        }
    }
}
