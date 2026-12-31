package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

private const val ICON_FRACTION = 0.7f
private val badgeColor = Color(0xFFF5BC4F)
private val checkColor = Color(0xFF1B1503)

// Why: it lies on the drawing, which is the same in the light and the dark theme, so its colors don't change either.
@Composable
fun CoverCheckBadge(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(
                color = badgeColor,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = checkColor,
            modifier = Modifier.fillMaxSize(ICON_FRACTION),
        )
    }
}
