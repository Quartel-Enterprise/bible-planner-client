package com.quare.bibleplanner.wear.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.KickerText
import com.quare.bibleplanner.wear.component.SecondaryText

// Why: the code is typed on another device, and a screen that turns off in the middle would hide it.
@Composable
internal fun WearConnectCodeScreen(uiState: WatchConnectUiState.Code) {
    val columnState = rememberTransformingLazyColumnState()
    ScreenScaffold(
        scrollState = columnState,
        modifier = Modifier.keepScreenOn(),
    ) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                space = 4.dp,
                alignment = Alignment.CenterVertically,
            ),
        ) {
            item { KickerText(text = stringResource(R.string.wear_code_kicker)) }
            item {
                Text(
                    text = uiState.code,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displayMedium,
                )
            }
            item {
                SecondaryText(
                    text = pluralStringResource(
                        R.plurals.wear_code_valid_minutes,
                        uiState.validMinutes,
                        uiState.validMinutes,
                    ),
                )
            }
            item { SecondaryText(text = stringResource(R.string.wear_code_message)) }
        }
    }
}
