package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.connection.ConnectionFailureContent
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

private val messageTopPadding = 72.dp
private val messageSidePadding = 24.dp
private val messageIconSize = 48.dp

@Composable
internal fun EpisodesFailedContent(
    isAppCheckRejected: Boolean,
    cause: ConnectionFailureCause?,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (cause != null) {
        ConnectionFailureContent(
            cause = cause,
            subject = stringResource(R.string.episodes_connection_subject),
            onRetryClick = onRetryClick,
            modifier = modifier,
        )
        return
    }
    EpisodesMessageContent(
        icon = if (isAppCheckRejected) Icons.Default.GppBad else Icons.Default.CloudOff,
        message = stringResource(
            if (isAppCheckRejected) R.string.episodes_app_check_failed else R.string.episodes_failed,
        ),
        onRetryClick = onRetryClick,
        modifier = modifier,
    )
}

@Composable
internal fun EpisodesMessageContent(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    onRetryClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = messageSidePadding,
                top = messageTopPadding,
                end = messageSidePadding,
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            modifier = Modifier.size(messageIconSize),
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        onRetryClick?.let { onClick ->
            Button(onClick = onClick) {
                Text(text = stringResource(R.string.episodes_retry))
            }
        }
    }
}
