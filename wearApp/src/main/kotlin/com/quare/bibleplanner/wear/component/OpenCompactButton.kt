package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text

private val buttonHeight = 24.dp
private val buttonPadding = PaddingValues(horizontal = 6.dp)

// Why: a line of the header that opens another screen. With the library's 12 dp on each side, a long text would be cut.
@Composable
internal fun OpenCompactButton(
    text: String,
    onClick: () -> Unit,
) {
    CompactButton(
        onClick = onClick,
        modifier = Modifier.trimTapTarget(buttonHeight),
        colors = ButtonDefaults.childButtonColors(),
        contentPadding = buttonPadding,
    ) {
        Text(text = text)
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(CompactButtonDefaults.ExtraSmallIconSize),
        )
    }
}
