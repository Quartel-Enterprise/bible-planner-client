package com.quare.bibleplanner.core.chapterlistening.domain.model

import kotlin.time.Duration

sealed interface ListeningSleepTimerModel {
    data object Off : ListeningSleepTimerModel

    data class Countdown(
        val option: ListeningSleepTimerOption,
        val remaining: Duration,
    ) : ListeningSleepTimerModel

    data object EndOfChapter : ListeningSleepTimerModel
}

// Why: the option a player shows as picked; both players draw the timer from it and the time left.
val ListeningSleepTimerModel.selectedOption: ListeningSleepTimerOption
    get() = when (this) {
        ListeningSleepTimerModel.Off -> ListeningSleepTimerOption.OFF
        is ListeningSleepTimerModel.Countdown -> option
        ListeningSleepTimerModel.EndOfChapter -> ListeningSleepTimerOption.END_OF_CHAPTER
    }

val ListeningSleepTimerModel.remainingOrNull: Duration?
    get() = (this as? ListeningSleepTimerModel.Countdown)?.remaining
