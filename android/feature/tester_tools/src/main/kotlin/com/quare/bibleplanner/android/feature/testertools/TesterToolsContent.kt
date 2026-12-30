package com.quare.bibleplanner.android.feature.testertools

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.android.designsystem.sheet.SheetActionButtonText
import com.quare.bibleplanner.android.designsystem.sheet.sheetActionButtonMinHeight
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsStatus
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiEvent
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiState

private val sectionSpacing = 16.dp
private val loadingPadding = 32.dp

@Composable
internal fun TesterToolsContent(
    uiState: TesterToolsUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (TesterToolsUiEvent) -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.tester_tools_title),
        subtitle = stringResource(R.string.tester_tools_description),
        onDismiss = { onEvent(TesterToolsUiEvent.OnDismiss) },
        snackbarHostState = snackbarHostState,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(sectionSpacing)) {
            uiState.toNotice()?.let { notice ->
                StatusMessage(
                    text = notice,
                    isRetryOffered = uiState.status == TesterToolsStatus.FAILED,
                    onRetry = { onEvent(TesterToolsUiEvent.OnRetryClick) },
                )
            }
            if (uiState.status == TesterToolsStatus.LOADING) {
                LoadingIndicator()
            }
            // Why: only the server's answer says a test account is signed in, so the card waits for it.
            if (uiState.quotas.isNotEmpty()) {
                TestAccountCard(isProAccount = uiState.isProAccount)
                QuotaList(
                    uiState = uiState,
                    onEvent = onEvent,
                )
                FilledTonalButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = sheetActionButtonMinHeight),
                    onClick = { onEvent(TesterToolsUiEvent.OnResetAllClick) },
                    enabled = uiState.isResetAllEnabled,
                ) {
                    SheetActionButtonText(text = stringResource(R.string.tester_tools_reset_all))
                }
            }
        }
    }
}

@Composable
private fun QuotaList(
    uiState: TesterToolsUiState,
    onEvent: (TesterToolsUiEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(segmentedListGap)) {
        uiState.quotas.forEachIndexed { index, usage ->
            TesterQuotaRow(
                usage = usage,
                isProAccount = uiState.isProAccount,
                isResetEnabled = uiState.isResetEnabled(usage),
                isExhaustEnabled = uiState.isExhaustEnabled(usage),
                index = index,
                count = uiState.quotas.size,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun StatusMessage(
    @StringRes text: Int,
    isRetryOffered: Boolean,
    onRetry: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
            text = stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isRetryOffered) {
            TextButton(onClick = onRetry) {
                Text(text = stringResource(R.string.tester_tools_retry))
            }
        }
    }
}

@Composable
private fun LoadingIndicator() {
    val description = stringResource(R.string.tester_tools_loading)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(loadingPadding),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = description })
    }
}

@StringRes
private fun TesterToolsUiState.toNotice(): Int? = when (status) {
    // Why: a newer server may answer only allowances this build has no row for, and a blank sheet would say nothing.
    TesterToolsStatus.READY -> R.string.tester_tools_no_quotas.takeIf { quotas.isEmpty() }

    TesterToolsStatus.LOADING, TesterToolsStatus.WORKING -> null

    TesterToolsStatus.NOT_A_TEST_ACCOUNT -> R.string.tester_tools_not_a_test_account

    TesterToolsStatus.FAILED -> R.string.tester_tools_failed

    TesterToolsStatus.OFFLINE -> R.string.tester_tools_offline
}
