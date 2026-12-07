package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

@Composable
internal fun BooksVoiceSearchOverlay(
    voiceSearch: BookVoiceSearchState,
    onEvent: (BooksUiEvent) -> Unit,
) {
    when (voiceSearch) {
        BookVoiceSearchState.Hidden -> Unit

        // Why: one call site for both, so going from listening to "didn't catch that" updates the same sheet.
        is BookVoiceSearchState.Listening, BookVoiceSearchState.NotUnderstood -> {
            val isNotUnderstood = voiceSearch == BookVoiceSearchState.NotUnderstood
            val transcript = (voiceSearch as? BookVoiceSearchState.Listening)?.transcript.orEmpty()
            BooksVoiceSearchSheet(
                title = if (isNotUnderstood) {
                    stringResource(R.string.books_voice_not_understood)
                } else {
                    stringResource(R.string.books_voice_listening)
                },
                message = if (isNotUnderstood) {
                    stringResource(R.string.books_voice_not_understood_message)
                } else {
                    transcript.takeIf { it.isNotBlank() }?.let { "“$it”" }
                },
                isNotUnderstood = isNotUnderstood,
                onEvent = onEvent,
            )
        }

        BookVoiceSearchState.MicrophoneDenied -> AlertDialog(
            onDismissRequest = { onEvent(BooksUiEvent.OnMicrophoneDeniedDismiss) },
            title = { Text(text = stringResource(R.string.books_microphone_denied_title)) },
            text = { Text(text = stringResource(R.string.books_microphone_denied_message)) },
            dismissButton = {
                TextButton(onClick = { onEvent(BooksUiEvent.OnMicrophoneDeniedDismiss) }) {
                    Text(text = stringResource(R.string.books_microphone_not_now))
                }
            },
            confirmButton = {
                Button(onClick = { onEvent(BooksUiEvent.OnMicrophoneSettingsClick) }) {
                    Text(text = stringResource(R.string.books_microphone_open_settings))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BooksVoiceSearchSheet(
    title: String,
    message: String?,
    isNotUnderstood: Boolean,
    onEvent: (BooksUiEvent) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { onEvent(BooksUiEvent.OnVoiceSearchCancel) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    bottom = 24.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    modifier = Modifier.size(32.dp),
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Text(
                modifier = Modifier.semantics { heading() },
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            message?.let { safeMessage ->
                Text(
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    text = safeMessage,
                    style = if (isNotUnderstood) {
                        MaterialTheme.typography.bodyLarge
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = stringResource(R.string.books_voice_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onEvent(BooksUiEvent.OnVoiceSearchCancel) }) {
                    Text(text = stringResource(R.string.books_voice_cancel))
                }
                if (isNotUnderstood) {
                    Button(onClick = { onEvent(BooksUiEvent.OnVoiceSearchRetry) }) {
                        Text(text = stringResource(R.string.books_voice_retry))
                    }
                }
            }
        }
    }
}
