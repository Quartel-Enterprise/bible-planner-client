package com.quare.bibleplanner.android.feature.listeningplayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiState

internal const val LISTENING_PLAYER_PANE_TAG = "listening_player_pane"
private val paneMaxWidth = 560.dp
private val emptyStateMaxWidth = 320.dp

/*
 * Why: beside the reader the player is a pane, not a sheet: nothing to dismiss, and it shows only a chapter that
 * plays now. Once listening stops it offers to start again instead of leaving.
 */
@Composable
internal fun ListeningPlayerPaneContent(
    uiState: ChapterListeningPlayerUiState,
    onEvent: (ChapterListeningPlayerUiEvent) -> Unit,
    onListenClick: () -> Unit,
) {
    val player = uiState.player
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag(LISTENING_PLAYER_PANE_TAG),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (player == null) {
            ListeningPlayerPaneEmptyContent(
                modifier = Modifier.align(Alignment.Center),
                onListenClick = onListenClick,
            )
        } else {
            ListeningPlayerKeysBox(
                canSkip = player.canSkip,
                isFocusKept = false,
                onEvent = onEvent,
            ) {
                ListeningPlayerColumn(
                    modifier = Modifier
                        .widthIn(max = paneMaxWidth)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    uiState = uiState,
                    player = player,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun ListeningPlayerPaneEmptyContent(
    onListenClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = emptyStateMaxWidth)
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            modifier = Modifier.size(40.dp),
            imageVector = Icons.Rounded.Headphones,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.listening_player_pane_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.listening_player_pane_empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // Why: tonal, since the reader beside it keeps the screen's one filled accent for the read pill.
        FilledTonalButton(
            modifier = Modifier.padding(top = 8.dp),
            onClick = onListenClick,
        ) {
            Text(text = stringResource(R.string.listening_player_pane_listen))
        }
    }
}
