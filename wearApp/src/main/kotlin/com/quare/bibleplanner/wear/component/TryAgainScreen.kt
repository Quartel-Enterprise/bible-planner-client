package com.quare.bibleplanner.wear.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.ButtonDefaults
import com.quare.bibleplanner.wear.R

@Composable
internal fun TryAgainScreen(
    icon: ImageVector,
    title: String,
    message: String,
    onRetryClick: () -> Unit,
    actions: TransformingLazyColumnScope.() -> Unit = {},
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_try_again),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = onRetryClick,
    ) {
        item {
            IconMessageItem(
                icon = icon,
                title = title,
                message = message,
            )
        }
        actions()
    }
}
