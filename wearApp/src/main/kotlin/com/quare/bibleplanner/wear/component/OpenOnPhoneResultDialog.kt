package com.quare.bibleplanner.wear.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.OpenOnPhoneDialog
import androidx.wear.compose.material3.OpenOnPhoneDialogDefaults
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.openOnPhoneDialogCurvedText
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.wear.R

// Why: null while there is nothing to say about the last "Open on phone".
@Composable
internal fun OpenOnPhoneResultDialog(
    result: OpenOnPhoneResult?,
    onDismiss: () -> Unit,
) {
    val openedText = stringResource(R.string.wear_opened_on_phone)
    val openedStyle = OpenOnPhoneDialogDefaults.curvedTextStyle
    OpenOnPhoneDialog(
        visible = result == OpenOnPhoneResult.OPENED,
        onDismissRequest = onDismiss,
        curvedText = {
            openOnPhoneDialogCurvedText(
                text = openedText,
                style = openedStyle,
            )
        },
    )
    val failedText = stringResource(
        when (result) {
            OpenOnPhoneResult.APP_MISSING -> R.string.wear_phone_app_missing_title
            OpenOnPhoneResult.FAILED -> R.string.wear_connect_failed_title
            OpenOnPhoneResult.PHONE_OUT_OF_REACH, OpenOnPhoneResult.OPENED, null -> R.string.wear_phone_far_title
        },
    )
    val failedStyle = ConfirmationDialogDefaults.curvedTextStyle
    FailureConfirmationDialog(
        visible = result != null && result != OpenOnPhoneResult.OPENED,
        onDismissRequest = onDismiss,
        curvedText = {
            confirmationDialogCurvedText(
                text = failedText,
                style = failedStyle,
            )
        },
    )
}
