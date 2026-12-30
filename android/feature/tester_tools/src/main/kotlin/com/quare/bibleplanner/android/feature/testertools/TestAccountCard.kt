package com.quare.bibleplanner.android.feature.testertools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private val cardShape = RoundedCornerShape(28.dp)
private val cardPadding = 16.dp

@Composable
internal fun TestAccountCard(isProAccount: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(cardPadding)) {
            Text(
                text = stringResource(
                    if (isProAccount) R.string.tester_tools_account_pro else R.string.tester_tools_account_free,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    if (isProAccount) {
                        R.string.tester_tools_account_pro_note
                    } else {
                        R.string.tester_tools_account_switch_note
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
