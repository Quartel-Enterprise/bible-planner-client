package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.connection.domain.model.ConnectionIllustration

// Why: below this height (a phone on its side) the picture shrinks, so the buttons stay in sight.
private val shortHeight = 420.dp
private val smallPictureMaxWidth = 120.dp
private val largePictureMaxWidth = 260.dp
private val contentMaxWidth = 480.dp
private val buttonMaxWidth = 360.dp

// Why: one page for what kept a screen from loading, whatever it was: the drawing, what happened and what solves it.
@Composable
internal fun FailureContent(
    illustration: ConnectionIllustration,
    title: String,
    message: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    otherActions: @Composable ColumnScope.() -> Unit,
) {
    ConnectionFailureShownEffect()
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val pictureMaxWidth = if (maxHeight < shortHeight) smallPictureMaxWidth else largePictureMaxWidth
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ConnectionImage(
                illustration = illustration,
                modifier = Modifier.widthIn(max = pictureMaxWidth),
            )
            Text(
                text = title,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onActionClick,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = buttonMaxWidth)
                    .fillMaxWidth(),
            ) {
                Text(text = actionLabel)
            }
            otherActions()
        }
    }
}
