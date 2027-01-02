package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.toIllustration

/*
 * Why: subject is what the screen could not show ("The study didn't load."), which the cause's own text then explains.
 * At most two buttons: what solves it, and the page about it or the text in a version already here. Trying again by
 * hand is a small link where the app already does it alone. onFixed is null where it must not: a download the person
 * didn't ask for.
 */
@Composable
fun ConnectionFailureContent(
    cause: ConnectionFailureCause,
    subject: String,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = stringResource(cause.messageRes),
    onFixed: (() -> Unit)? = onRetryClick,
    isRetryCostly: Boolean = false,
    onReadDownloadedClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val actions = LocalConnectionActions.current
    val fixLabelRes = cause.fixLabelResOrNull
    onFixed?.let { retry ->
        RetryWhenFixedEffect(
            cause = cause,
            isRetryCostly = isRetryCostly,
            onRetry = retry,
        )
    }
    ConnectionFailureShownEffect()
    FailureContent(
        illustration = cause.toIllustration(),
        title = stringResource(cause.titleRes),
        message = "$subject $message",
        actionLabel = stringResource(fixLabelRes ?: R.string.connection_retry),
        onActionClick = { if (fixLabelRes == null) onRetryClick() else context.openConnectionFix(cause) },
        modifier = modifier,
    ) {
        if (onReadDownloadedClick != null) {
            ReadDownloadedButton(onClick = onReadDownloadedClick)
        } else {
            actions?.let {
                TextButton(onClick = { it.openTrouble(cause) }) {
                    Text(
                        text = stringResource(R.string.connection_understand),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        // Why: an AI request that failed alone is not repeated, so only a fix the person makes is promised to be heard.
        if (onFixed != null && (!isRetryCostly || fixLabelRes != null)) {
            ConnectionAutoRetryRow(
                cause = cause,
                onRetryClick = onRetryClick.takeIf { fixLabelRes != null },
            )
        } else if (fixLabelRes != null) {
            TextButton(onClick = onRetryClick) {
                Text(text = stringResource(R.string.connection_retry_now))
            }
        }
    }
}
