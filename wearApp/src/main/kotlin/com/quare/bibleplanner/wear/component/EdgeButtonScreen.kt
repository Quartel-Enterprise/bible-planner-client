package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text

@Composable
internal fun EdgeButtonScreen(
    buttonText: String,
    buttonColors: ButtonColors,
    isCrownScrollEnabled: Boolean,
    onButtonClick: () -> Unit,
    content: TransformingLazyColumnScope.() -> Unit,
) {
    val columnState = rememberTransformingLazyColumnState()
    ScreenScaffold(
        scrollState = columnState,
        edgeButton = {
            EdgeButton(
                onClick = onButtonClick,
                modifier = Modifier.scrollable(
                    state = columnState,
                    orientation = Orientation.Vertical,
                    reverseDirection = true,
                    overscrollEffect = rememberOverscrollEffect(),
                ),
                colors = buttonColors,
            ) {
                Text(text = buttonText)
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            // Why: on a home page the crown switches the pages, so a long text there scrolls by touch only.
            rotaryScrollableBehavior = if (isCrownScrollEnabled) {
                RotaryScrollableDefaults.behavior(columnState)
            } else {
                null
            },
            content = content,
        )
    }
}
