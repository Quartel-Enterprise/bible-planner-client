package com.quare.bibleplanner.wear.version

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionGroupModel
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionModel
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionUiEvent
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.TryAgainScreen

@Composable
internal fun WearBibleVersionScreen(
    uiState: WatchBibleVersionUiState,
    onEvent: (WatchBibleVersionUiEvent) -> Unit,
) {
    when (uiState) {
        WatchBibleVersionUiState.Loading -> LoadingScreen()

        is WatchBibleVersionUiState.Loaded -> VersionsScreen(
            state = uiState,
            onEvent = onEvent,
        )

        WatchBibleVersionUiState.NoConnection -> TryAgainScreen(
            icon = Icons.Default.CloudOff,
            title = stringResource(R.string.wear_no_connection_title),
            message = stringResource(R.string.wear_versions_no_connection_message),
            onRetryClick = { onEvent(WatchBibleVersionUiEvent.OnRetryClick) },
        )

        WatchBibleVersionUiState.Failed -> TryAgainScreen(
            icon = Icons.Default.ErrorOutline,
            title = stringResource(R.string.wear_versions_failed_title),
            message = stringResource(R.string.wear_connect_failed_message),
            onRetryClick = { onEvent(WatchBibleVersionUiEvent.OnRetryClick) },
        )
    }
}

@Composable
private fun VersionsScreen(
    state: WatchBibleVersionUiState.Loaded,
    onEvent: (WatchBibleVersionUiEvent) -> Unit,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            modifier = Modifier.selectableGroup(),
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = stringResource(R.string.wear_bible_version))
                }
            }
            // Why: above the versions, since picking one closes the screen.
            item {
                SwitchButton(
                    checked = state.isSyncEnabled,
                    onCheckedChange = { isOn -> onEvent(WatchBibleVersionUiEvent.OnSyncToggle(isOn)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                    secondaryLabel = {
                        Text(
                            text = stringResource(
                                if (state.isSyncEnabled) {
                                    R.string.wear_versions_sync_on
                                } else {
                                    R.string.wear_versions_sync_off
                                },
                            ),
                        )
                    },
                    label = { Text(text = stringResource(R.string.wear_versions_sync_title)) },
                )
            }
            state.groups.forEach { group ->
                groupItems(
                    group = group,
                    transformationSpec = transformationSpec,
                    onVersionClick = { version -> onEvent(WatchBibleVersionUiEvent.OnVersionClick(version.id)) },
                )
            }
        }
    }
}

private fun TransformingLazyColumnScope.groupItems(
    group: WatchBibleVersionGroupModel,
    transformationSpec: TransformationSpec,
    onVersionClick: (WatchBibleVersionModel) -> Unit,
) {
    item(key = group.language.name) {
        ListSubHeader(
            modifier = Modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
        ) {
            Text(text = stringResource(group.language.toNameRes()))
        }
    }
    items(
        items = group.versions,
        key = WatchBibleVersionModel::id,
    ) { version ->
        RadioButton(
            selected = version.isSelected,
            onSelect = { onVersionClick(version) },
            modifier = Modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec),
            transformation = SurfaceTransformation(transformationSpec),
            secondaryLabel = { Text(text = version.name) },
            label = { Text(text = version.id) },
        )
    }
}

private fun Language.toNameRes(): Int = when (this) {
    Language.ENGLISH -> R.string.wear_language_english
    Language.PORTUGUESE_BRAZIL -> R.string.wear_language_portuguese
    Language.SPANISH -> R.string.wear_language_spanish
}
