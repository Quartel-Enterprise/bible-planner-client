package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlin.time.Duration

// Why: the end of chapter option of chapter listening stops at the end of the episode here.
data class EpisodeSleepTimerUiModel(
    val selectedOption: ListeningSleepTimerOption,
    val options: List<ListeningSleepTimerOption>,
    val remaining: Duration?,
)
