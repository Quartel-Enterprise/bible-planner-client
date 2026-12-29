package com.quare.bibleplanner.android.designsystem.study
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.R

private val plainContentPadding = PaddingValues(end = 12.dp)

// Why: quiet, since it follows every text the AI writes and few of them are ever reported.
@Composable
fun AiReportButton(
    isReported: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOutlined: Boolean = false,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = !isReported,
        border = if (isOutlined) ButtonDefaults.outlinedButtonBorder(enabled = !isReported) else null,
        // Why: without a border it lines up with the text it follows.
        contentPadding = if (isOutlined) ButtonDefaults.ButtonWithIconContentPadding else plainContentPadding,
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Icon(
            imageVector = if (isReported) Icons.Rounded.Check else Icons.Rounded.OutlinedFlag,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(if (isReported) R.string.study_reported else R.string.study_report))
    }
}
