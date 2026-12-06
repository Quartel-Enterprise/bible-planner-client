package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.read.domain.model.ReaderRulerLines
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent

private val barHeight = 48.dp
private val buttonSize = 40.dp
private val linesLabelMinWidth = 64.dp
private val dividerHeight = 24.dp

/*
 * Why: a wide reader has no bottom bar and its band has no room for controls beside the handle, so the band's
 * height and the way out of the ruler float over the reading pane. Neutral on purpose: the read pill stays the one
 * filled element of the screen.
 */
@Composable
internal fun ReadingRulerBar(
    lines: Int,
    onEvent: (ReadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier
                .height(barHeight)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RulerBarButton(
                icon = Icons.Default.Remove,
                description = stringResource(R.string.read_ruler_decrease_height),
                isEnabled = lines > ReaderRulerLines.MIN,
                onClick = { onEvent(ReadUiEvent.OnRulerLinesStep(delta = -1)) },
            )
            Text(
                modifier = Modifier
                    .widthIn(min = linesLabelMinWidth)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                text = pluralStringResource(
                    id = R.plurals.read_ruler_lines,
                    count = lines,
                    lines,
                ),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            RulerBarButton(
                icon = Icons.Default.Add,
                description = stringResource(R.string.read_ruler_increase_height),
                isEnabled = lines < ReaderRulerLines.MAX,
                onClick = { onEvent(ReadUiEvent.OnRulerLinesStep(delta = 1)) },
            )
            VerticalDivider(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(dividerHeight),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            RulerBarButton(
                icon = Icons.Default.Close,
                description = stringResource(R.string.read_dismiss_ruler),
                isEnabled = true,
                onClick = { onEvent(ReadUiEvent.OnRulerDismissClick) },
            )
        }
    }
}

@Composable
private fun RulerBarButton(
    icon: ImageVector,
    description: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        modifier = Modifier.size(buttonSize),
        enabled = isEnabled,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
        )
    }
}
