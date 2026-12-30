package com.quare.bibleplanner.android.feature.testertools

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiEvent

private val outerCorner = 28.dp
private val innerCorner = 4.dp
private val rowPadding = 16.dp
private val rowContentSpacing = 8.dp

@Composable
internal fun TesterQuotaRow(
    usage: TesterQuotaUsageModel,
    isProAccount: Boolean,
    isResetEnabled: Boolean,
    isExhaustEnabled: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onEvent: (TesterToolsUiEvent) -> Unit,
) {
    val name = stringResource(usage.quota.toName())
    val topCorner = if (isFirst) outerCorner else innerCorner
    val bottomCorner = if (isLast) outerCorner else innerCorner
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = topCorner,
            topEnd = topCorner,
            bottomStart = bottomCorner,
            bottomEnd = bottomCorner,
        ),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(rowPadding),
            verticalArrangement = Arrangement.spacedBy(rowContentSpacing),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = usage.toUsageText(isProAccount = isProAccount),
                style = MaterialTheme.typography.bodyMedium,
                color = if (usage.isSpent && !isProAccount) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            if (!isProAccount) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    progress = { usage.toProgress() },
                    color = if (usage.isSpent) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(rowContentSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val resetDescription = stringResource(
                    R.string.tester_tools_reset_description,
                    name,
                )
                FilledTonalButton(
                    modifier = Modifier.semantics { contentDescription = resetDescription },
                    onClick = { onEvent(TesterToolsUiEvent.OnResetClick(usage.quota)) },
                    enabled = isResetEnabled,
                ) {
                    Text(text = stringResource(R.string.tester_tools_reset))
                }
                val exhaustDescription = stringResource(
                    R.string.tester_tools_exhaust_description,
                    name,
                )
                OutlinedButton(
                    modifier = Modifier.semantics { contentDescription = exhaustDescription },
                    onClick = { onEvent(TesterToolsUiEvent.OnExhaustClick(usage.quota)) },
                    enabled = isExhaustEnabled,
                ) {
                    Text(text = stringResource(R.string.tester_tools_exhaust))
                }
            }
        }
    }
}

@Composable
private fun TesterQuotaUsageModel.toUsageText(isProAccount: Boolean): String = when {
    isProAccount -> stringResource(R.string.tester_tools_unlimited_on_pro)

    isSpent -> stringResource(
        R.string.tester_tools_usage_spent,
        used,
        limit,
    )

    else -> stringResource(
        R.string.tester_tools_usage,
        used,
        limit,
    )
}

// Why: an allowance turned off has a limit of zero, which is spent and not a division.
private fun TesterQuotaUsageModel.toProgress(): Float {
    val isTurnedOff = limit <= 0
    return if (isTurnedOff) 1f else (used.toFloat() / limit).coerceIn(0f, 1f)
}

@StringRes
private fun TesterQuota.toName(): Int = when (this) {
    TesterQuota.DAY_STUDY -> R.string.tester_tools_quota_day_study
    TesterQuota.CHAPTER_STUDY -> R.string.tester_tools_quota_chapter_study
    TesterQuota.CHAPTER_LISTENING -> R.string.tester_tools_quota_chapter_listening
    TesterQuota.CHAT -> R.string.tester_tools_quota_chat
    TesterQuota.REWARDED_STUDY -> R.string.tester_tools_quota_rewarded_study
}
