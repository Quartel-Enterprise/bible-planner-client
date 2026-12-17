package com.quare.bibleplanner.android.designsystem.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val actionButtonSize = 48.dp
private val actionIconSize = 20.dp

// Why: the round button beside a list's search field, filled while what it opens (a sort, a filter) is on.
@Composable
fun ListActionButton(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(actionButtonSize)
            .semantics { selected = isSelected },
        shape = CircleShape,
        color = if (isSelected) colorScheme.secondaryContainer else Color.Transparent,
        border = if (isSelected) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                color = colorScheme.outlineVariant,
            )
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isSelected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(actionIconSize),
            )
        }
    }
}
