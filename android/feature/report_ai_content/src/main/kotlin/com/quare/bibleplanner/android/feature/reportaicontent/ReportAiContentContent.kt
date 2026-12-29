package com.quare.bibleplanner.android.feature.reportaicontent

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListDefaults
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.list.segmentedListInnerCorner
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.android.designsystem.text.rememberSyncedTextFieldState
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiEvent
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState

private const val EXCERPT_MAX_LINES = 3
private const val COMMENT_MIN_LINES = 2
private const val COMMENT_MAX_LINES = 5
private const val PLACE_SEPARATOR = " · "
private val boxShape = RoundedCornerShape(16.dp)

@Composable
internal fun ReportAiContentContent(
    uiState: ReportAiContentUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (ReportAiContentUiEvent) -> Unit,
) {
    val commentFieldState = rememberSyncedTextFieldState(
        value = uiState.comment,
        onValueChange = { text -> onEvent(ReportAiContentUiEvent.OnCommentChanged(text)) },
    )
    AppModalBottomSheet(
        title = stringResource(R.string.report_ai_content_title),
        onDismiss = { onEvent(ReportAiContentUiEvent.OnDismiss) },
        snackbarHostState = snackbarHostState,
        footer = { sheetCloseGuard ->
            ReportAiContentFooter(
                uiState = uiState,
                onSendClick = {
                    commentFieldState.sendLatest()
                    onEvent(ReportAiContentUiEvent.OnSendClick)
                },
                onCloseClick = { sheetCloseGuard.close { onEvent(ReportAiContentUiEvent.OnDismiss) } },
                onEvent = onEvent,
            )
        },
    ) {
        ExcerptBox(uiState = uiState)
        FieldLabel(text = stringResource(R.string.report_ai_content_reason_label))
        ReasonsList(
            uiState = uiState,
            onReasonClick = { reason -> onEvent(ReportAiContentUiEvent.OnReasonClick(reason)) },
        )
        FieldLabel(text = stringResource(R.string.report_ai_content_comment_label))
        OutlinedTextField(
            state = commentFieldState.textFieldState,
            modifier = Modifier.fillMaxWidth(),
            readOnly = uiState.isSending,
            inputTransformation = InputTransformation.maxLength(ReportAiContentUiState.MAX_COMMENT_LENGTH),
            placeholder = { Text(text = stringResource(R.string.report_ai_content_comment_placeholder)) },
            shape = boxShape,
            lineLimits = TextFieldLineLimits.MultiLine(
                minHeightInLines = COMMENT_MIN_LINES,
                maxHeightInLines = COMMENT_MAX_LINES,
            ),
        )
        Text(
            text = stringResource(R.string.report_ai_content_note),
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ExcerptBox(uiState: ReportAiContentUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = boxShape,
        color = SegmentedListDefaults.sheetRowColor,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = listOfNotNull(stringResource(uiState.source.nameRes), uiState.reference)
                    .joinToString(PLACE_SEPARATOR),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.report_ai_content_excerpt, uiState.content),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = EXCERPT_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .padding(
                top = 20.dp,
                bottom = 8.dp,
            ).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun ReasonsList(
    uiState: ReportAiContentUiState,
    onReasonClick: (AiContentReportReason) -> Unit,
) {
    SegmentedListColumn(modifier = Modifier.selectableGroup()) {
        uiState.reasons.forEach { reason ->
            val isSelected = reason == uiState.selectedReason
            SegmentedListRow(
                // Why: clipped first, so the press ripple follows the row's own corners.
                modifier = Modifier
                    .clip(RoundedCornerShape(segmentedListInnerCorner))
                    .selectable(
                        selected = isSelected,
                        enabled = !uiState.isSending,
                        role = Role.RadioButton,
                        onClick = { onReasonClick(reason) },
                    ),
                color = SegmentedListDefaults.sheetRowColor,
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = null,
                )
                Text(
                    text = stringResource(reason.nameRes),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@get:StringRes
private val AiContentSource.nameRes: Int
    get() = when (this) {
        AiContentSource.CHAT -> R.string.report_ai_content_source_chat
        AiContentSource.DAY_STUDY -> R.string.report_ai_content_source_day_study
        AiContentSource.CHAPTER_STUDY -> R.string.report_ai_content_source_chapter_study
    }

@get:StringRes
private val AiContentReportReason.nameRes: Int
    get() = when (this) {
        AiContentReportReason.OFFENSIVE -> R.string.report_ai_content_reason_offensive
        AiContentReportReason.WRONG -> R.string.report_ai_content_reason_wrong
        AiContentReportReason.OTHER -> R.string.report_ai_content_reason_other
    }
