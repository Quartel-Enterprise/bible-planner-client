package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.toIllustration

// Why: below this height (a phone on its side) the picture shrinks, so the buttons stay in sight.
private val shortHeight = 420.dp
private val smallPictureMaxWidth = 120.dp
private val largePictureMaxWidth = 260.dp
private val contentMaxWidth = 480.dp
private val buttonMaxWidth = 360.dp

/*
 * Why: subject is what the screen could not show ("The study didn't load."), which the cause's own text then explains.
 * At most two buttons: what solves it, and the page about it. Trying again by hand is a small link where the app
 * already does it alone.
 */
@Composable
fun ConnectionFailureContent(
    cause: ConnectionFailureCause,
    subject: String,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val actions = LocalConnectionActions.current
    val fixLabelRes = cause.fixLabelResOrNull
    ConnectionFailureShownEffect()
    RetryWhenFixedEffect(
        cause = cause,
        onRetry = onRetryClick,
    )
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
                illustration = cause.toIllustration(),
                modifier = Modifier.widthIn(max = pictureMaxWidth),
            )
            Text(
                text = stringResource(cause.titleRes),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "$subject ${stringResource(cause.messageRes)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = { if (fixLabelRes == null) onRetryClick() else context.openConnectionFix(cause) },
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = buttonMaxWidth)
                    .fillMaxWidth(),
            ) {
                Text(text = stringResource(fixLabelRes ?: R.string.connection_retry))
            }
            actions?.let {
                TextButton(onClick = { it.openTrouble(cause) }) {
                    Text(
                        text = stringResource(R.string.connection_understand),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (fixLabelRes != null) {
                ConnectionAutoRetryRow(
                    cause = cause,
                    onRetryClick = onRetryClick,
                )
            }
        }
    }
}
