package com.quare.bibleplanner.android.feature.contactsupport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiEvent

private val buttonSpacing = 8.dp

@Composable
internal fun ContactSupportFooter(
    hasWhatsApp: Boolean,
    onEvent: (ContactSupportUiEvent) -> Unit,
) {
    if (hasWhatsApp) {
        ChannelsFooter(onEvent = onEvent)
    } else {
        EmailFooter(onEvent = onEvent)
    }
}

// Why: one above the other with a large font, where half the width would break the names.
@Composable
private fun ChannelsFooter(onEvent: (ContactSupportUiEvent) -> Unit) {
    if (!hasLargeFont()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
        ) {
            WhatsAppButton(
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
            EmailButton(
                text = stringResource(R.string.contact_support_email),
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(buttonSpacing)) {
            WhatsAppButton(
                onEvent = onEvent,
                modifier = Modifier.fillMaxWidth(),
            )
            EmailButton(
                text = stringResource(R.string.contact_support_email),
                onEvent = onEvent,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun EmailFooter(onEvent: (ContactSupportUiEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(buttonSpacing)) {
        EmailButton(
            text = stringResource(R.string.contact_support_open_email),
            onEvent = onEvent,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onEvent(ContactSupportUiEvent.OnCopyEmailClick) },
        ) {
            Text(text = stringResource(R.string.contact_support_copy_email))
        }
    }
}

@Composable
private fun WhatsAppButton(
    onEvent: (ContactSupportUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChannelButton(
        text = stringResource(R.string.contact_support_whatsapp),
        painter = painterResource(R.drawable.contact_support_ic_whatsapp),
        onClick = { onEvent(ContactSupportUiEvent.OnWhatsAppClick) },
        modifier = modifier,
    )
}

@Composable
private fun EmailButton(
    text: String,
    onEvent: (ContactSupportUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ChannelButton(
        text = text,
        painter = rememberVectorPainter(Icons.Rounded.Email),
        onClick = { onEvent(ContactSupportUiEvent.OnSendEmailClick) },
        modifier = modifier,
    )
}

@Composable
private fun ChannelButton(
    text: String,
    painter: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        modifier = modifier,
        onClick = onClick,
    ) {
        Icon(
            modifier = Modifier.size(ButtonDefaults.IconSize),
            painter = painter,
            contentDescription = null,
        )
        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
        Text(text = text)
    }
}
