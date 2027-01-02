package com.quare.bibleplanner.android.designsystem.connection

import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.android.designsystem.action.startFirstAvailableActivity
import com.quare.bibleplanner.core.connection.domain.model.ConnectionIllustration

// Why: the chapter didn't fit, which only the person can solve, in the device's own storage settings.
@Composable
fun StorageFailureContent(
    onRetryClick: () -> Unit,
    onReadDownloadedClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    FailureContent(
        illustration = ConnectionIllustration.NO_STORAGE,
        title = stringResource(R.string.connection_storage_title),
        message = stringResource(R.string.connection_storage_message),
        actionLabel = stringResource(R.string.connection_free_space),
        onActionClick = {
            context.startFirstAvailableActivity(
                Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
        },
        modifier = modifier,
    ) {
        onReadDownloadedClick?.let { ReadDownloadedButton(onClick = it) }
        TextButton(onClick = onRetryClick) {
            Text(text = stringResource(R.string.connection_retry_now))
        }
    }
}
