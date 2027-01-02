package com.quare.bibleplanner.android.feature.dayreadingcomplete

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.rememberTimeLabel
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteUiEvent
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.ReadingReminderOfferUiState

private val cardIconSize = 22.dp

@Composable
internal fun ReadingReminderOfferCard(
    offer: ReadingReminderOfferUiState,
    onEvent: (DayReadingCompleteUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        // Why: TalkBack reads what changes inside a live region, so it has to be there before the result is.
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        when (offer) {
            ReadingReminderOfferUiState.Hidden -> Unit

            is ReadingReminderOfferUiState.Offered -> DayReadingCard(
                icon = Icons.Rounded.NotificationsNone,
                title = stringResource(R.string.day_reading_complete_reminder_title),
                description = stringResource(
                    R.string.day_reading_complete_reminder_description,
                    rememberTimeLabel(offer.time),
                ),
            ) {
                OfferButtonsRow(onEvent)
            }

            is ReadingReminderOfferUiState.TurnedOn -> DayReadingCard(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(
                    R.string.day_reading_complete_reminder_on_title,
                    rememberTimeLabel(offer.time),
                ),
                description = stringResource(R.string.day_reading_complete_reminder_on_description),
                modifier = Modifier.semantics(mergeDescendants = true) {},
            )

            ReadingReminderOfferUiState.NotAllowed -> DayReadingCard(
                icon = Icons.Rounded.NotificationsOff,
                title = stringResource(R.string.day_reading_complete_reminder_not_allowed_title),
                description = stringResource(R.string.day_reading_complete_reminder_not_allowed_description),
                modifier = Modifier.semantics(mergeDescendants = true) {},
            )
        }
    }
}

@Composable
private fun OfferButtonsRow(onEvent: (DayReadingCompleteUiEvent) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = 8.dp,
            alignment = Alignment.End,
        ),
    ) {
        TextButton(onClick = { onEvent(DayReadingCompleteUiEvent.OnReminderDeclineClick) }) {
            Text(text = stringResource(R.string.day_reading_complete_reminder_decline))
        }
        FilledTonalButton(onClick = { onEvent(DayReadingCompleteUiEvent.OnReminderAcceptClick) }) {
            Text(text = stringResource(R.string.day_reading_complete_reminder_accept))
        }
    }
}

@Composable
internal fun DayReadingCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    buttons: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(
                horizontal = 14.dp,
                vertical = 12.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(cardIconSize),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        buttons()
    }
}
