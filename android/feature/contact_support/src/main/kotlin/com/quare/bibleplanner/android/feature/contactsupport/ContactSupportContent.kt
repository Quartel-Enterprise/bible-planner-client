package com.quare.bibleplanner.android.feature.contactsupport

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.icon.SheetIconTile
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.sheet.SheetCloseButton
import com.quare.bibleplanner.android.designsystem.sheet.SheetOrSidePanel
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.core.model.support.SupportContact
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiEvent
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import software.quare.loadable.valueOrNull

@Composable
internal fun ContactSupportContent(
    uiState: ContactSupportUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (ContactSupportUiEvent) -> Unit,
) {
    val sheetCloseGuard = rememberSheetCloseGuard()
    // Why: a double tap on open email would otherwise launch the email app twice.
    // Why: held outside the sheet's two forms, so a rotation between them keeps the position.
    val scrollState = rememberScrollState()
    val hasWhatsApp = uiState.whatsAppNumber != null
    SheetOrSidePanel(
        sheetCloseGuard = sheetCloseGuard,
        onDismiss = { onEvent(ContactSupportUiEvent.OnDismiss) },
    ) { hasCloseButton ->
        Box {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                    .fillMaxWidth()
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        bottom = 16.dp,
                    ).verticalScroll(scrollState),
            ) {
                SheetIconTile(
                    imageVector = if (hasWhatsApp) Icons.AutoMirrored.Rounded.Chat else Icons.Rounded.Email,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.contact_support_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        if (hasWhatsApp) {
                            R.string.contact_support_channels_description
                        } else {
                            R.string.contact_support_description
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                SectionLabel(
                    textRes = if (hasWhatsApp) {
                        R.string.contact_support_address_label
                    } else {
                        R.string.contact_support_email_to_label
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                InfoCard {
                    EmailToRow(onCopyClick = { onEvent(ContactSupportUiEvent.OnCopyEmailClick) })
                }
                Spacer(modifier = Modifier.height(16.dp))
                SectionLabel(
                    textRes = if (hasWhatsApp) {
                        R.string.contact_support_message_diagnostics_header
                    } else {
                        R.string.contact_support_diagnostics_header
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                DiagnosticsCard(uiState = uiState)
                Spacer(modifier = Modifier.height(24.dp))
                ContactSupportFooter(
                    hasWhatsApp = hasWhatsApp,
                    onEvent = onEvent,
                )
            }
            if (hasCloseButton) {
                SheetCloseButton(
                    onClick = { sheetCloseGuard.close { onEvent(ContactSupportUiEvent.OnDismiss) } },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 8.dp)
                        // Why: opaque in the sheet's color, so a card scrolling under it doesn't draw through the X.
                        .background(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = CircleShape,
                        ),
                )
            }
            SnackbarHost(
                modifier = Modifier.align(Alignment.BottomCenter),
                hostState = snackbarHostState,
            )
        }
    }
}

@Composable
private fun SectionLabel(
    @StringRes textRes: Int,
) {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() },
        text = stringResource(textRes).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DiagnosticsCard(uiState: ContactSupportUiState) {
    InfoCard {
        DiagnosticsRow(
            label = stringResource(R.string.contact_support_app_version_label),
            value = uiState.appVersion,
        )
        DiagnosticsRow(
            label = stringResource(R.string.contact_support_platform_label),
            value = stringResource(uiState.platform.toLabel()),
        )
        DiagnosticsRow(
            label = stringResource(R.string.contact_support_language_label),
            value = uiState.selectedLanguage
                .valueOrNull()
                ?.let { language -> stringResource(language.toNameRes()) }
                .orEmpty(),
        )
        DiagnosticsRow(
            label = stringResource(
                if (uiState.whatsAppNumber == null) {
                    R.string.contact_support_account_label
                } else {
                    R.string.contact_support_email_only_account_label
                },
            ),
            value = uiState.accountStatusModel.toDisplayText(),
            hasLongLabel = uiState.whatsAppNumber != null,
        )
        DiagnosticsRow(
            label = stringResource(R.string.contact_support_subscription_label),
            value = uiState.subscriptionStatus
                .valueOrNull()
                ?.let { status -> stringResource(status.toLabel()) }
                .orEmpty(),
        )
    }
}

@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.large,
            ).padding(
                horizontal = 16.dp,
                vertical = 4.dp,
            ),
        content = content,
    )
}

@Composable
private fun EmailToRow(onCopyClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.AlternateEmail,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            modifier = Modifier.weight(1f),
            text = SupportContact.EMAIL,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
        )
        IconButton(onClick = onCopyClick) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.contact_support_copy_email),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiagnosticsRow(
    label: String,
    value: String,
    hasLongLabel: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Why: with a large font a long label wraps too, or the value has no room left for a whole word.
        Text(
            modifier = if (hasLongLabel && hasLargeFont()) Modifier.weight(1f) else Modifier,
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Why: a long value such as the account email must wrap itself, not squeeze the label to a sliver.
        Text(
            modifier = Modifier.weight(1f),
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun SupportAccountStatusModel.toDisplayText(): String = when (this) {
    is SupportAccountStatusModel.LoggedIn -> user.email

    SupportAccountStatusModel.LoggedOut, SupportAccountStatusModel.Loading, SupportAccountStatusModel.Error ->
        stringResource(R.string.contact_support_account_not_connected)
}

@StringRes
private fun Platform.toLabel(): Int = when (this) {
    Platform.Android -> R.string.contact_support_platform_android
    Platform.Ios -> R.string.contact_support_platform_ios
    is Platform.Desktop -> R.string.contact_support_platform_desktop
    Platform.Web -> R.string.contact_support_platform_web
}

@StringRes
private fun SubscriptionStatus.toLabel(): Int = when (this) {
    SubscriptionStatus.Free -> R.string.contact_support_subscription_free
    is SubscriptionStatus.Pro -> R.string.contact_support_subscription_pro
}
