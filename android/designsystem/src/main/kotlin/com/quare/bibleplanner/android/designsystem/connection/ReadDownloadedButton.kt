package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.quare.bibleplanner.android.designsystem.R

@Composable
internal fun ReadDownloadedButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(
            text = stringResource(R.string.connection_read_downloaded),
            textAlign = TextAlign.Center,
        )
    }
}
