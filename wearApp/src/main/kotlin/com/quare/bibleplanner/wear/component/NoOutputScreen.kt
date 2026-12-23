package com.quare.bibleplanner.wear.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.wear.R

@Composable
internal fun NoOutputScreen(
    isSpeakerOffered: Boolean,
    onConnectHeadphonesClick: () -> Unit,
    onUseSpeakerClick: () -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_listening_connect_headphones),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = onConnectHeadphonesClick,
    ) {
        item {
            IconMessageItem(
                icon = Icons.Default.Headphones,
                title = stringResource(R.string.wear_listening_no_output_title),
                message = stringResource(R.string.wear_listening_no_output_message),
            )
        }
        if (isSpeakerOffered) {
            item {
                CompactButton(
                    onClick = onUseSpeakerClick,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text(text = stringResource(R.string.wear_listening_use_speaker))
                }
            }
        }
    }
}
