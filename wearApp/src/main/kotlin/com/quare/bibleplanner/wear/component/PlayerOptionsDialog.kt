package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

// Why: apart from the player, where the crown is the volume, so here it scrolls the list as in the rest of the watch.
@Composable
internal fun PlayerOptionsDialog(
    isVisible: Boolean,
    title: String,
    details: List<String>,
    onDismiss: () -> Unit,
    options: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    Dialog(
        visible = isVisible,
        onDismissRequest = onDismiss,
    ) {
        val columnState = rememberTransformingLazyColumnState()
        val transformationSpec = rememberTransformationSpec()
        ScreenScaffold(scrollState = columnState) { contentPadding ->
            TransformingLazyColumn(
                state = columnState,
                contentPadding = contentPadding,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    ListHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                    ) {
                        Text(
                            text = title,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                details.forEach { detail ->
                    item { SecondaryText(text = detail) }
                }
                options(transformationSpec)
            }
        }
    }
}

internal fun TransformingLazyColumnScope.buttonOption(
    text: @Composable () -> String,
    transformationSpec: TransformationSpec,
    value: (@Composable () -> String)?,
    onClick: () -> Unit,
) {
    item {
        FilledTonalButton(
            onClick = withTapHaptics(onClick),
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
            secondaryLabel = value?.let { getValue -> { Text(text = getValue()) } },
        ) {
            Text(text = text())
        }
    }
}

internal fun TransformingLazyColumnScope.switchOption(
    text: @Composable () -> String,
    transformationSpec: TransformationSpec,
    isChecked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    item {
        SwitchButton(
            checked = isChecked,
            onCheckedChange = onToggle,
            modifier = Modifier.fillMaxWidth().transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Text(text = text())
        }
    }
}
