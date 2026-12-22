package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

internal val ReadUiState.hasBottomNotice: Boolean
    get() = dayCompletionBanner != null || phraseHighlightNotice != null || isPhraseHintShown

// Why: everything the reader says over the bottom of the text, in one column so that no two of them cover each other.
@Composable
internal fun ReadBottomNoticesColumn(
    state: ReadUiState,
    onEvent: (ReadUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val phraseHighlightNotice = state.phraseHighlightNotice
        if (phraseHighlightNotice != null) {
            // Why: a second stroke shows the same words again, and only a new node makes TalkBack say them again.
            key(phraseHighlightNotice.strokeNumber) {
                ReadNoticeCard(
                    text = stringResource(R.string.read_phrase_highlighted),
                    actionLabel = stringResource(R.string.read_phrase_highlight_undo),
                    onActionClick = { onEvent(ReadPhraseUiEvent.OnPhraseHighlightUndoClick) },
                )
            }
        } else if (state.isPhraseHintShown) {
            ReadNoticeCard(
                text = stringResource(R.string.read_phrase_hint),
                actionLabel = stringResource(R.string.read_phrase_hint_dismiss),
                onActionClick = { onEvent(ReadPhraseUiEvent.OnPhraseHintDismissClick) },
            )
        }
        state.dayCompletionBanner?.let { day ->
            DayReadingCompleteBanner(
                day = day,
                onDismissRequest = { onEvent(ReadUiEvent.OnDayCompletionBannerDismissed) },
            )
        }
    }
}
