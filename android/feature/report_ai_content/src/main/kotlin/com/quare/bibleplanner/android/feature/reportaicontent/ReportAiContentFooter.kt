package com.quare.bibleplanner.android.feature.reportaicontent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.sheet.SheetActionButtonText
import com.quare.bibleplanner.android.designsystem.sheet.sheetActionButtonMinHeight
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiEvent
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState

private const val SUPPORT_LINK_TAG = "support"
private val footerShape = RoundedCornerShape(16.dp)
private val progressSize = 20.dp
private val progressStrokeWidth = 2.dp

// Why: what went wrong sits beside the button that answers it, in sight even while the form scrolls.
@Composable
internal fun ReportAiContentFooter(
    uiState: ReportAiContentUiState,
    onSendClick: () -> Unit,
    onCloseClick: () -> Unit,
    onEvent: (ReportAiContentUiEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        uiState.failure?.let { failure ->
            FailureMessage(
                failure = failure,
                onSupportClick = { onEvent(ReportAiContentUiEvent.OnWriteToSupportClick) },
            )
        }
        when (uiState.failure) {
            is AiContentReportFailure.LimitReached -> FooterButton(
                text = stringResource(R.string.report_ai_content_close),
                onClick = onCloseClick,
            )

            AiContentReportFailure.SessionEnded -> FooterButton(
                text = stringResource(R.string.report_ai_content_login),
                onClick = { onEvent(ReportAiContentUiEvent.OnLoginClick) },
            )

            AiContentReportFailure.NoConnection, AiContentReportFailure.Unavailable -> FooterButton(
                text = stringResource(R.string.report_ai_content_retry),
                onClick = onSendClick,
                isEnabled = uiState.canSend,
            )

            null -> FooterButton(
                text = stringResource(
                    if (uiState.isSending) R.string.report_ai_content_sending else R.string.report_ai_content_send,
                ),
                onClick = onSendClick,
                isEnabled = uiState.canSend,
                isBusy = uiState.isSending,
            )
        }
    }
}

@Composable
private fun FailureMessage(
    failure: AiContentReportFailure,
    onSupportClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        shape = footerShape,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Text(
            text = failure.toMessage(onSupportClick = onSupportClick),
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AiContentReportFailure.toMessage(onSupportClick: () -> Unit): AnnotatedString = when (this) {
    AiContentReportFailure.NoConnection -> AnnotatedString(stringResource(R.string.report_ai_content_offline))

    is AiContentReportFailure.LimitReached -> createLimitMessage(
        dailyLimit = dailyLimit,
        onSupportClick = onSupportClick,
    )

    AiContentReportFailure.SessionEnded -> AnnotatedString(stringResource(R.string.report_ai_content_session_ended))

    AiContentReportFailure.Unavailable -> AnnotatedString(stringResource(R.string.report_ai_content_unavailable))
}

@Composable
private fun createLimitMessage(
    dailyLimit: Int,
    onSupportClick: () -> Unit,
): AnnotatedString {
    val beginning = stringResource(R.string.report_ai_content_limit, dailyLimit)
    val link = stringResource(R.string.report_ai_content_limit_support_link)
    return buildAnnotatedString {
        append(beginning)
        append(" ")
        withLink(
            LinkAnnotation.Clickable(
                tag = SUPPORT_LINK_TAG,
                styles = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.Underline)),
                linkInteractionListener = { onSupportClick() },
            ),
        ) {
            append(link)
        }
        append(".")
    }
}

@Composable
private fun FooterButton(
    text: String,
    onClick: () -> Unit,
    isEnabled: Boolean = true,
    isBusy: Boolean = false,
) {
    Button(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = sheetActionButtonMinHeight),
        onClick = onClick,
        enabled = isEnabled,
        shape = footerShape,
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(progressSize),
                color = LocalContentColor.current,
                strokeWidth = progressStrokeWidth,
            )
        }
        SheetActionButtonText(text = text)
    }
}
