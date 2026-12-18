package com.quare.bibleplanner.android.feature.subscriptiondetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberMediumDateLabel
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchTiming
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchUiModel
import kotlinx.datetime.LocalDateTime

// Why: moving to the annual plan saves money, so it is the filled button; moving to the monthly one stays tonal.
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanSwitchCard(
    planSwitch: PlanSwitchUiModel,
    renewalDate: LocalDateTime?,
    isEnabled: Boolean,
    isBusy: Boolean,
    onSwitchClick: () -> Unit,
) {
    val toAnnual = planSwitch.targetPlan == ProPlanType.ANNUAL
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SegmentedListTitle(text = stringResource(R.string.subscription_details_change_plan))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(planSwitch.targetPlan.toPlanNameRes()),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    planSwitch.savingsPercent?.let { percent ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.subscription_details_save_percent,
                                    percent,
                                ),
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 4.dp,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                planSwitch.targetPriceText?.let { price ->
                    Text(
                        text = stringResource(
                            if (toAnnual) {
                                R.string.subscription_details_price_per_year
                            } else {
                                R.string.subscription_details_price_per_month
                            },
                            price,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SwitchButton(
                    label = stringResource(
                        if (toAnnual) {
                            R.string.subscription_details_switch_to_annual
                        } else {
                            R.string.subscription_details_switch_to_monthly
                        },
                    ),
                    isPrimary = toAnnual,
                    isEnabled = isEnabled,
                    isBusy = isBusy,
                    isExternal = planSwitch.timing == PlanSwitchTiming.IN_PORTAL,
                    onClick = onSwitchClick,
                )
                Text(
                    text = timingNote(
                        timing = planSwitch.timing,
                        renewalDate = renewalDate,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SwitchButton(
    label: String,
    isPrimary: Boolean,
    isEnabled: Boolean,
    isBusy: Boolean,
    isExternal: Boolean,
    onClick: () -> Unit,
) {
    val modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
    val content: @Composable () -> Unit = {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
            )
            if (isExternal) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(ButtonDefaults.IconSize),
                )
            }
        }
    }
    if (isPrimary) {
        Button(
            onClick = onClick,
            enabled = isEnabled,
            modifier = modifier,
        ) { content() }
    } else {
        FilledTonalButton(
            onClick = onClick,
            enabled = isEnabled,
            modifier = modifier,
        ) { content() }
    }
}

@Composable
private fun timingNote(
    timing: PlanSwitchTiming,
    renewalDate: LocalDateTime?,
): String = when (timing) {
    PlanSwitchTiming.CHARGED_TODAY_DAYS_ADDED -> stringResource(
        R.string.subscription_details_note_charged_today_days_added,
    )

    PlanSwitchTiming.CHARGED_TODAY_REST_REFUNDED -> stringResource(
        R.string.subscription_details_note_charged_today_rest_refunded,
    )

    PlanSwitchTiming.SWITCHED_NOW_BILLED_AT_RENEWAL -> stringResource(
        R.string.subscription_details_note_switched_now_billed_at_renewal,
        renewalDate?.let { date -> rememberMediumDateLabel(date.date) }.orEmpty(),
    )

    PlanSwitchTiming.AT_NEXT_RENEWAL -> stringResource(
        R.string.subscription_details_note_at_next_renewal,
        renewalDate?.let { date -> rememberMediumDateLabel(date.date) }.orEmpty(),
    )

    PlanSwitchTiming.IN_PORTAL -> stringResource(R.string.subscription_details_note_portal)
}
